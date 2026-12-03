package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/**
 * Ligado al alma (4.21). El objeto no se pierde al morir: reaparece en el inventario de su dueño. Todo es sorpresa:
 * no sale en la descripción ni se avisa al fabricarla.
 *  - Buena: 5 % de los épicos. Solo no se pierde al morir.
 *  - Burla: una mala con poco daño (bajo la base) y mucha dureza (desgaste ≤ ×0.7). Nombre de «los que nunca te abandonan».
 *    Tiene humor (0-100, empieza en 60) y no se deja abandonar:
 *      tirarla con Q: regresa al minuto (−5); regalarla: regresa a los 3 min + Mal de ojo (−20);
 *      dejarla en un contenedor: regresa a los 3 min + Remordimiento (−15); fuego: regresa ya + Calentura (−25);
 *      lava: regresa ya + Fiebre de lava (−30); destruirla de otra forma: regresa ya + Sacrilegio (−30).
 *    La maldición le cae a quien lo hizo. Usarla (+1 cada 50 usos), traerla encima (+1 cada 10 min) y morir con ella (+10)
 *    le suben el humor. Con humor bajo se resiste a que la arreglen o mejoren (yunque, mesa, herrería, re-amarrar):
 *    Sentida (40-59) 25 %, Resentida (20-39) 50 %, Rencorosa (&lt;20) 80 %. Al tercer intento seguido se deja, pero cae Berrinche (−10).
 * NBT "imcraft_alma" {dueno, id, burla, humor, insist, usos, carga, fuera {t, pena, culpable}}.
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class Alma {

    public static final String TAG = "imcraft_alma";
    private static final int REGRESA_Q = 1200;      // 1 minuto
    private static final int REGRESA_FUERA = 3600;  // 3 minutos
    private static final int REVISAR = 100;

    // ------------------------------------------------------------------ datos

    public static boolean ligada(ItemStack st) {
        return !st.isEmpty() && st.getTagElement(TAG) != null;
    }

    public static boolean burla(ItemStack st) {
        CompoundTag a = st.isEmpty() ? null : st.getTagElement(TAG);
        return a != null && a.getBoolean("burla");
    }

    private static CompoundTag alma(ItemStack st) {
        return st.getTagElement(TAG);
    }

    private static UUID dueno(ItemStack st) {
        CompoundTag a = alma(st);
        return a != null && a.hasUUID("dueno") ? a.getUUID("dueno") : null;
    }

    private static UUID id(ItemStack st) {
        CompoundTag a = alma(st);
        return a != null && a.hasUUID("id") ? a.getUUID("id") : null;
    }

    private static int humor(CompoundTag a) {
        return a.contains("humor") ? a.getInt("humor") : 60;
    }

    private static void humor(ItemStack st, int delta) {
        CompoundTag a = alma(st);
        if (a != null && a.getBoolean("burla")) a.putInt("humor", Math.max(0, Math.min(100, humor(a) + delta)));
    }

    private static void ligar(ItemStack st, ServerPlayer dueno, boolean burla) {
        CompoundTag a = st.getOrCreateTagElement(TAG);
        a.putUUID("dueno", dueno.getUUID());
        a.putUUID("id", UUID.randomUUID());
        a.putBoolean("burla", burla);
        if (burla) a.putInt("humor", 60);
    }

    /** 5.2: legendario con el rasgo «ligada al alma» (de las serias, sin humor). */
    public static void ligarSeria(ItemStack st, ServerPlayer p) {
        if (!ligada(st)) ligar(st, p, false);
    }

    /** Codicia revelada (4.21.6): queda ligada al alma de quien la trae, con las reglas de las de burla. */
    static void ligarBurla(ItemStack st, ServerPlayer p) {
        if (!ligada(st)) {
            ligar(st, p, true);
            return;
        }
        CompoundTag a = alma(st);
        a.putUUID("dueno", p.getUUID());
        a.putBoolean("burla", true);
        if (!a.contains("humor")) a.putInt("humor", 60);
    }

    /** Codicia redimida: sigue ligada, pero ya como buena (sin humor ni maldiciones). */
    static void redimir(ItemStack st) {
        CompoundTag a = alma(st);
        if (a == null) return;
        a.putBoolean("burla", false);
        a.remove("humor");
        a.remove("fuera");
        a.remove("insist");
    }

    /** Al fabricar: caso de burla (sin aviso: es sorpresa). */
    static void alFabricarBurla(ItemStack st, ServerPlayer p) {
        if (ligada(st) || st.getItem() instanceof ArmorItem) return;
        if (!(st.getItem() instanceof SwordItem) && !(st.getItem() instanceof DiggerItem)) return;
        if (!Rareza.esMala(st) || Rareza.danoNeto(st) >= 0) return;
        CompoundTag c = st.getTagElement(Componentes.TAG);
        double desg = (c == null ? 1.0 : Componentes.desgaste(c)) * Rareza.desgaste(st);
        if (desg > 0.7) return;
        ligar(st, p, true);
        Rareza.ponerNombreAlma(st, p.getRandom());
    }

    /** Al fabricar un épico: 5 % sale ligado al alma. */
    static void alFabricarEpico(ItemStack st, ServerPlayer p) {
        if (ligada(st) || p.getRandom().nextFloat() >= 0.05F) return;
        ligar(st, p, false);
    }

    // ------------------------------------------------------------------ guardado (lo que espera a su dueño)

    public static final class Data extends SavedData {
        final Map<UUID, ListTag> pendientes = new HashMap<>();

        static Data get(MinecraftServer s) {
            return s.overworld().getDataStorage().computeIfAbsent(Data::load, Data::new, "imcraftprof_alma");
        }

        static Data load(CompoundTag tag) {
            Data d = new Data();
            CompoundTag p = tag.getCompound("p");
            for (String k : p.getAllKeys()) d.pendientes.put(UUID.fromString(k), p.getList(k, Tag.TAG_COMPOUND));
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            CompoundTag p = new CompoundTag();
            pendientes.forEach((k, v) -> p.put(k.toString(), v));
            tag.put("p", p);
            return tag;
        }

        void guardar(UUID dueno, ItemStack st) {
            pendientes.computeIfAbsent(dueno, k -> new ListTag()).add(st.save(new CompoundTag()));
            setDirty();
        }
    }

    /** Lo pone en el inventario; si está lleno tira al piso la última ranura ocupada que no sea otra ligada. */
    static void dar(ServerPlayer p, ItemStack st) {
        Inventory inv = p.getInventory();
        if (inv.add(st) && st.isEmpty()) return;
        for (int i = inv.items.size() - 1; i >= 0; i--) {
            ItemStack x = inv.items.get(i);
            if (x.isEmpty() || ligada(x)) continue;
            p.drop(x.copy(), false);
            inv.items.set(i, st.copy());
            st.setCount(0);
            return;
        }
        p.drop(st.copy(), false);
    }

    /** Regresa el objeto a su dueño (ya si está conectado y vivo; si no, cuando entre o reaparezca). */
    private static void regresar(MinecraftServer s, ItemStack st, String aviso) {
        CompoundTag a = alma(st);
        if (a != null) a.remove("fuera");
        UUID du = dueno(st);
        if (du == null) return;
        ServerPlayer o = s.getPlayerList().getPlayer(du);
        if (o != null && o.isAlive()) {
            dar(o, st);
            if (aviso != null) o.displayClientMessage(Component.literal(aviso).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        } else {
            Data.get(s).guardar(du, st);
        }
    }

    private static void reconocer(ServerPlayer p, ItemStack st) {
        CompoundTag cr = st.getTag() == null ? null : st.getTag().getCompound(Rareza.CREADOR);
        String de;
        if (cr == null || !cr.contains("nombre")) de = "un herrero olvidado";
        else if (cr.hasUUID("uuid") && cr.getUUID("uuid").equals(p.getUUID())) de = "tu vida pasada";
        else de = cr.getString("nombre");
        p.sendSystemMessage(Component.literal("«" + st.getHoverName().getString() + "» te reconoció como descendiente de " + de
                + " y se quedará contigo para la eternidad.").withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    private static void entregar(ServerPlayer p) {
        if (p.getServer() == null) return;
        Data d = Data.get(p.getServer());
        ListTag l = d.pendientes.remove(p.getUUID());
        if (l == null) return;
        d.setDirty();
        for (Tag t : l) {
            ItemStack st = ItemStack.of((CompoundTag) t);
            if (st.isEmpty()) continue;
            CompoundTag a = alma(st);
            boolean murio = a != null && a.getBoolean("murio");
            if (a != null) a.remove("murio");
            if (murio) humor(st, 10);
            ItemStack copia = st.copy();
            dar(p, st);
            if (murio) reconocer(p, copia);
            else p.displayClientMessage(Component.literal("«" + copia.getHoverName().getString() + "» regresó contigo. Te extrañaba.")
                    .withStyle(ChatFormatting.LIGHT_PURPLE), false);
        }
    }

    // ------------------------------------------------------------------ maldiciones

    private record Pena(String nombre, int humor, MobEffectInstance[] efectos) {}

    private static MobEffectInstance e(MobEffect m, int seg, int amp) {
        return new MobEffectInstance(m, seg * 20, amp);
    }

    private static Pena pena(String tipo) {
        return switch (tipo) {
            case "regalo" -> new Pena("Mal de ojo", -20, new MobEffectInstance[]{e(MobEffects.UNLUCK, 600, 0), e(MobEffects.WEAKNESS, 600, 0)});
            case "cofre" -> new Pena("Remordimiento", -15, new MobEffectInstance[]{e(MobEffects.MOVEMENT_SLOWDOWN, 600, 0), e(MobEffects.DIG_SLOWDOWN, 600, 0)});
            case "fuego" -> new Pena("Calentura", -25, new MobEffectInstance[]{e(MobEffects.HUNGER, 300, 1), e(MobEffects.WEAKNESS, 300, 0)});
            case "lava" -> new Pena("Fiebre de lava", -30, new MobEffectInstance[]{e(MobEffects.CONFUSION, 30, 0), e(MobEffects.HUNGER, 300, 2),
                    e(MobEffects.MOVEMENT_SLOWDOWN, 300, 1)});
            case "berrinche" -> new Pena("Berrinche", -10, new MobEffectInstance[]{e(MobEffects.WEAKNESS, 600, 0), e(MobEffects.UNLUCK, 600, 0)});
            default -> new Pena("Sacrilegio", -30, new MobEffectInstance[]{e(MobEffects.BLINDNESS, 30, 0), e(MobEffects.WEAKNESS, 300, 0)});
        };
    }

    private static void maldecir(MinecraftServer s, UUID quien, ItemStack st, String tipo) {
        Pena pe = pena(tipo);
        ServerPlayer p = quien == null ? null : s.getPlayerList().getPlayer(quien);
        if (p == null) return;
        for (MobEffectInstance m : pe.efectos()) p.addEffect(new MobEffectInstance(m));
        p.sendSystemMessage(Component.literal("«" + st.getHoverName().getString() + "» no se deja: te cayó «" + pe.nombre() + "».")
                .withStyle(ChatFormatting.DARK_PURPLE));
    }

    /** Marca que salió de las manos de su dueño (regalo o contenedor). Solo la primera vez cuenta para el humor. */
    private static void marcarFuera(ItemStack st, long ahora, String pena, UUID culpable) {
        CompoundTag a = alma(st);
        if (a == null || a.contains("fuera")) return;
        CompoundTag f = new CompoundTag();
        f.putLong("t", ahora);
        f.putString("pena", pena);
        if (culpable != null) f.putUUID("culpable", culpable);
        a.put("fuera", f);
        humor(st, pena(pena).humor());
    }

    private static boolean vencida(ItemStack st, long ahora) {
        CompoundTag a = alma(st);
        return a != null && a.contains("fuera") && ahora - a.getCompound("fuera").getLong("t") >= REGRESA_FUERA;
    }

    /** Ya pasó su tiempo fuera: maldice al culpable y regresa con su dueño. */
    private static void cumplir(MinecraftServer s, ItemStack st) {
        CompoundTag f = alma(st).getCompound("fuera");
        UUID cul = f.hasUUID("culpable") ? f.getUUID("culpable") : dueno(st);
        maldecir(s, cul, st, f.getString("pena"));
        regresar(s, st, "«" + st.getHoverName().getString() + "» regresó contigo. No te libras tan fácil.");
    }

    // ------------------------------------------------------------------ morir

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDrops(LivingDropsEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.getServer() == null) return;
        if (p.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) return;
        Data d = Data.get(p.getServer());
        Iterator<ItemEntity> it = e.getDrops().iterator();
        List<UUID> otros = new ArrayList<>();
        while (it.hasNext()) {
            ItemEntity ie = it.next();
            ItemStack st = ie.getItem();
            UUID du = dueno(st);
            if (du == null) continue;
            ItemStack c = st.copy();
            CompoundTag a = alma(c);
            a.remove("fuera");
            if (du.equals(p.getUUID())) a.putBoolean("murio", true);
            else otros.add(du);
            d.guardar(du, c);
            it.remove();
        }
        for (UUID u : otros) {
            ServerPlayer o = p.getServer().getPlayerList().getPlayer(u);
            if (o != null && o.isAlive()) entregar(o);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && !e.isEndConquered()) entregar(p);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && p.isAlive()) entregar(p);
    }

    // ------------------------------------------------------------------ tirarla, regalarla, destruirla

    /** Objetos de burla en el piso: quién los tiró y cuándo regresan (Q). */
    private record Tirada(UUID tiro, long cuando) {}

    private static final Map<ItemEntity, Tirada> TIRADAS = new WeakHashMap<>();

    @SubscribeEvent
    public static void onToss(ItemTossEvent e) {
        if (!(e.getPlayer() instanceof ServerPlayer p)) return;
        ItemStack st = e.getEntity().getItem();
        if (!burla(st)) return;
        humor(st, -5);
        TIRADAS.put(e.getEntity(), new Tirada(p.getUUID(), p.serverLevel().getGameTime() + REGRESA_Q));
    }

    @SubscribeEvent
    public static void onPickup(EntityItemPickupEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        ItemStack st = e.getItem().getItem();
        if (!burla(st)) return;
        Tirada t = TIRADAS.remove(e.getItem());
        UUID du = dueno(st);
        if (du == null || du.equals(p.getUUID())) return;
        marcarFuera(st, p.serverLevel().getGameTime(), "regalo", t != null ? t.tiro() : du);
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent e) {
        if (!(e.getEntity() instanceof ItemEntity ie) || !(e.getLevel() instanceof ServerLevel lv)) return;
        ItemStack st = ie.getItem();
        if (!burla(st)) return;
        Entity.RemovalReason r = ie.getRemovalReason();
        String causa = null;
        if (r == Entity.RemovalReason.KILLED) causa = ie.isInLava() ? "lava" : ie.isOnFire() || ie.wasOnFire ? "fuego" : "destruir";
        else if (r == Entity.RemovalReason.DISCARDED && ie.getY() < lv.getMinBuildHeight()) causa = "destruir";
        if (causa == null) return;
        Tirada t = TIRADAS.remove(ie);
        UUID cul = t != null ? t.tiro() : dueno(st);
        ItemStack c = st.copy();
        humor(c, pena(causa).humor());
        maldecir(lv.getServer(), cul, c, causa);
        regresar(lv.getServer(), c, "«" + c.getHoverName().getString() + "» salió de entre las llamas y regresó contigo.");
    }

    // ------------------------------------------------------------------ contenedores

    private record Lugar(ResourceKey<Level> dim, BlockPos pos, Container ref) {}

    private static final List<Lugar> LUGARES = new ArrayList<>();

    @SubscribeEvent
    public static void onClose(PlayerContainerEvent.Close e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        AbstractContainerMenu m = e.getContainer();
        long ahora = p.serverLevel().getGameTime();
        Set<Container> vistos = new HashSet<>();
        for (Slot s : m.slots) {
            if (s.container == p.getInventory() || !burla(s.getItem())) continue;
            marcarFuera(s.getItem(), ahora, "cofre", p.getUUID());
            if (vistos.add(s.container)) {
                BlockPos pos = s.container instanceof BlockEntity be ? be.getBlockPos() : null;
                LUGARES.add(new Lugar(p.level().dimension(), pos, s.container));
            }
        }
    }

    @SubscribeEvent
    public static void onOpen(PlayerContainerEvent.Open e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.getServer() == null) return;
        long ahora = p.serverLevel().getGameTime();
        for (Slot s : e.getContainer().slots) {
            if (s.container == p.getInventory()) continue;
            ItemStack st = s.getItem();
            if (burla(st) && vencida(st, ahora)) {
                ItemStack c = st.copy();
                s.set(ItemStack.EMPTY);
                cumplir(p.getServer(), c);
            }
        }
    }

    /** Busca en un contenedor las que ya cumplieron su tiempo fuera; true si ya no queda ninguna de burla. */
    private static boolean revisar(MinecraftServer s, Container c, long ahora) {
        boolean queda = false;
        for (int i = 0; i < c.getContainerSize(); i++) {
            ItemStack st = c.getItem(i);
            if (!burla(st)) continue;
            if (vencida(st, ahora)) {
                ItemStack copia = st.copy();
                c.setItem(i, ItemStack.EMPTY);
                c.setChanged();
                cumplir(s, copia);
            } else {
                queda = true;
            }
        }
        return !queda;
    }

    // ------------------------------------------------------------------ cada 5 s

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        MinecraftServer s = e.getServer();
        long ahora = s.overworld().getGameTime();
        RESISTIDO.clear();
        // tiradas con Q que siguen en el piso
        if (!TIRADAS.isEmpty()) {
            Iterator<Map.Entry<ItemEntity, Tirada>> it = TIRADAS.entrySet().iterator();
            while (it.hasNext()) {
                var en = it.next();
                ItemEntity ie = en.getKey();
                if (ie.isRemoved()) { it.remove(); continue; }
                if (ahora < en.getValue().cuando() || !KitConfig.settings().alma_regresa_sola) continue;
                it.remove();
                ItemStack st = ie.getItem().copy();
                ie.discard();
                regresar(s, st, "Ya regresó, como siempre.");
            }
        }
        if (ahora % REVISAR != 0) return;
        // inventarios
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            Inventory inv = p.getInventory();
            for (List<ItemStack> l : List.of(inv.items, inv.offhand)) {
                for (int i = 0; i < l.size(); i++) {
                    ItemStack st = l.get(i);
                    if (!burla(st)) continue;
                    CompoundTag a = alma(st);
                    if (p.getUUID().equals(dueno(st))) {
                        a.remove("fuera");
                        int carga = a.getInt("carga") + REVISAR;
                        if (carga >= 12000) { carga -= 12000; humor(st, 1); }
                        a.putInt("carga", carga);
                    } else {
                        marcarFuera(st, ahora, "regalo", dueno(st));
                        if (vencida(st, ahora)) {
                            ItemStack c = st.copy();
                            l.set(i, ItemStack.EMPTY);
                            cumplir(s, c);
                        }
                    }
                }
            }
        }
        // contenedores
        Iterator<Lugar> it = LUGARES.iterator();
        while (it.hasNext()) {
            Lugar lu = it.next();
            Container c = lu.ref();
            if (c instanceof BlockEntity be && be.isRemoved()) {
                c = null;
                ServerLevel lv = s.getLevel(lu.dim());
                if (lv != null && lu.pos() != null && lv.isLoaded(lu.pos()) && lv.getBlockEntity(lu.pos()) instanceof Container nc) c = nc;
                if (c == null) continue; // espera a que se cargue; si no, se resuelve al abrirlo
            }
            if (revisar(s, c, ahora)) it.remove();
        }
    }

    // ------------------------------------------------------------------ usarla sube el humor

    private static void uso(Player p) {
        ItemStack st = p.getMainHandItem();
        if (!burla(st) || !p.getUUID().equals(dueno(st))) return;
        CompoundTag a = alma(st);
        int u = a.getInt("usos") + 1;
        if (u >= 50) { u = 0; humor(st, 1); }
        a.putInt("usos", u);
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent e) {
        if (e.getPlayer() instanceof ServerPlayer p) uso(p);
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        if (e.getSource().getEntity() instanceof ServerPlayer p && e.getSource().getDirectEntity() == p) uso(p);
    }

    // ------------------------------------------------------------------ arreglos: se resiste según su humor

    private static final String[] RESISTE = {
            "«%s» voltea para otro lado: hoy no se deja.",
            "«%s» se hace la dormida. Ni la toques.",
            "«%s» está sentida contigo. Inténtalo luego.",
            "«%s» se zafa de tus manos con desprecio.",
            "«%s» hace como que no te conoce."};

    /**
     * ¿Se resiste a un arreglo o mejora? Si sí, cuenta la insistencia y avisa. Al tercer intento seguido se deja,
     * pero cae Berrinche. st es el objeto que se intenta arreglar (se modifica su humor e insistencia).
     */
    public static boolean resiste(ServerPlayer p, ItemStack st) {
        if (!burla(st)) return false;
        CompoundTag a = alma(st);
        int h = humor(a);
        double prob = h >= 60 ? 0 : h >= 40 ? 0.25 : h >= 20 ? 0.5 : 0.8;
        int ins = a.getInt("insist");
        if (prob <= 0) { a.putInt("insist", 0); return false; }
        if (ins >= 2) {
            a.putInt("insist", 0);
            humor(st, -10);
            if (p.getServer() != null) maldecir(p.getServer(), p.getUUID(), st, "berrinche");
            return false;
        }
        if (p.getRandom().nextDouble() < prob) {
            a.putInt("insist", ins + 1);
            p.displayClientMessage(Component.literal(String.format(RESISTE[p.getRandom().nextInt(RESISTE.length)],
                    st.getHoverName().getString())).withStyle(ChatFormatting.DARK_PURPLE), true);
            return true;
        }
        a.putInt("insist", 0);
        return false;
    }

    /** Jugadores a los que en este tick se les negó una fabricación (para devolver lo de la mesa si fue con clic normal). */
    private static final Set<UUID> RESISTIDO = new HashSet<>();

    /**
     * Lo llama el mixin de Item.onCraftedBy antes que nada. Si el resultado sale de una ligada de burla (cambiar mango,
     * incrustar, reparar juntando dos, netherita) y se resiste, deja el resultado vacío y devuelve true.
     * Con clic + mayúsculas eso basta (no se gasta nada); con clic normal la mesa la devuelve onCraftedEvent; en la herrería aquí.
     */
    public static boolean alFabricarArreglo(ItemStack st, ServerPlayer p) {
        AbstractContainerMenu m = p.containerMenu;
        if (m == null || !st.isDamageableItem()) return false;
        ItemStack orig = ItemStack.EMPTY;
        for (Slot s : m.slots) {
            if (s.container == p.getInventory() || s.getItem() == st) continue;
            if (burla(s.getItem())) { orig = s.getItem(); break; }
        }
        if (orig.isEmpty()) return false;
        // que no se pierda la liga al reparar juntando dos (vanilla no copia el NBT)
        if (!ligada(st)) {
            CompoundTag t = orig.getTag().copy();
            t.remove("Damage");
            t.remove("Enchantments");
            CompoundTag mio = st.getOrCreateTag();
            for (String k : t.getAllKeys()) if (!mio.contains(k)) mio.put(k, t.get(k));
        }
        if (!resiste(p, orig)) {
            CompoundTag a = alma(st);
            if (a != null) { a.putInt("insist", 0); a.putInt("humor", humor(alma(orig))); }
            return false;
        }
        st.setCount(0);
        if (m instanceof SmithingMenu) {
            for (int i = 0; i < 3; i++) {
                ItemStack x = m.getSlot(i).getItem();
                if (!x.isEmpty()) dar(p, x.copyWithCount(1));
            }
        } else {
            RESISTIDO.add(p.getUUID());
        }
        return true;
    }

    /** Clic normal en la mesa: la mesa se va a gastar; se le devuelve todo al jugador. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onCrafted(PlayerEvent.ItemCraftedEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !RESISTIDO.remove(p.getUUID())) return;
        Container inv = e.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack x = inv.getItem(i);
            if (!x.isEmpty()) dar(p, x.copyWithCount(1));
        }
    }

    /** Yunque: la decisión dura 5 s por objeto (el evento se dispara con cada cambio). */
    private record Decision(UUID id, long hasta, boolean resiste) {}

    private static final Map<UUID, Decision> YUNQUE = new HashMap<>();

    @SubscribeEvent
    public static void onAnvil(AnvilUpdateEvent e) {
        ItemStack l = e.getLeft();
        if (!burla(l) || e.getRight().isEmpty() || !(e.getPlayer() instanceof ServerPlayer p)) return;
        long ahora = p.serverLevel().getGameTime();
        Decision d = YUNQUE.get(p.getUUID());
        UUID id = id(l);
        if (d == null || !Objects.equals(d.id(), id) || ahora > d.hasta()) {
            d = new Decision(id, ahora + 100, resiste(p, l));
            YUNQUE.put(p.getUUID(), d);
        }
        if (d.resiste()) {
            e.setCanceled(true);
            if (p.containerMenu instanceof AnvilMenu am) am.getSlot(2).set(ItemStack.EMPTY);
        }
    }

    private Alma() {}
}
