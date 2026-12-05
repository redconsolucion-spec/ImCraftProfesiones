package com.imcraft.profesiones.server;

import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.data.Mochilas;
import com.imcraft.profesiones.data.Skills;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * 5.19.1: tabla única de requisitos duros de nivel ({@code requisitos_nivel} en ajustes). Sin el nivel no se puede
 * fabricar; «imposible» = nadie lo fabrica. La revisan la mesa de trabajo y todas las mesas ({@link RecipeLock}), la mesa
 * de herrería, las mesas de TaCZ (mixin), desarmar autos y poner refuerzos de acero. Lo «suave» (solo fallas) no va aquí:
 * eso lo dan los temas ({@code Temas}).
 */
public final class Requisitos {

    // ------------------------------------------------------------ revisar

    /** Qué te falta para fabricar este objeto («necesitas Mecánica 3 (tienes 1).»), o null si puedes. */
    @Nullable
    public static String falta(Player p, ItemStack st) {
        if (p == null || st.isEmpty() || p.getAbilities().instabuild) return null;
        return texto(p, regla(st));
    }

    /** Lo mismo para una acción ("desarmar_auto", "refuerzo_acero"). */
    @Nullable
    public static String faltaAccion(Player p, String accion) {
        if (p == null || p.getAbilities().instabuild) return null;
        String clave = "accion:" + accion;
        for (KitConfig.Requisito r : reglas()) if (r.objetos != null && r.objetos.contains(clave)) return texto(p, r);
        return null;
    }

    /** ¿Lo que falta es porque nadie lo puede fabricar? (para el encabezado del aviso) */
    public static boolean imposible(ItemStack st) {
        KitConfig.Requisito r = regla(st);
        return r != null && r.imposible;
    }

    @Nullable
    private static String texto(Player p, @Nullable KitConfig.Requisito r) {
        if (r == null) return null;
        if (r.imposible) return "esto no se puede fabricar.";
        if (r.niveles == null || r.niveles.isEmpty()) return null;
        StringBuilder falta = new StringBuilder();
        for (var e : r.niveles.entrySet()) {
            int tiene = SkillData.level(p, e.getKey());
            if (tiene >= e.getValue()) continue;
            Skills.Skill s = Skills.get(e.getKey());
            if (falta.length() > 0) falta.append(", ");
            falta.append(s != null ? s.name() : e.getKey()).append(' ').append(e.getValue()).append(" (tienes ").append(tiene).append(')');
        }
        return falta.length() == 0 ? null : "necesitas " + falta + ".";
    }

    // ------------------------------------------------------------ buscar la regla

    private static List<KitConfig.Requisito> cacheDe;
    private static final Map<Item, Optional<KitConfig.Requisito>> CACHE = new IdentityHashMap<>();

    private static List<KitConfig.Requisito> reglas() {
        List<KitConfig.Requisito> l = KitConfig.get().requisitos_nivel;
        return l != null ? l : List.of();
    }

    /** La primera regla que coincide con el objeto, o null. Las armas de TaCZ se revisan por su NBT (sin caché). */
    @Nullable
    public static synchronized KitConfig.Requisito regla(ItemStack st) {
        List<KitConfig.Requisito> l = reglas();
        if (l != cacheDe) {
            CACHE.clear();
            cacheDe = l;
        }
        if (esArmaTacz(st)) {
            for (KitConfig.Requisito r : l) if (coincideAlguno(r, st)) return r;
            return null;
        }
        return CACHE.computeIfAbsent(st.getItem(), it -> {
            for (KitConfig.Requisito r : l) if (coincideAlguno(r, st)) return Optional.of(r);
            return Optional.empty();
        }).orElse(null);
    }

    private static boolean coincideAlguno(KitConfig.Requisito r, ItemStack st) {
        if (r.objetos == null) return false;
        for (String pat : r.objetos) if (coincide(pat, st)) return true;
        return false;
    }

    public static boolean coincide(String pat, ItemStack st) {
        if (pat == null || pat.isBlank() || pat.startsWith("accion:")) return false;
        if (pat.startsWith("tacz_tipo:")) {
            String tipo = tipoArma(st);
            return tipo != null && tipo.equalsIgnoreCase(pat.substring(10));
        }
        if (pat.startsWith("tacz_arma:")) {
            String id = gunId(st);
            return id != null && glob(pat.substring(10), id);
        }
        return RecipeLock.matches(pat, st);
    }

    private static final Map<String, Pattern> GLOBS = new ConcurrentHashMap<>();

    private static boolean glob(String pat, String s) {
        if (!pat.contains("*")) return pat.equals(s);
        return GLOBS.computeIfAbsent(pat, k -> Pattern.compile(Pattern.quote(k).replace("*", "\\E.*\\Q"))).matcher(s).matches();
    }

    // ------------------------------------------------------------ TaCZ (sin dependencia: NBT y reflexión)

    private static boolean esArmaTacz(ItemStack st) {
        return gunId(st) != null;
    }

    @Nullable
    public static String gunId(ItemStack st) {
        CompoundTag t = st.getTag();
        return t != null && t.contains("GunId") ? t.getString("GunId") : null;
    }

    private static final Map<String, String> TIPOS = new ConcurrentHashMap<>();
    private static Method getIndex, getType;
    private static boolean sinApi;

    /** Tipo del arma de TaCZ (pistol, shotgun, smg, rifle, dmr, mg, sniper, rpg), o null. */
    @Nullable
    public static String tipoArma(ItemStack st) {
        String id = gunId(st);
        if (id == null || sinApi) return null;
        String t = TIPOS.get(id);
        if (t != null) return t.isEmpty() ? null : t;
        try {
            if (getIndex == null) {
                Class<?> api = Class.forName("com.tacz.guns.api.TimelessAPI");
                getIndex = api.getMethod("getCommonGunIndex", ResourceLocation.class);
            }
            ResourceLocation rl = ResourceLocation.tryParse(id);
            Object opt = rl == null ? Optional.empty() : getIndex.invoke(null, rl);
            String tipo = "";
            if (opt instanceof Optional<?> o && o.isPresent()) {
                Object idx = o.get();
                if (getType == null) getType = idx.getClass().getMethod("getType");
                Object v = getType.invoke(idx);
                if (v != null) tipo = v.toString();
            }
            TIPOS.put(id, tipo);
            return tipo.isEmpty() ? null : tipo;
        } catch (Throwable e) {
            sinApi = true;
            return null;
        }
    }

    // ------------------------------------------------------------ tabla por defecto (PROPUESTA_NIVELES §7-§8)

    public static List<KitConfig.Requisito> porDefecto() {
        List<KitConfig.Requisito> l = new ArrayList<>();
        String P = "imcraftprof:";
        // --- acciones
        l.add(r("Desarmar autos", "mecanica 2", "accion:desarmar_auto"));
        l.add(r("Poner refuerzos de acero al auto", "mecanica 3", "accion:refuerzo_acero"));
        // --- TaCZ: armas por tipo, mesas, munición y accesorios
        l.add(r("Pistolas y escopetas", "punteria 5", "tacz_tipo:pistol", "tacz_tipo:shotgun"));
        l.add(r("Subfusiles, rifles y ametralladoras", "punteria 6", "tacz_tipo:smg", "tacz_tipo:rifle", "tacz_tipo:mg"));
        l.add(r("Tiradores, francotiradores y lanzacohetes", "punteria 7", "tacz_tipo:dmr", "tacz_tipo:sniper", "tacz_tipo:rpg"));
        l.add(r("Mesa de armero", "punteria 5, herreria 4", "tacz:gun_smith_table"));
        l.add(r("Mesa de armas A", "punteria 5", "tacz:workbench_a"));
        l.add(r("Mesa de armas B", "punteria 6", "tacz:workbench_b"));
        l.add(r("Mesa de armas C", "punteria 7", "tacz:workbench_c"));
        l.add(r("Munición, cajas de munición y accesorios", "punteria 4", "tacz:ammo", "tacz:ammo_box", "tacz:attachment"));
        // --- imposibles
        l.add(r("Vehículos militares (solo en bases militares)", "imposible", "vehicle_restored:tank", "vehicle_restored:compact_helicopter",
                "vehicle_restored:sports_plane", "vehicle_restored:tank_shell", "vehicle_restored:tank_bullet",
                "vehicle_restored:bullet_belt", "vehicle_restored:light_shell_pack"));
        l.add(r("Máquinas de Engineer's Decor (no usan nuestra red)", "imposible", "engineersdecor:small_solar_panel",
                "engineersdecor:small_freezer", "engineersdecor:small_electrical_furnace", "engineersdecor:small_lab_furnace",
                "engineersdecor:small_tree_cutter", "engineersdecor:small_block_breaker", "engineersdecor:factory_placer",
                "engineersdecor:small_milking_machine", "engineersdecor:small_mineral_smelter", "engineersdecor:small_waste_incinerator",
                "engineersdecor:small_fluid_funnel", "engineersdecor:factory_hopper", "engineersdecor:factory_dropper"));
        // --- Vehicle Restored
        l.add(r("Motores eléctricos", "mecanica 5, electronica 4", "vehicle_restored:*_electric_engine"));
        l.add(r("Motores de netherita", "mecanica 6", "vehicle_restored:netherite_*_engine"));
        l.add(r("Motores de diamante", "mecanica 5", "vehicle_restored:diamond_*_engine"));
        l.add(r("Motores grandes", "mecanica 4", "vehicle_restored:iron_large_engine", "vehicle_restored:gold_large_engine"));
        l.add(r("Motores chicos", "mecanica 3", "vehicle_restored:iron_small_engine", "vehicle_restored:gold_small_engine"));
        l.add(r("Mesa de vehículos", "mecanica 3", "vehicle_restored:workstation"));
        l.add(r("Taller avanzado, surtidor y tambo industrial", "mecanica 6", "vehicle_restored:advanced_workshop",
                "vehicle_restored:gas_pump", "vehicle_restored:industrial_fuel_drum"));
        l.add(r("Chasis de autos grandes", "mecanica 10, herreria 10", P + "chasis_*"));
        // --- Mecánica
        l.add(r("Trampa para ratas", "mecanica 1", P + "trampa_ratas"));
        l.add(r("Toma del almacén", "mecanica 2", P + "toma_almacen"));
        l.add(r("Tubo de vidrio", "mecanica 2", P + "tubo_vidrio"));
        l.add(r("Terminal directa", "mecanica 3", P + "terminal_directa"));
        l.add(r("Candado de bodega", "mecanica 3", P + "candado_almacen"));
        l.add(r("Generador armado (bastidor)", "mecanica 3", P + "generador"));
        l.add(r("Terminal de red", "mecanica 4", P + "terminal_red"));
        l.add(r("Turbina de río", "mecanica 4", P + "turbina_rio"));
        l.add(r("Motor diésel", "mecanica 4", P + "motor_diesel"));
        l.add(r("Compresor de aire", "mecanica 5, electronica 2", P + "compresor_aire"));
        l.add(r("Succionador", "mecanica 5, electronica 3", P + "succionador"));
        l.add(r("Generador de biogás", "mecanica 5", P + "generador_biogas"));
        l.add(r("Prensa compactadora", "mecanica 6", P + "prensa_compactadora"));
        l.add(r("Bóveda industrial", "mecanica 7, herreria 6, electronica 4", P + "boveda_industrial", P + "ampliacion_industrial"));
        // --- Herrería
        l.add(r("Tubo de metal", "herreria 2", P + "tubo_metal"));
        l.add(r("Gabinete", "herreria 4, mecanica 2", P + "gabinete_mediano", P + "ampliacion_mediano"));
        l.add(r("Barra de cierre", "herreria 4", P + "barra_cierre"));
        l.add(r("Soplete", "herreria 4", P + "soplete"));
        l.add(r("Caldera de vapor", "herreria 5", P + "caldera_vapor"));
        l.add(r("Depósito grande", "herreria 5", P + "deposito_grande"));
        l.add(r("Contenedor grande", "herreria 6, mecanica 4", P + "contenedor_grande", P + "ampliacion_grande"));
        l.add(r("Titanio", "herreria 6", "mcore:titanium_*"));
        l.add(r("Netherita", "herreria 7", "minecraft:netherite_*"));
        l.add(r("Caja fuerte reforzada", "herreria 5", "steelhold:reinforced_safe", "steelhold:reinforced_upgrade_kit"));
        l.add(r("Caja fuerte de banco", "herreria 6", "steelhold:bank_safe", "steelhold:bank_upgrade_kit"));
        l.add(r("Caja fuerte bóveda", "herreria 7", "steelhold:vault_safe", "steelhold:vault_upgrade_kit"));
        l.add(r("Juggernaut", "herreria 7, costura 5", "marbledsarsenal:*juggernaut*"));
        l.add(r("Traje hazmat", "costura 5, quimica 4", "marbledsarsenal:*hazmat*"));
        l.add(r("Blindaje pesado (portaplacas pesado, antimotines, SWAT, militar, invierno)", "costura 5, herreria 4",
                "marbledsarsenal:*plate_carrier_heavy*", "marbledsarsenal:*riot*", "marbledsarsenal:*swat*",
                "marbledsarsenal:*military_armor*", "marbledsarsenal:*winter*"));
        // --- Electrónica
        l.add(r("Manómetro", "electronica 2", P + "manometro"));
        l.add(r("Panel solar", "electronica 2", P + "panel_solar", P + "kit_panel_solar"));
        l.add(r("Bobina de cobre", "electronica 3", P + "bobina_cobre"));
        l.add(r("Banco de baterías", "electronica 3", P + "banco_baterias", P + "kit_banco_baterias"));
        l.add(r("Molino de viento", "electronica 3", P + "molino_viento", P + "kit_molino_viento"));
        l.add(r("Cámara fría", "electronica 4, mecanica 3", P + "camara_fria"));
        l.add(r("Inversor", "electronica 4", P + "inversor"));
        l.add(r("Termorregulador", "electronica 4", "toughasnails:thermoregulator"));
        l.add(r("Congelador", "electronica 5, mecanica 4", P + "equipo_congelador"));
        l.add(r("Terminal de mano", "electronica 5, mecanica 3", P + "terminal_mano"));
        l.add(r("Centralita", "electronica 5", P + "centralita"));
        l.add(r("Transferencia automática", "electronica 6", P + "transferencia_automatica"));
        l.add(r("Prensa de aceite eléctrica", "electronica 6", P + "prensa_electrica"));
        // --- Carpintería
        l.add(r("Arcón de tablones", "carpinteria 1", P + "arcon_chico"));
        l.add(r("Fuelle de pedal", "carpinteria 2", P + "fuelle_pedal"));
        l.add(r("Rueda hidráulica", "carpinteria 5", P + "rueda_hidraulica"));
        l.add(r("Prensa de tornillo", "carpinteria 6", P + "prensa_tornillo"));
        // --- Costura (mochilas según data/Mochilas y mejoras grandes)
        for (Mochilas.Mochila m : Mochilas.TODAS.values())
            if (m.costura() > 0) l.add(r(m.nombre(), "costura " + m.costura(), P + m.itemId()));
        l.add(r("Cinturón de cadera y armazón de aluminio", "costura 5", P + "cinturon_cadera", P + "armazon_aluminio"));
        l.add(r("Doble fondo", "costura 6", P + "doble_fondo"));
        // --- Química
        l.add(r("Purificador de agua", "quimica 2", "toughasnails:water_purifier"));
        l.add(r("Reactor, decantador y tanque grande", "quimica 5", P + "reactor_biodiesel", P + "decantador", P + "tanque_grande_reactor"));
        l.add(r("TNT y cargas de fuego", "quimica 6", "minecraft:tnt", "minecraft:tnt_minecart", "minecraft:fire_charge"));
        // --- Primeros auxilios
        l.add(r("Instrumental", "primeros_auxilios 5", P + "instrumental"));
        l.add(r("Soporte de pociones", "primeros_auxilios 5", "minecraft:brewing_stand"));
        l.add(r("Inyectores y desfibrilador", "primeros_auxilios 6", "firstaid:*_injector", "firstaid:defibrillator"));
        // --- Albañilería, Agricultura, Tala, Puntería
        l.add(r("Alto horno", "albanileria 5", "minecraft:blast_furnace"));
        l.add(r("Compostera", "agricultura 1", P + "compostera"));
        l.add(r("Molino", "agricultura 3", P + "molino"));
        l.add(r("Biodigestor", "agricultura 4", P + "biodigestor"));
        l.add(r("Carbonera", "tala 2", P + "carbonera"));
        l.add(r("Ballesta", "punteria 3", "minecraft:crossbow"));
        return l;
    }

    /** niveles: "mecanica 5, electronica 2" o "imposible". */
    private static KitConfig.Requisito r(String nombre, String niveles, String... objetos) {
        KitConfig.Requisito q = new KitConfig.Requisito();
        q.nombre = nombre;
        q.objetos = new ArrayList<>(List.of(objetos));
        if (niveles.equals("imposible")) q.imposible = true;
        else {
            Map<String, Integer> m = new LinkedHashMap<>();
            for (String par : niveles.split(",")) {
                String[] x = par.trim().split(" ");
                m.put(x[0], Integer.parseInt(x[1]));
            }
            q.niveles = m;
        }
        return q;
    }

    private Requisitos() {}
}
