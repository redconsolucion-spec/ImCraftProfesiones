package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.data.Heridas;
import com.imcraft.profesiones.network.HeridasPacket;
import com.imcraft.profesiones.network.Network;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 5.22.0 (entrega 1 de heridas): crea heridas según el daño, las ubica en una de las 17 partes y las sana con el tiempo.
 * <ul>
 *   <li><b>Qué herida:</b> zombi → rasguño, laceración o mordida; arma con filo → cortada; sin filo → golpe; otro bicho →
 *       laceración; flecha → flecha clavada; bala (TaCZ u otro proyectil «bullet») → bala alojada; fuego → quemadura;
 *       explosión → laceración (a veces quemadura); caída fuerte → fractura, si no golpe.</li>
 *   <li><b>Dónde:</b> con First Aid, en la parte que de verdad perdió vida (se compara la vida de las 8 partes antes del
 *       golpe y un tick después) y luego en una sub-parte al azar (antebrazo, mano…). Si la armadura lo paró todo, no
 *       hay herida. Sin First Aid, por pesos según el tipo.</li>
 *   <li>Guardadas en el NBT del jugador (llave propia que NO se copia al morir: el personaje nuevo empieza sano).</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class HeridasCuerpo {

    private static final String KEY = ImcraftProfesiones.MODID + "_heridas";
    private static final long TICKS_DIA = 24000L;
    private static final int MAX = 24;

    /** Vida de las 8 partes justo antes de los golpes de este tick. */
    private static final Map<UUID, float[]> ANTES = new HashMap<>();
    /** Golpes por ubicar: tipo y tick. */
    private static final Map<UUID, List<Pendiente>> PENDIENTES = new HashMap<>();

    private record Pendiente(String tipo, long tick, float monto) {}

    private static boolean activas() {
        return KitConfig.settings().heridas_activas;
    }

    // ------------------------------------------------------------------ guardado

    public static List<Heridas.Herida> lista(Player p) {
        List<Heridas.Herida> out = new ArrayList<>();
        ListTag l = p.getPersistentData().getList(KEY, Tag.TAG_COMPOUND);
        for (int i = 0; i < l.size(); i++) {
            CompoundTag t = l.getCompound(i);
            if (Heridas.tipo(t.getString("t")) == null || Heridas.parte(t.getString("p")) == null) continue;
            out.add(new Heridas.Herida(t.getString("t"), t.getString("p"), t.getLong("i"), t.getLong("s"), t.getLong("b")));
        }
        return out;
    }

    private static void guardar(Player p, List<Heridas.Herida> lista) {
        ListTag l = new ListTag();
        for (Heridas.Herida h : lista) {
            CompoundTag t = new CompoundTag();
            t.putString("t", h.tipo());
            t.putString("p", h.parte());
            t.putLong("i", h.inicio());
            t.putLong("s", h.sana());
            t.putLong("b", h.sangraHasta());
            l.add(t);
        }
        p.getPersistentData().put(KEY, l);
    }

    public static void sync(ServerPlayer p) {
        Network.sendTo(p, new HeridasPacket(lista(p)));
    }

    /** Agrega una herida; si ya hay una igual en esa parte, la renueva (vuelve a sangrar, tarda más en cerrar). */
    public static void agregar(ServerPlayer p, String tipo, String parte) {
        Heridas.Tipo t = Heridas.tipo(tipo);
        if (t == null || Heridas.parte(parte) == null) return;
        long ahora = p.level().getGameTime();
        long sana = ahora + (long) (t.dias() * TICKS_DIA);
        long sangra = t.sangra() > 0 ? ahora + t.sangra() * 20L : 0;
        List<Heridas.Herida> l = lista(p);
        for (int i = 0; i < l.size(); i++) {
            Heridas.Herida h = l.get(i);
            if (h.tipo().equals(tipo) && h.parte().equals(parte)) {
                l.set(i, new Heridas.Herida(tipo, parte, h.inicio(), Math.max(h.sana(), sana), Math.max(h.sangraHasta(), sangra)));
                guardar(p, l);
                sync(p);
                return;
            }
        }
        if (l.size() >= MAX) {
            // se olvida la más leve y vieja
            int peor = 0;
            for (int i = 1; i < l.size(); i++) {
                Heridas.Herida a = l.get(i), b = l.get(peor);
                if (a.gravedad() < b.gravedad() || (a.gravedad() == b.gravedad() && a.inicio() < b.inicio())) peor = i;
            }
            l.remove(peor);
        }
        l.add(new Heridas.Herida(tipo, parte, ahora, sana, sangra));
        guardar(p, l);
        sync(p);
    }

    public static void limpiar(ServerPlayer p) {
        p.getPersistentData().remove(KEY);
        sync(p);
    }

    // ------------------------------------------------------------------ qué herida

    private static boolean esZombi(Entity e) {
        if (e instanceof Zombie) return true;
        if (e == null) return false;
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
        if (id == null) return false;
        String s = id.getPath();
        return s.contains("zombie") || s.contains("walker") || s.contains("infected") || s.contains("undead");
    }

    private static boolean esBala(Entity direct) {
        if (direct == null) return false;
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(direct.getType());
        String s = (id == null ? "" : id.toString()) + " " + direct.getClass().getName().toLowerCase();
        return s.contains("bullet") || s.contains("tacz");
    }

    private static boolean filo(ItemStack st) {
        if (st.isEmpty()) return false;
        if (st.getItem() instanceof SwordItem || st.getItem() instanceof AxeItem) return true;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(st.getItem());
        String s = id == null ? "" : id.getPath();
        return s.contains("machete") || s.contains("cuchillo") || s.contains("knife") || s.contains("lanza")
                || s.contains("spear") || s.contains("sword") || s.contains("espada") || s.contains("hacha") || s.contains("blade");
    }

    /** El tipo de herida de este daño, o null si no deja (hambre, ahogo, magia, frío…). */
    private static String clasificar(DamageSource src, float monto, RandomSource r) {
        if (src.is(DamageTypeTags.IS_FIRE)) return "quemadura";
        if (src.is(DamageTypeTags.IS_EXPLOSION)) return r.nextFloat() < 0.3F ? "quemadura" : "laceracion";
        if (src.is(DamageTypeTags.IS_FALL)) {
            if (monto >= 10 || (monto >= 6 && r.nextFloat() < 0.5F)) return "fractura";
            return monto >= 3 ? "golpe" : null;
        }
        if (src.is(DamageTypes.CACTUS) || src.is(DamageTypes.SWEET_BERRY_BUSH)) return "rasguno";
        if (src.is(DamageTypes.FALLING_ANVIL) || src.is(DamageTypes.FALLING_BLOCK) || src.is(DamageTypes.FALLING_STALACTITE))
            return monto >= 8 ? "fractura" : "golpe";
        Entity direct = src.getDirectEntity();
        Entity atacante = src.getEntity();
        if (direct instanceof Projectile || esBala(direct)) {
            if (esBala(direct)) return "bala";
            if (direct instanceof AbstractArrow) return "flecha";
            return monto >= 3 ? "golpe" : null; // bola de nieve, huevo, fuego de blaze ya es fuego
        }
        if (esZombi(atacante)) {
            float x = r.nextFloat();
            return x < 0.55F ? "rasguno" : x < 0.85F ? "laceracion" : "mordida";
        }
        if (atacante instanceof LivingEntity le) {
            ItemStack arma = le.getMainHandItem();
            if (filo(arma)) return "cortada";
            if (le instanceof Player || !arma.isEmpty()) return monto >= 3 ? "golpe" : null;
            return "laceracion"; // garras o dientes de otros bichos
        }
        return null;
    }

    // ------------------------------------------------------------------ dónde

    private static final String[][] SUB = {
            {"cabeza", "cabeza", "cabeza", "cuello", "cuello"},
            {"pecho", "pecho", "abdomen", "abdomen", "ingle"},
            {"antebrazo_izq", "antebrazo_izq", "mano_izq", "mano_izq", "brazo_izq"},
            {"antebrazo_der", "antebrazo_der", "mano_der", "mano_der", "brazo_der"},
            {"muslo_izq", "espinilla_izq"},
            {"muslo_der", "espinilla_der"},
            {"pie_izq"},
            {"pie_der"}};

    /** Peso de cada parte de First Aid sin First Aid, por tipo. */
    private static int faAlAzar(String tipo, RandomSource r) {
        int[] w = switch (tipo) {
            case "fractura" -> new int[]{0, 1, 2, 2, 5, 5, 3, 3};
            case "mordida", "rasguno", "laceracion" -> new int[]{2, 3, 6, 6, 2, 2, 1, 1};
            case "quemadura" -> new int[]{1, 2, 4, 4, 2, 2, 2, 2};
            default -> new int[]{2, 5, 3, 3, 3, 3, 1, 1};
        };
        int total = 0;
        for (int v : w) total += v;
        int x = r.nextInt(total);
        for (int i = 0; i < w.length; i++) {
            if ((x -= w[i]) < 0) return i;
        }
        return 1;
    }

    private static String sub(int fa, String tipo, RandomSource r) {
        String[] op = SUB[fa];
        // las caídas no rompen manos sino antebrazos; las fracturas de pierna, en la espinilla más que en el muslo
        if (tipo.equals("fractura") && (fa == 2 || fa == 3)) return op[0];
        return op[r.nextInt(op.length)];
    }

    // ------------------------------------------------------------------ eventos

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void antes(LivingAttackEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !activas()) return;
        ANTES.computeIfAbsent(p.getUUID(), k -> FirstAidCompat.vidas(p));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void golpe(LivingHurtEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !activas() || e.getAmount() <= 0.5F) return;
        if (p.isCreative() || p.isSpectator()) return;
        String tipo = clasificar(e.getSource(), e.getAmount(), p.getRandom());
        if (tipo == null) return;
        PENDIENTES.computeIfAbsent(p.getUUID(), k -> new ArrayList<>()).add(new Pendiente(tipo, p.level().getGameTime(), e.getAmount()));
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.side != LogicalSide.SERVER || !(e.player instanceof ServerPlayer p)) return;
        long ahora = p.level().getGameTime();
        List<Pendiente> pend = PENDIENTES.get(p.getUUID());
        if (pend != null && !pend.isEmpty() && pend.get(0).tick() < ahora) {
            PENDIENTES.remove(p.getUUID());
            float[] antes = ANTES.remove(p.getUUID());
            float[] despues = antes != null ? FirstAidCompat.vidas(p) : null;
            if (p.isAlive()) ubicar(p, pend, antes, despues);
        } else if (pend == null && ANTES.containsKey(p.getUUID()) && (ahora + p.getId()) % 20 == 0) {
            ANTES.remove(p.getUUID()); // golpe que no dolió
        }
        // sanar solas
        if ((ahora + p.getId()) % 200 == 0) {
            List<Heridas.Herida> l = lista(p);
            if (l.removeIf(h -> h.sana() <= ahora)) {
                guardar(p, l);
                sync(p);
            }
        }
    }

    private static void ubicar(ServerPlayer p, List<Pendiente> pend, float[] antes, float[] despues) {
        RandomSource r = p.getRandom();
        // partes de First Aid que perdieron vida, de mayor a menor
        List<Integer> heridas = new ArrayList<>();
        if (antes != null && despues != null) {
            for (int i = 0; i < antes.length; i++) if (antes[i] - despues[i] > 0.01F) heridas.add(i);
            heridas.sort((a, b) -> Float.compare(antes[b] - despues[b], antes[a] - despues[a]));
            if (heridas.isEmpty()) return; // la armadura lo paró todo
        }
        int n = 0;
        for (Pendiente pe : pend) {
            int fa;
            if (!heridas.isEmpty()) fa = heridas.get(Math.min(n, heridas.size() - 1));
            else fa = faAlAzar(pe.tipo(), r);
            String tipo = pe.tipo();
            // las fracturas solo en extremidades; en torso o cabeza queda en golpe
            if (tipo.equals("fractura") && fa < 2) tipo = "golpe";
            agregar(p, tipo, sub(fa, tipo, r));
            // explosiones y caídas fuertes reparten en varias partes
            n++;
        }
        // una explosión o caída que dañó más partes deja golpes en las demás
        for (int i = n; i < Math.min(heridas.size(), 3); i++) {
            String tipo = pend.get(0).tipo().equals("quemadura") ? "quemadura" : "golpe";
            agregar(p, tipo, sub(heridas.get(i), tipo, r));
        }
    }

    @SubscribeEvent
    public static void entrar(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) sync(p);
    }

    @SubscribeEvent
    public static void reaparecer(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) sync(p);
    }

    @SubscribeEvent
    public static void cambiarMundo(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) sync(p);
    }

    @SubscribeEvent
    public static void salir(PlayerEvent.PlayerLoggedOutEvent e) {
        ANTES.remove(e.getEntity().getUUID());
        PENDIENTES.remove(e.getEntity().getUUID());
    }

    private HeridasCuerpo() {}
}
