package com.imcraft.profesiones.data;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * Habilidades al estilo Project Zomboid: niveles 0-10 que suben practicando.
 * Cada nivel da un pequeño bono; algunas acciones piden un nivel mínimo (ver SkillEvents).
 */
public final class Skills {

    public record Skill(String id, String name, String howToLevel, String perLevelText,
                        BiConsumer<Stats, Integer> effect) {}

    public static final int MAX_LEVEL = 10;

    /** Experiencia por defecto para pasar del nivel N al N+1. */
    public static final int[] DEFAULT_XP_PER_LEVEL = {200, 400, 650, 950, 1300, 1700, 2150, 2650, 3200, 3800};

    /** Tabla en uso (se puede cambiar con "experiencia_por_nivel" en el config). */
    private static volatile int[] XP_PER_LEVEL = DEFAULT_XP_PER_LEVEL.clone();

    /** Cambia la tabla de experiencia; ignora listas que no tengan 10 valores positivos. */
    public static void setXpTable(java.util.List<Integer> table) {
        if (table == null || table.size() != MAX_LEVEL) return;
        int[] t = new int[MAX_LEVEL];
        for (int i = 0; i < MAX_LEVEL; i++) {
            Integer v = table.get(i);
            if (v == null || v <= 0) return;
            t[i] = v;
        }
        XP_PER_LEVEL = t;
    }

    public static final List<Skill> SKILLS = List.of(
            new Skill("combate", "Combate", "Pelear cuerpo a cuerpo", "+2% daño cuerpo a cuerpo",
                    (s, l) -> s.attackDamage += 0.02 * l),
            new Skill("punteria", "Puntería", "Dañar con arcos, ballestas y armas de fuego", "+3% daño con proyectiles",
                    (s, l) -> s.projectileDamage += 0.03 * l),
            new Skill("mineria", "Minería", "Picar piedra y minerales", "+5% velocidad con pico",
                    (s, l) -> s.pickSpeed += 0.05 * l),
            new Skill("tala", "Tala", "Talar troncos", "+5% velocidad con hacha",
                    (s, l) -> s.axeSpeed += 0.05 * l),
            new Skill("agricultura", "Agricultura", "Cosechar cultivos maduros", "+3% cosecha doble",
                    (s, l) -> s.cropChance += 0.03 * l),
            new Skill("pesca", "Pesca", "Pescar", "+3% pesca doble",
                    (s, l) -> s.fishChance += 0.03 * l),
            new Skill("cocina", "Cocina", "Cocinar comida en hornos y ahumadores", "+1 de comida extra cada 4 niveles",
                    (s, l) -> s.extraFood += l / 4),
            new Skill("primeros_auxilios", "Primeros auxilios", "Curarte (vendas, medicinas, regeneración)", "+3% curación",
                    (s, l) -> s.healing += 0.03 * l),
            new Skill("atletismo", "Atletismo", "Correr", "+1% velocidad de movimiento",
                    (s, l) -> s.moveSpeed += 0.01 * l),
            new Skill("costura", "Costura", "Rasgar y parchar ropa", "+6% reparación al parchar",
                    (s, l) -> s.repair += 0.06 * l),
            new Skill("herreria", "Herrería", "Fundir, vaciar y ensamblar en la fragua", "Mejor calidad al forjar",
                    (s, l) -> { }),
            new Skill("mecanica", "Mecánica", "Desarmar aparatos y máquinas (luego, autos)", "+5% de sacar una pieza más al desarmar",
                    (s, l) -> { }),
            new Skill("carpinteria", "Carpintería", "Hacer y desarmar muebles de madera", "+5% de sacar una pieza más al desarmar",
                    (s, l) -> { }),
            new Skill("albanileria", "Albañilería", "Hacer bloques de construcción: ladrillo, piedra, vidrio, concreto",
                    "Aprendes más rápido a construir", (s, l) -> { }),
            new Skill("electronica", "Electrónica", "Hacer mecanismos; fabricar y reparar generadores", "Aprendes más rápido la electrónica",
                    (s, l) -> { }),
            new Skill("quimica", "Química", "Preparar pociones, químicos y medicamentos", "Aprendes más rápido la química",
                    (s, l) -> { })
    );

    private static final Map<String, Skill> BY_ID = new LinkedHashMap<>();

    static {
        for (Skill s : SKILLS) BY_ID.put(s.id(), s);
    }

    /** Niveles con los que empieza cada profesión (como las profesiones de PZ). */
    private static final Map<String, Map<String, Integer>> STARTING = new HashMap<>();

    private static void start(String profession, Object... pairs) {
        Map<String, Integer> m = new HashMap<>();
        for (int i = 0; i < pairs.length; i += 2) m.put((String) pairs[i], (Integer) pairs[i + 1]);
        STARTING.put(profession, m);
    }

    static {
        start("bombero", "tala", 1, "atletismo", 1, "combate", 1);
        start("policia", "punteria", 3);
        start("guardabosques", "tala", 2, "pesca", 1);
        start("obrero", "mineria", 2, "combate", 1, "herreria", 1);
        start("guardia", "atletismo", 2);
        // 5.19.2: el oficio propio empieza en 1 (PROPUESTA_NIVELES §3)
        start("carpintero", "carpinteria", 1, "tala", 1);
        start("ladron", "atletismo", 2);
        start("chef", "cocina", 3);
        start("reparador", "mecanica", 1, "electronica", 1, "carpinteria", 1);
        start("granjero", "agricultura", 3);
        start("pescador", "pesca", 3);
        start("doctor", "primeros_auxilios", 3, "quimica", 1);
        start("enfermero", "primeros_auxilios", 2, "atletismo", 1);
        start("veterano", "punteria", 2, "combate", 2);
        start("lenador", "tala", 3);
        start("instructor", "atletismo", 3);
        start("hamburguesas", "cocina", 2);
        start("electricista", "electronica", 1);
        start("ingeniero", "electronica", 1, "mecanica", 1, "albanileria", 1);
        start("herrero", "mineria", 3, "herreria", 3);
        start("mecanico", "mecanica", 1, "herreria", 1);
    }

    /**
     * Nivel de Minería necesario por mineral (tags de Forge "forge:ores/...").
     * Sin el nivel lo picas muy lento y no suelta nada.
     */
    public static final Map<String, Integer> ORE_LEVELS = Map.of(
            "forge:ores/coal", 0,
            "forge:ores/copper", 1,
            "forge:ores/iron", 2,
            "forge:ores/quartz", 2,
            "forge:ores/gold", 3,
            "forge:ores/redstone", 3,
            "forge:ores/lapis", 3,
            "forge:ores/diamond", 5,
            "forge:ores/emerald", 5,
            "forge:ores/netherite_scrap", 7
    );

    // ------------------------------------------------------------ consultas

    public static Skill get(String id) {
        return id == null ? null : BY_ID.get(id);
    }

    public static Map<String, Integer> startingLevels(String professionId) {
        return STARTING.getOrDefault(professionId, Map.of());
    }

    /** Experiencia total necesaria para llegar a un nivel. */
    public static double xpForLevel(int level) {
        double total = 0;
        for (int i = 0; i < Math.min(level, MAX_LEVEL); i++) total += XP_PER_LEVEL[i];
        return total;
    }

    public static double maxXp() {
        return xpForLevel(MAX_LEVEL);
    }

    public static int level(double xp) {
        int level = 0;
        double needed = 0;
        while (level < MAX_LEVEL && xp >= needed + XP_PER_LEVEL[level]) {
            needed += XP_PER_LEVEL[level];
            level++;
        }
        return level;
    }

    /** Avance dentro del nivel actual, de 0 a 1. */
    public static double progress(double xp) {
        int level = level(xp);
        if (level >= MAX_LEVEL) return 1.0;
        return (xp - xpForLevel(level)) / XP_PER_LEVEL[level];
    }

    public static int level(Map<String, Double> xp, String skill) {
        Double v = xp.get(skill);
        return v == null ? 0 : level(v);
    }

    /** Multiplicador de experiencia del libro para un nivel: Vol. I (0-1) x3 ... Vol. V (8-9) x16. */
    public static final int[] BOOK_MULTIPLIER = {3, 5, 8, 12, 16};

    public static int bookVolumeForLevel(int level) {
        return Math.min(Books.VOLUMES, level / 2 + 1);
    }

    /** Bonos de todos los niveles de habilidad. */
    public static Stats statsFor(Map<String, Double> xp) {
        Stats s = new Stats();
        for (Skill skill : SKILLS) {
            int l = level(xp, skill.id());
            if (l > 0) skill.effect().accept(s, l);
        }
        return s;
    }

    private Skills() {}
}
