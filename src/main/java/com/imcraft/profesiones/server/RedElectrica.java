package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.block.energia.EnergiaBlockEntity;
import com.imcraft.profesiones.block.energia.EnergiaData;
import com.imcraft.profesiones.block.energia.EnergiaTipo;
import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.world.WorldServices;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Cuenta de potencia (5.15.0). Cada segundo, en cada mundo: los aparatos encendidos (registrados con su consumo en u/s)
 * toman primero de lo que producen las fuentes caseras cercanas (panel, molino, pedal), luego de los generadores de
 * Refurbished (cada uno da {@code energia_generador} u/s) y al final de las baterías. Lo que sobra de las fuentes carga las
 * baterías. Si a un aparato no le alcanza, queda sin luz (las lámparas se apagan). Mientras no haya corte, la red da todo.
 * Consumos de los muebles de otros mods en {@code energia_consumos} ("expresión del id=u/s", la primera gana).
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class RedElectrica {

    /** Un aparato encendido. */
    public static final class Consumo {
        public double us;
        long hasta;
        public boolean ok = true;
        @Nullable Block bloque;
        /** Se revisa en cada segundo que siga prendido (lit/on). */
        boolean interruptor;
        public String nombre = "";
        List<BlockPos> gens;
        long gensHasta;
    }

    private static final Map<ResourceKey<Level>, Map<Long, Consumo>> CONSUMOS = new HashMap<>();
    /** Lo que les queda a los generadores de Refurbished en este segundo. */
    private static final Map<ResourceKey<Level>, Map<Long, Double>> GENERADORES = new HashMap<>();
    private static final Map<String, Double> CACHE = new HashMap<>();
    private static List<String> cacheDe;
    private static List<Pattern> patrones = List.of();

    public static Map<Long, Consumo> consumos(ServerLevel l) {
        return CONSUMOS.computeIfAbsent(l.dimension(), k -> new HashMap<>());
    }

    private static Map<Long, Double> generadores(ServerLevel l) {
        return GENERADORES.computeIfAbsent(l.dimension(), k -> new HashMap<>());
    }

    /** ¿Hay luz de la red (sin corte)? */
    public static boolean red(ServerLevel l) {
        return !KitConfig.settings().corte_servicios || !WorldServices.powerOut(l);
    }

    /**
     * Un aparato pide {@code us} u/s durante {@code ttl} ticks (vuelve a llamarse para seguir). Devuelve si tiene luz ahora:
     * el resultado del último segundo, o si es nuevo, si alcanza lo que hay.
     */
    public static boolean consumir(ServerLevel l, BlockPos pos, double us, int ttl, @Nullable Block bloque, boolean interruptor, String nombre) {
        Map<Long, Consumo> m = consumos(l);
        Consumo c = m.get(pos.asLong());
        if (c == null) {
            c = new Consumo();
            c.ok = red(l) || Energia.hay(l, pos, Math.max(1, (int) Math.ceil(us)));
            m.put(pos.asLong(), c);
        }
        c.us = us;
        c.hasta = Math.max(c.hasta, l.getGameTime() + ttl);
        c.bloque = bloque;
        c.interruptor = interruptor;
        c.nombre = nombre;
        return red(l) || c.ok;
    }

    public static void quitar(ServerLevel l, BlockPos pos) {
        consumos(l).remove(pos.asLong());
    }

    /** ¿Tiene luz el aparato registrado aquí? (true si no está registrado y la red da). */
    public static boolean ok(ServerLevel l, BlockPos pos) {
        if (red(l)) return true;
        Consumo c = consumos(l).get(pos.asLong());
        return c == null ? Energia.hay(l, pos, 1) : c.ok;
    }

    // ------------------------------------------------------------------ consumos de los muebles de otros mods

    /** u/s que gasta un bloque de otro mod según {@code energia_consumos}. */
    public static double consumoDe(Block b) {
        List<String> l = KitConfig.settings().energia_consumos;
        if (l != cacheDe) {
            cacheDe = l;
            CACHE.clear();
            List<Pattern> ps = new ArrayList<>();
            if (l != null) for (String x : l) {
                int i = x.lastIndexOf('=');
                if (i <= 0) continue;
                try {
                    ps.add(Pattern.compile(x.substring(0, i).trim()));
                } catch (Exception ignored) {
                    ps.add(Pattern.compile("(?!)"));
                }
            }
            patrones = ps;
        }
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(b);
        String s = String.valueOf(id);
        return CACHE.computeIfAbsent(s, k -> {
            for (int i = 0; i < patrones.size(); i++) {
                if (patrones.get(i).matcher(k).matches()) {
                    String x = cacheDe.get(i);
                    try {
                        return Double.parseDouble(x.substring(x.lastIndexOf('=') + 1).trim());
                    } catch (Exception e) {
                        return 1.0;
                    }
                }
            }
            return 1.0;
        });
    }

    /** Propiedad de encendido del bloque (lit u on), o null. */
    @Nullable
    public static BooleanProperty encendido(BlockState st) {
        for (Property<?> p : st.getProperties())
            if (p instanceof BooleanProperty bp && (p.getName().equals("lit") || p.getName().equals("on"))) return bp;
        return null;
    }

    /** Registra un mueble de otro mod que se usó o se prendió. Devuelve si tiene luz. */
    public static boolean usarMueble(ServerLevel l, BlockPos pos, BlockState st, boolean continuo) {
        BooleanProperty on = encendido(st);
        boolean inter = on != null;
        int ttl = inter ? 72000 : continuo ? 24000 : 200;
        String nombre = st.getBlock().getName().getString();
        return consumir(l, pos, consumoDe(st.getBlock()), ttl, st.getBlock(), inter, nombre);
    }

    // ------------------------------------------------------------------ cada segundo

    @SubscribeEvent
    public static void onTick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.level instanceof ServerLevel l) || l.getGameTime() % 20 != 7) return;
        procesar(l);
    }

    /** Fuentes caseras cargadas (panel, molino, pedal) y baterías del mundo. */
    private static void fuentes(ServerLevel l, List<EnergiaBlockEntity> prod, List<EnergiaBlockEntity> bat) {
        EnergiaData d = EnergiaData.get(l);
        for (BlockPos p : d.todas()) {
            if (!l.isLoaded(p)) continue;
            if (l.getBlockEntity(p) instanceof EnergiaBlockEntity b) {
                if (b.tipo() == EnergiaTipo.BANCO_BATERIAS) bat.add(b);
                else prod.add(b);
            }
        }
    }

    static void procesar(ServerLevel l) {
        KitConfig.Ajustes a = KitConfig.settings();
        long t = l.getGameTime();
        List<EnergiaBlockEntity> prod = new ArrayList<>(), bat = new ArrayList<>();
        fuentes(l, prod, bat);
        for (EnergiaBlockEntity b : prod) b.sobrante = b.desgaste >= 100 ? 0 : b.produccion;
        Map<Long, Double> gens = generadores(l);
        gens.clear();
        boolean red = red(l);
        double r2 = EnergiaBlockEntity.RADIO * EnergiaBlockEntity.RADIO;
        Iterator<Map.Entry<Long, Consumo>> it = consumos(l).entrySet().iterator();
        while (it.hasNext()) {
            var en = it.next();
            Consumo c = en.getValue();
            BlockPos pos = BlockPos.of(en.getKey());
            if (c.hasta < t) {
                it.remove();
                continue;
            }
            if (!l.isLoaded(pos)) continue;
            BlockState st = l.getBlockState(pos);
            if (c.bloque != null && st.getBlock() != c.bloque) {
                it.remove();
                continue;
            }
            if (c.interruptor) {
                BooleanProperty on = encendido(st);
                if (on == null) {
                    it.remove();
                    continue;
                }
                if (!st.getValue(on)) {   // apagado: no gasta (se queda registrado para cuando lo prendan)
                    c.ok = true;
                    continue;
                }
            }
            if (red) {
                c.ok = true;
                continue;
            }
            double falta = c.us;
            for (EnergiaBlockEntity b : prod) {
                if (falta <= 1e-9) break;
                if (b.sobrante <= 0 || b.getBlockPos().distSqr(pos) > r2) continue;
                double q = Math.min(falta, b.sobrante);
                b.sobrante -= q;
                falta -= q;
            }
            if (falta > 1e-9) {
                if (c.gens == null || t >= c.gensHasta) {
                    c.gens = generadoresCerca(l, pos, a.corte_radio_generador);
                    c.gensHasta = t + 100;
                }
                falta = deGeneradores(l, c.gens, falta, a);
            }
            if (falta > 1e-9) {
                List<EnergiaBlockEntity> bs = new ArrayList<>();
                for (EnergiaBlockEntity b : bat) if (b.disponible() > 1e-9 && b.getBlockPos().distSqr(pos) <= r2) bs.add(b);
                bs.sort((x, y) -> Double.compare(y.disponible(), x.disponible()));
                for (EnergiaBlockEntity b : bs) {
                    if (falta <= 1e-9) break;
                    falta -= b.sacar(falta);
                }
            }
            boolean ok = falta <= 1e-6;
            if (!ok && c.interruptor) apagar(l, pos, st);
            c.ok = ok;
        }
        // 5.15.2: lo que les sobra a los generadores armados encendidos carga las baterías cercanas
        for (var g : com.imcraft.profesiones.block.generador.GeneradorBlockEntity.de(l)) {
            if (!g.funcionando()) continue;
            long k = g.getBlockPos().asLong();
            double queda = gens.containsKey(k) ? gens.get(k) : g.potencia();
            List<EnergiaBlockEntity> bs = new ArrayList<>();
            for (EnergiaBlockEntity b : bat)
                if (b.desgaste < 100 && b.total() < b.capacidad() && b.getBlockPos().distSqr(g.getBlockPos()) <= r2) bs.add(b);
            bs.sort((x, y) -> Double.compare(x.total(), y.total()));
            for (EnergiaBlockEntity b : bs) {
                if (queda <= 1e-9) break;
                double q = b.meter(queda);
                queda -= q;
                g.entregar(q);
            }
            gens.put(k, queda);
        }
        // lo que sobró de las fuentes carga las baterías cercanas (la menos llena primero)
        for (EnergiaBlockEntity f : prod) {
            if (f.sobrante <= 0) continue;
            List<EnergiaBlockEntity> bs = new ArrayList<>();
            for (EnergiaBlockEntity b : bat)
                if (b.desgaste < 100 && b.total() < b.capacidad() && b.getBlockPos().distSqr(f.getBlockPos()) <= r2) bs.add(b);
            bs.sort((x, y) -> Double.compare(x.total(), y.total()));
            for (EnergiaBlockEntity b : bs) {
                if (f.sobrante <= 1e-9) break;
                f.sobrante -= b.meter(f.sobrante);
            }
        }
    }

    /** Toma de los generadores de Refurbished encendidos cerca; devuelve lo que falta. */
    static double deGeneradores(ServerLevel l, List<BlockPos> cerca, double falta, KitConfig.Ajustes a) {
        Map<Long, Double> gens = generadores(l);
        for (BlockPos g : cerca) {
            if (falta <= 1e-9) break;
            // 5.15.2: el generador armado da su potencia y anota lo pedido y lo entregado (gasta combustible por eso)
            var ga = l.getBlockEntity(g) instanceof com.imcraft.profesiones.block.generador.GeneradorBlockEntity x ? x : null;
            double queda = gens.containsKey(g.asLong()) ? gens.get(g.asLong()) : ga != null ? ga.potencia() : a.energia_generador;
            if (ga != null) ga.pedir(falta);
            double q = Math.min(falta, queda);
            gens.put(g.asLong(), queda - q);
            if (ga != null && q > 0) ga.entregar(q);
            falta -= q;
        }
        return falta;
    }

    /** Lo que les queda en este segundo a los generadores de Refurbished cerca. */
    static double generadoresLibre(ServerLevel l, BlockPos pos) {
        KitConfig.Ajustes a = KitConfig.settings();
        double s = 0;
        for (BlockPos g : generadoresCerca(l, pos, a.corte_radio_generador)) s += generadores(l).containsKey(g.asLong()) ? generadores(l).get(g.asLong())
                : l.getBlockEntity(g) instanceof com.imcraft.profesiones.block.generador.GeneradorBlockEntity x ? x.potencia() : a.energia_generador;
        return s;
    }

    /** Generadores de Refurbished encendidos a menos de r bloques. */
    public static List<BlockPos> generadoresCerca(ServerLevel level, BlockPos pos, int r) {
        List<BlockPos> out = new ArrayList<>();
        if (r <= 0) return out;
        int c0x = (pos.getX() - r) >> 4, c1x = (pos.getX() + r) >> 4;
        int c0z = (pos.getZ() - r) >> 4, c1z = (pos.getZ() + r) >> 4;
        long r2 = (long) r * r;
        for (int cx = c0x; cx <= c1x; cx++)
            for (int cz = c0z; cz <= c1z; cz++) {
                if (!level.hasChunk(cx, cz)) continue;
                LevelChunk chunk = level.getChunk(cx, cz);
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    BlockPos p = be.getBlockPos();
                    if (p.distSqr(pos) > r2) continue;
                    BlockState s = be.getBlockState();
                    ResourceLocation id = ForgeRegistries.BLOCKS.getKey(s.getBlock());
                    if (id == null || !id.getPath().endsWith("electricity_generator")) continue;
                    for (Property<?> pr : s.getProperties())
                        if (pr instanceof BooleanProperty bp && pr.getName().equals("powered") && s.getValue(bp)) out.add(p.immutable());
                }
            }
        // 5.15.2: generadores armados funcionando
        for (var g : com.imcraft.profesiones.block.generador.GeneradorBlockEntity.de(level))
            if (g.funcionando() && g.getBlockPos().distSqr(pos) <= r2) out.add(g.getBlockPos());
        return out;
    }

    private static void apagar(ServerLevel l, BlockPos pos, BlockState st) {
        BooleanProperty on = encendido(st);
        if (on != null && st.getValue(on)) l.setBlock(pos, st.setValue(on, false), 3);
    }

    // ------------------------------------------------------------------ multímetro

    /** Resumen de la zona (radio 12): producción, consumo, generadores y baterías. */
    public static List<String> resumen(ServerLevel l, BlockPos pos) {
        List<String> out = new ArrayList<>();
        double r2 = EnergiaBlockEntity.RADIO * EnergiaBlockEntity.RADIO;
        List<EnergiaBlockEntity> prod = new ArrayList<>(), bat = new ArrayList<>();
        fuentes(l, prod, bat);
        double p = 0, carga = 0, cap = 0;
        int nf = 0, nb = 0;
        for (EnergiaBlockEntity b : prod) if (b.getBlockPos().distSqr(pos) <= r2) { p += b.produccion; nf++; }
        for (EnergiaBlockEntity b : bat) if (b.getBlockPos().distSqr(pos) <= r2) { carga += b.total(); cap += b.capacidad(); nb++; }
        List<BlockPos> lg = generadoresCerca(l, pos, KitConfig.settings().corte_radio_generador);
        int ng = lg.size();
        double gen = 0;
        for (BlockPos g : lg) gen += l.getBlockEntity(g) instanceof com.imcraft.profesiones.block.generador.GeneradorBlockEntity x ? x.potencia()
                : KitConfig.settings().energia_generador;
        double cons = 0;
        int nc = 0, sin = 0;
        for (var e : consumos(l).entrySet()) {
            BlockPos q = BlockPos.of(e.getKey());
            if (q.distSqr(pos) > r2) continue;
            if (e.getValue().interruptor && l.isLoaded(q)) {
                BlockState st = l.getBlockState(q);
                BooleanProperty on = encendido(st);
                if (on != null && !st.getValue(on)) continue;
            }
            cons += e.getValue().us;
            nc++;
            if (!e.getValue().ok) sin++;
        }
        boolean red = red(l);
        out.add(red ? "Red: con luz (todo funciona hasta el corte)" : "Red: sin luz (corte)");
        out.add(String.format(java.util.Locale.ROOT, "Producen: %.1f u/s (%d fuente%s caseras)%s", p, nf, nf == 1 ? "" : "s",
                ng > 0 ? String.format(java.util.Locale.ROOT, " + %d generador%s (%.0f u/s)", ng, ng == 1 ? "" : "es", gen) : ""));
        out.add(String.format(java.util.Locale.ROOT, "Gastan: %.2f u/s (%d aparato%s%s)", cons, nc, nc == 1 ? "" : "s",
                sin > 0 ? ", " + sin + " sin luz" : ""));
        if (nb > 0) out.add(String.format(java.util.Locale.ROOT, "Baterías: %.0f / %.0f u (%d)", carga, cap, nb));
        else out.add("Baterías: ninguna cerca");
        if (!red) {
            double bal = p + gen - cons;
            if (bal >= 0) out.add(String.format(java.util.Locale.ROOT, "Balance: sobran %.1f u/s%s", bal, nb > 0 ? " (se cargan las baterías)" : ""));
            else if (carga > 0) out.add(String.format(java.util.Locale.ROOT, "Balance: faltan %.1f u/s: las baterías alcanzan ~%d min", -bal,
                    Math.max(1, Math.round(carga / -bal / 60))));
            else out.add(String.format(java.util.Locale.ROOT, "Balance: faltan %.1f u/s: algunos aparatos se quedan sin luz", -bal));
        }
        return out;
    }

    @SubscribeEvent
    public static void onParar(net.minecraftforge.event.server.ServerStoppedEvent e) {
        CONSUMOS.clear();
        GENERADORES.clear();
        com.imcraft.profesiones.block.generador.GeneradorBlockEntity.limpiar();
    }

    private RedElectrica() {}
}
