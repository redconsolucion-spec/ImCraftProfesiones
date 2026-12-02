package com.imcraft.profesiones.server;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.item.ModItems;
import com.imcraft.profesiones.item.RestosItem;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.*;

/**
 * Temperamentos de las épicas (4.21.5). El 30 % de las épicas nace con un temperamento; solo puede existir 1 objeto de cada
 * temperamento en el servidor (registro en SavedData). El lugar se libera si el objeto se rompe o se destruye; si despierta
 * (legendario) queda ocupado para siempre. Todo es oculto: nada sale en la descripción.
 * Tiempo de juego = tiempo conectado (se cuenta revisando cada 5 s a los jugadores conectados).
 *
 * Promesa: +5 daño (armadura: −15 % del daño recibido). Nace con 5 usos; su vida máxima = durabilidad ÷ desgaste ×
 * (Irrompibilidad + 1). Gana 0.5 % de su máximo cada 10 min encima. No se repara con nada. Llena = despierta legendaria.
 * Rota = «Restos de <nombre>». Tristeza: 10 min fuera del inventario de su portador (conectado) → sollozos, sin poder ni
 * crecimiento. Consuelo: 3 h seguidas encima.
 *
 * NBT del objeto "imcraft_temple" {t, id, nombre, desc, vida, max, rasgo, despierto, ren}.
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class Temperamentos {

    public static final String TAG = "imcraft_temple";
    /** Todos los temperamentos del diseño (§8b). */
    public static final List<String> TODOS = List.of("promesa", "codicia", "celos", "cobardia", "rencor", "vanidad",
            "sed_sangre", "pereza", "nostalgia", "lealtad");
    /** Los que ya están hechos (los demás llegan en 4.21.6-4.21.8). */
    public static final Set<String> HECHOS = Set.of("promesa");
    public static final List<String> RASGOS = List.of("renacer", "brasa", "sangre_viva", "inquebrantable", "ojos_buho");

    private static final double PROB = 0.30;
    private static final int REVISAR = 100;            // cada 5 s
    private static final int DIEZ_MIN = 12000;
    private static final int TRES_HORAS = 216000;
    private static final double CRECE = 0.005;          // 0.5 % del máximo cada 10 min
    private static final int USOS_INICIALES = 5;
    private static final int RENACER = 600;             // 1 punto cada 30 s

    // ------------------------------------------------------------------ datos del objeto

    public static CompoundTag temple(ItemStack st) {
        return st.isEmpty() ? null : st.getTagElement(TAG);
    }

    public static String tipo(ItemStack st) {
        CompoundTag t = temple(st);
        return t == null ? "" : t.getString("t");
    }

    public static boolean despierto(ItemStack st) {
        CompoundTag t = temple(st);
        return t != null && t.getBoolean("despierto");
    }

    /** Promesa que todavía no despierta (la que lleva la vida oculta). */
    public static boolean promesaViva(ItemStack st) {
        CompoundTag t = temple(st);
        return t != null && "promesa".equals(t.getString("t")) && !t.getBoolean("despierto");
    }

    private static UUID id(ItemStack st) {
        CompoundTag t = temple(st);
        return t != null && t.hasUUID("id") ? t.getUUID("id") : null;
    }

    /** Rasgo único, solo si ya despertó. */
    public static String rasgo(ItemStack st) {
        CompoundTag t = temple(st);
        return t != null && t.getBoolean("despierto") ? t.getString("rasgo") : "";
    }

    /** Nunca se parte ni se zafa (rasgo Inquebrantable). */
    public static boolean inquebrantable(ItemStack st) {
        return "inquebrantable".equals(rasgo(st));
    }

    // ------------------------------------------------------------------ registro del servidor

    public static final class Data extends SavedData {
        /** temperamento -> {estado: vivo|despierto, id, portador, fuera, triste, consuelo, crece} */
        final Map<String, CompoundTag> lugares = new HashMap<>();

        static Data get(MinecraftServer s) {
            return s.overworld().getDataStorage().computeIfAbsent(Data::load, Data::new, "imcraftprof_temperamentos");
        }

        static Data load(CompoundTag tag) {
            Data d = new Data();
            CompoundTag l = tag.getCompound("l");
            for (String k : l.getAllKeys()) d.lugares.put(k, l.getCompound(k));
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            CompoundTag l = new CompoundTag();
            lugares.forEach(l::put);
            tag.put("l", l);
            return tag;
        }

        CompoundTag de(UUID id) {
            if (id == null) return null;
            for (CompoundTag c : lugares.values()) if (c.hasUUID("id") && c.getUUID("id").equals(id)) return c;
            return null;
        }

        /** Libera el lugar del objeto (solo si sigue vivo; el de uno despierto queda ocupado para siempre). */
        void liberar(UUID id) {
            if (id == null) return;
            if (lugares.entrySet().removeIf(e -> e.getValue().hasUUID("id") && e.getValue().getUUID("id").equals(id)
                    && "vivo".equals(e.getValue().getString("estado")))) setDirty();
        }
    }

    private static boolean triste(MinecraftServer s, ItemStack st) {
        if (s == null) return false;
        CompoundTag l = Data.get(s).de(id(st));
        return l != null && l.getBoolean("triste");
    }

    // ------------------------------------------------------------------ nacer

    /** Lo llama Rareza al salir una épica (antes de avisar, para que el aviso ya lleve el nombre). */
    static void alNacer(ItemStack st, ServerPlayer p) {
        if (p.getServer() == null || temple(st) != null || Alma.burla(st)) return;
        RandomSource r = p.getRandom();
        if (r.nextDouble() >= PROB) return;
        Data d = Data.get(p.getServer());
        List<String> libres = new ArrayList<>();
        for (String t : TODOS) if (HECHOS.contains(t) && !d.lugares.containsKey(t)) libres.add(t);
        if (libres.isEmpty()) return;
        String t = libres.get(r.nextInt(libres.size()));

        CompoundTag tg = st.getOrCreateTagElement(TAG);
        UUID id = UUID.randomUUID();
        tg.putString("t", t);
        tg.putUUID("id", id);
        tg.putString("rasgo", RASGOS.get(r.nextInt(RASGOS.size())));
        String[] nom = elegirNombre(t, r);
        tg.putString("nombre", nom[0]);
        tg.putString("desc", nom[1]);
        if (t.equals("promesa")) {
            tg.putInt("max", vidaMaxima(st));
            tg.putInt("vida", USOS_INICIALES);
            barra(st);
        }
        Rareza.ponerNombreFijo(st, nom[1].isEmpty() ? nom[0] : nom[0] + ", " + nom[1]);

        CompoundTag l = new CompoundTag();
        l.putString("estado", "vivo");
        l.putUUID("id", id);
        l.putUUID("portador", p.getUUID());
        d.lugares.put(t, l);
        d.setDirty();
    }

    /** Durabilidad del metal ÷ desgaste total (componentes × rareza) × (Irrompibilidad + 1). */
    private static int vidaMaxima(ItemStack st) {
        CompoundTag c = st.getTagElement(Componentes.TAG);
        double desg = (c == null ? 1.0 : Componentes.desgaste(c)) * Rareza.desgaste(st);
        int irr = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.UNBREAKING, st);
        return Math.max(USOS_INICIALES * 2, (int) Math.round(st.getMaxDamage() / Math.max(0.05, desg) * (irr + 1)));
    }

    // ------------------------------------------------------------------ nombres (nombres_rareza.json → "temperamentos")

    private static JsonObject sec(String t) {
        JsonObject o = Rareza.nombresJson();
        if (!o.has("temperamentos")) return null;
        JsonObject ts = o.getAsJsonObject("temperamentos");
        return ts.has(t) ? ts.getAsJsonObject(t) : null;
    }

    private static String[] elegirNombre(String t, RandomSource r) {
        JsonObject s = sec(t);
        if (s != null && s.has("nombres")) {
            JsonArray a = s.getAsJsonArray("nombres");
            if (!a.isEmpty()) {
                JsonArray par = a.get(r.nextInt(a.size())).getAsJsonArray();
                return new String[]{par.get(0).getAsString(), par.size() > 1 ? par.get(1).getAsString() : ""};
            }
        }
        return new String[]{"Vael'thira", "Eco del Alba"};
    }

    private static String texto(String t, String clave, String porDefecto) {
        JsonObject s = sec(t);
        return s != null && s.has(clave) ? s.get(clave).getAsString() : porDefecto;
    }

    public static String nombreRasgo(String rasgo) {
        JsonObject o = Rareza.nombresJson();
        if (o.has("rasgos") && o.getAsJsonObject("rasgos").has(rasgo)) return o.getAsJsonObject("rasgos").get(rasgo).getAsString();
        return rasgo;
    }

    private static String sollozo(RandomSource r) {
        JsonElement el = Rareza.nombresJson().get("sollozos");
        if (el != null && el.isJsonArray() && !el.getAsJsonArray().isEmpty()) {
            JsonArray a = el.getAsJsonArray();
            return a.get(r.nextInt(a.size())).getAsString();
        }
        return "Escuchaste un sollozo a lo lejos…";
    }

    // ------------------------------------------------------------------ vida de la Promesa

    /** La barra de durabilidad muestra vida / máximo (la única pista). */
    private static void barra(ItemStack st) {
        CompoundTag t = temple(st);
        int m = st.getMaxDamage();
        if (t == null || m <= 0) return;
        double f = t.getInt("vida") / (double) Math.max(1, t.getInt("max"));
        st.setDamageValue(Math.max(0, Math.min(m - 1, (int) Math.round(m * (1 - f)))));
    }

    /**
     * Lo llama el mixin de ItemStack.hurt. Para una Promesa viva: gasta 1 uso por golpe (la Irrompibilidad y el desgaste ya
     * van en su máximo) y devuelve si se rompe. null = no es Promesa (sigue lo normal).
     */
    public static Boolean alGastar(ItemStack st, int cantidad, ServerPlayer p) {
        if (!promesaViva(st)) return null;
        if (cantidad <= 0) return false;
        CompoundTag t = temple(st);
        int vida = t.getInt("vida") - 1;
        t.putInt("vida", Math.max(0, vida));
        if (vida > 0) {
            barra(st);
            return false;
        }
        romper(st, p);
        st.setDamageValue(st.getMaxDamage());
        return true;
    }

    /** Se partió (hoja frágil) o se rompió: quedan los restos y se libera su lugar. */
    public static void romper(ItemStack st, ServerPlayer p) {
        CompoundTag t = temple(st);
        if (t == null || t.getBoolean("despierto")) return;
        if (p != null && p.getServer() != null) Data.get(p.getServer()).liberar(id(st));
        if (!"promesa".equals(t.getString("t")) || p == null) return;
        ItemStack restos = restos(st);
        ItemHandlerHelper.giveItemToPlayer(p, restos);
        p.displayClientMessage(Component.literal("«" + t.getString("nombre") + "» se hizo pedazos.")
                .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC), false);
        t.putBoolean("roto", true);
    }

    private static ItemStack restos(ItemStack st) {
        CompoundTag t = temple(st);
        String clave = Rareza.tipoClave(st);
        if (clave.isEmpty()) clave = st.getItem() instanceof ArmorItem a ? switch (a.getEquipmentSlot()) {
            case HEAD -> "helmet";
            case CHEST -> "chestplate";
            case LEGS -> "leggings";
            default -> "boots";
        } : "sword";
        Item it = ModItems.RESTOS.containsKey(clave) ? ModItems.RESTOS.get(clave).get() : ModItems.RESTOS.get("sword").get();
        ItemStack out = new ItemStack(it);
        CompoundTag r = out.getOrCreateTagElement(RestosItem.TAG);
        r.putString("nombre", t.getString("nombre"));
        String[] tg = Rareza.tipoGeneroPublico(st);
        r.putString("tipo", tg[0].toLowerCase(Locale.ROOT));
        r.putString("genero", tg[1]);
        r.putInt("usos", t.getInt("max"));
        r.putString("rasgo", nombreRasgo(t.getString("rasgo")));
        if (st.getItem() instanceof ArmorItem a) {
            r.putDouble("armadura", sumar(st, a.getEquipmentSlot(), true));
        } else {
            r.putDouble("dano", 1 + sumar(st, EquipmentSlot.MAINHAND, false) + 5);
        }
        out.setHoverName(Component.literal("Restos de " + t.getString("nombre"))
                .withStyle(s -> s.withColor(ChatFormatting.GRAY).withItalic(false)));
        return out;
    }

    private static double sumar(ItemStack st, EquipmentSlot slot, boolean armadura) {
        double v = 0;
        for (AttributeModifier m : st.getAttributeModifiers(slot).get(armadura ? Attributes.ARMOR : Attributes.ATTACK_DAMAGE))
            if (m.getOperation() == AttributeModifier.Operation.ADDITION) v += m.getAmount();
        return v;
    }

    // ------------------------------------------------------------------ despertar

    private static void despertar(MinecraftServer s, ServerPlayer p, ItemStack st, Data d) {
        CompoundTag t = temple(st);
        String tp = t.getString("t");
        t.putBoolean("despierto", true);
        CompoundTag l = d.lugares.get(tp);
        if (l != null) {
            l.putString("estado", "despierto");
            l.putBoolean("triste", false);
        }
        d.setDirty();
        Rareza.hacerLegendaria(st, p.getRandom());
        String nombre = t.getString("nombre") + ", " + texto(tp, "despierta", "Despierta");
        Rareza.ponerNombreFijo(st, nombre);
        st.setDamageValue(0);
        p.sendSystemMessage(Component.literal(texto(tp, "mensaje", "…")).withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
        String anuncio = texto(tp, "anuncio", "{jugador}: «{nombre}» despertó legendaria.")
                .replace("{jugador}", p.getGameProfile().getName()).replace("{nombre}", nombre);
        s.getPlayerList().broadcastSystemMessage(Component.literal(anuncio).withStyle(ChatFormatting.GOLD), false);
        p.level().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1f, 1f);
    }

    // ------------------------------------------------------------------ cada 5 s

    private record Hallado(ServerPlayer p, ItemStack st, boolean puesto) {}

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        MinecraftServer s = e.getServer();
        if (s.overworld().getGameTime() % REVISAR != 0) return;
        Data d = Data.get(s);

        Map<UUID, Hallado> hallados = new HashMap<>();
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            Inventory inv = p.getInventory();
            for (List<ItemStack> lista : List.of(inv.items, inv.armor, inv.offhand)) {
                for (int i = 0; i < lista.size(); i++) {
                    ItemStack st = lista.get(i);
                    UUID id = id(st);
                    if (id == null) continue;
                    boolean puesto = lista == inv.armor || lista == inv.offhand || (lista == inv.items && i == inv.selected);
                    hallados.putIfAbsent(id, new Hallado(p, st, puesto));
                    if (despierto(st)) rasgosEnInventario(p, st, puesto);
                }
            }
        }

        for (Map.Entry<String, CompoundTag> en : d.lugares.entrySet()) {
            CompoundTag l = en.getValue();
            if (!"vivo".equals(l.getString("estado")) || !"promesa".equals(en.getKey())) continue;
            Hallado h = hallados.get(l.getUUID("id"));
            if (h != null) promesaEncima(s, d, l, h);
            else promesaFuera(s, d, l);
        }
    }

    private static void promesaEncima(MinecraftServer s, Data d, CompoundTag l, Hallado h) {
        ItemStack st = h.st();
        l.putUUID("portador", h.p().getUUID());
        l.putInt("fuera", 0);
        if (l.getBoolean("triste")) {
            int c = l.getInt("consuelo") + REVISAR;
            if (c >= TRES_HORAS) {
                l.putBoolean("triste", false);
                c = 0;
                h.p().displayClientMessage(Component.literal("Sientes un calorcito en el pecho.")
                        .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
            }
            l.putInt("consuelo", c);
        } else {
            int cr = l.getInt("crece") + REVISAR;
            if (cr >= DIEZ_MIN) {
                cr -= DIEZ_MIN;
                CompoundTag t = temple(st);
                int max = Math.max(1, t.getInt("max"));
                int vida = Math.min(max, t.getInt("vida") + Math.max(1, (int) Math.round(max * CRECE)));
                t.putInt("vida", vida);
                if (vida >= max) {
                    l.putInt("crece", 0);
                    despertar(s, h.p(), st, d);
                    return;
                }
            }
            l.putInt("crece", cr);
        }
        barra(st); // por si algo le tocó la durabilidad (no se repara con nada)
        d.setDirty();
    }

    private static void promesaFuera(MinecraftServer s, Data d, CompoundTag l) {
        ServerPlayer port = l.hasUUID("portador") ? s.getPlayerList().getPlayer(l.getUUID("portador")) : null;
        if (port == null) return; // solo cuenta el tiempo conectado del portador
        l.putInt("consuelo", 0);
        int f = l.getInt("fuera") + REVISAR;
        l.putInt("fuera", f);
        if (f >= DIEZ_MIN && !l.getBoolean("triste")) l.putBoolean("triste", true);
        if (l.getBoolean("triste") && port.getRandom().nextInt(96) == 0) // ~1 cada 8 min
            port.displayClientMessage(Component.literal(sollozo(port.getRandom())).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), false);
        d.setDirty();
    }

    // ------------------------------------------------------------------ rasgos del legendario

    /** ¿Lo trae puesto o en la mano (armadura puesta; lo demás en la mano)? */
    private static boolean enUso(LivingEntity le, ItemStack st) {
        if (st.getItem() instanceof ArmorItem a) return le.getItemBySlot(a.getEquipmentSlot()) == st;
        return le.getMainHandItem() == st || le.getOffhandItem() == st;
    }

    private static void rasgosEnInventario(ServerPlayer p, ItemStack st, boolean puesto) {
        String r = rasgo(st);
        if (r.equals("ojos_buho") && puesto && enUso(p, st))
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, true, false, false));
        if (r.equals("renacer") && st.isDamaged()) {
            CompoundTag t = temple(st);
            int n = t.getInt("ren") + REVISAR;
            if (n >= RENACER) {
                n -= RENACER;
                st.setDamageValue(st.getDamageValue() - 1);
            }
            t.putInt("ren", n);
        }
    }

    /** Los que traen puestos o en la mano (para golpes y muertes). */
    private static List<ItemStack> enUso(LivingEntity le) {
        List<ItemStack> l = new ArrayList<>();
        for (EquipmentSlot s : EquipmentSlot.values()) {
            ItemStack st = le.getItemBySlot(s);
            if (temple(st) == null) continue;
            boolean armadura = st.getItem() instanceof ArmorItem;
            if (armadura == (s.getType() == EquipmentSlot.Type.ARMOR) || (!armadura && s == EquipmentSlot.MAINHAND)) l.add(st);
        }
        return l;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt(LivingHurtEvent e) {
        LivingEntity victima = e.getEntity();
        MinecraftServer s = victima.getServer();
        if (s == null) return;
        // la Promesa en la mano: +5 de daño (si no está triste)
        if (e.getSource().getEntity() instanceof ServerPlayer p && e.getSource().getDirectEntity() == p) {
            ItemStack st = p.getMainHandItem();
            if ("promesa".equals(tipo(st)) && !(st.getItem() instanceof ArmorItem) && (despierto(st) || !triste(s, st)))
                e.setAmount(e.getAmount() + 5);
            if (rasgo(st).equals("brasa") && victima.getMobType() == MobType.UNDEAD) victima.setSecondsOnFire(5);
        }
        // la Promesa puesta (armadura): −15 % por pieza; Brasa prende al no muerto que te pegue
        if (victima instanceof Player) {
            float mult = 1f;
            for (ItemStack st : enUso(victima)) {
                if (!(st.getItem() instanceof ArmorItem)) continue;
                if ("promesa".equals(tipo(st)) && (despierto(st) || !triste(s, st))) mult *= 0.85f;
                if (rasgo(st).equals("brasa") && e.getSource().getEntity() instanceof LivingEntity at
                        && at.getMobType() == MobType.UNDEAD) at.setSecondsOnFire(5);
            }
            if (mult < 1f) e.setAmount(e.getAmount() * mult);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer p)) return;
        for (ItemStack st : enUso(p)) {
            if (rasgo(st).equals("sangre_viva")) {
                p.heal(4f);
                return;
            }
        }
    }

    // ------------------------------------------------------------------ no se repara; destruido = se libera

    @SubscribeEvent
    public static void onAnvil(AnvilUpdateEvent e) {
        if (promesaViva(e.getLeft()) && !e.getRight().isEmpty()) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent e) {
        if (!(e.getEntity() instanceof ItemEntity ie) || !(e.getLevel() instanceof ServerLevel lv)) return;
        ItemStack st = ie.getItem();
        if (temple(st) == null || despierto(st)) return;
        Entity.RemovalReason r = ie.getRemovalReason();
        boolean destruido = r == Entity.RemovalReason.KILLED
                || (r == Entity.RemovalReason.DISCARDED && (ie.getY() < lv.getMinBuildHeight() || ie.getAge() >= ie.lifespan));
        if (destruido) Data.get(lv.getServer()).liberar(id(st));
    }

    // ------------------------------------------------------------------ habilidad (tecla R)

    /** El jugador apretó la tecla de habilidad. Ningún temperamento la usa todavía (la Codicia, en 4.21.6). */
    public static void habilidad(ServerPlayer p) {
        // a propósito vacío por ahora
    }

    private Temperamentos() {}
}
