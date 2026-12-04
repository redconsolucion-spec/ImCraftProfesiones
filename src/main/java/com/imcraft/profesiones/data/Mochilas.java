package com.imcraft.profesiones.data;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 5.13.1: las 15 mochilas propias (PROPUESTA_MOCHILAS). Números míos para afinar. Sin clases de cliente.
 */
public final class Mochilas {

    /** Tipo de cada espacio: normal o solo para algo. */
    public enum Esp {
        NORMAL("", 0x000000),
        HERRAMIENTA("Solo herramientas", 0x8A6A3A),
        MEDICINA("Solo medicinas", 0xB03A3A),
        ARMA_CORTA("Solo armas cortas y cargadores", 0x4A5A7A),
        MUNICION("Solo munición y cargadores", 0x6A7A3A);

        public final String texto;
        public final int color;

        Esp(String texto, int color) {
            this.texto = texto;
            this.color = color;
        }
    }

    /**
     * @param espacios    espacios normales
     * @param extra       espacios especiales (0 = ninguno) del tipo {@code tipoExtra}
     * @param mejoras     espacios de mejora (trapos 0, chicas 1, medianas 2, grandes 3)
     * @param durabilidad golpes que aguanta (con calidad normal)
     * @param parche      retal con que se parcha ("trapo", "mezclilla", "lona", "militar", "nylon", "cuero" o "madera")
     * @param armazon     trae armazón de aluminio de fábrica
     * @param peso        kg de la mochila vacía (5.13.2)
     * @param maquina     se cose con la máquina de coser
     * @param costura     nivel de Costura que pide (0 = ninguno)
     */
    public record Mochila(String id, String nombre, int espacios, int extra, Esp tipoExtra, int mejoras, int durabilidad,
                          String parche, boolean armazon, double peso, boolean maquina, int costura, String nota) {
        public int total() {
            return espacios + extra;
        }

        public String itemId() {
            return "mochila_" + id;
        }
    }

    public static final Map<String, Mochila> TODAS = new LinkedHashMap<>();

    private static void m(String id, String nombre, int esp, int extra, Esp tipo, int mej, int dur, String parche,
                          boolean armazon, double peso, boolean maquina, int costura, String nota) {
        TODAS.put(id, new Mochila(id, nombre, esp, extra, tipo, mej, dur, parche, armazon, peso, maquina, costura, nota));
    }

    static {
        Esp N = Esp.NORMAL;
        m("bolsa_trapos", "Bolsa de trapos", 6, 0, N, 0, 60, "trapo", false, 0.3, false, 0, "A mano: 6 trapos + hilo");
        m("huacal", "Huacal de carga", 9, 0, N, 1, 160, "madera", false, 2.5, false, 0, "Con mecapal; para bloques y cosas grandes");
        m("morral", "Morral de mezclilla", 9, 0, N, 1, 120, "mezclilla", false, 0.6, false, 0, "Va cruzado, al costado");
        m("hidratacion", "Mochila de hidratación", 6, 0, N, 1, 150, "nylon", false, 0.8, false, 0,
                "Depósito de 2 L (8 tragos): bebe con la tecla, sin quitártela");
        m("escolar", "Mochila escolar", 12, 0, N, 1, 120, "nylon", false, 0.7, false, 0, "Papelerías, escuelas y casas");
        m("lona", "Mochila de lona", 15, 0, N, 2, 200, "lona", false, 1.2, false, 0, "");
        m("cuero", "Mochila de cuero", 18, 0, N, 2, 320, "cuero", false, 1.8, false, 0, "Aguanta más golpes");
        m("herramientas", "Mochila de herramientas", 12, 6, Esp.HERRAMIENTA, 2, 260, "lona", false, 1.6, true, 2, "Ferreterías");
        m("medico", "Mochila de primeros auxilios", 12, 6, Esp.MEDICINA, 2, 200, "nylon", false, 1.0, false, 0, "Hospitales");
        m("termica", "Mochila térmica", 12, 0, N, 2, 180, "nylon", false, 1.0, false, 0,
                "La comida se echa a perder más lento (como hielera)");
        m("policiaca", "Bolsa de lona policiaca", 21, 3, Esp.ARMA_CORTA, 2, 220, "lona", false, 1.2, false, 0, "Va cruzada a la espalda");
        m("excursionista", "Mochila de excursionista", 27, 0, N, 3, 260, "nylon", true, 2.2, true, 3, "Armazón de fábrica y saco de dormir");
        m("tactica", "Mochila táctica", 27, 4, Esp.MUNICION, 3, 300, "militar", false, 2.0, false, 0, "Bases militares y armerías");
        m("montanismo", "Mochila de montañismo", 36, 0, N, 3, 300, "nylon", true, 2.4, true, 5, "Armazón de fábrica");
        m("militar_grande", "Mochila militar grande", 45, 0, N, 3, 360, "militar", true, 3.5, false, 0,
                "3 bolsas por fuera, armazón ALICE, colchoneta y cantimplora; rara y muy pesada");
    }

    public static Mochila get(String id) {
        return TODAS.get(id);
    }

    // ------------------------------------------------------------------ mejoras (5.13.2: las de peso)

    /**
     * @param id       id del objeto ("correas_acolchadas")
     * @param clave    clave corta en el NBT de la mochila y en los modelos ("correas")
     * @param menos    cuánto le quita al peso de la mochila puesta (0.15 = −15 %); se combinan multiplicando
     * @param espacio  ocupa espacio de mejora
     * @param grandes  solo en las grandes (3 espacios de mejora)
     * @param maquina  se cose con la máquina de coser
     */
    public record Mejora(String id, String clave, String nombre, double menos, boolean espacio, boolean grandes, boolean maquina,
                         String texto) {}

    public static final Map<String, Mejora> MEJORAS = new LinkedHashMap<>();

    private static void mej(String id, String clave, String nombre, double menos, boolean espacio, boolean grandes, boolean maquina,
                            String texto) {
        MEJORAS.put(clave, new Mejora(id, clave, nombre, menos, espacio, grandes, maquina, texto));
    }

    static {
        mej("correas_acolchadas", "correas", "Correas acolchadas", 0.15, false, false, false, "−15 % del peso de la mochila puesta");
        mej("cinturon_cadera", "cinturon", "Cinturón de cadera", 0.25, false, true, true, "−25 % del peso; solo mochilas grandes");
        mej("armazon_aluminio", "armazon", "Armazón de aluminio", 0.35, false, false, true,
                "−35 % del peso; aguanta caminatas largas (excursionista, montañismo y militar grande lo traen)");
    }

    public static Mejora mejoraPorItem(String itemId) {
        for (Mejora m : MEJORAS.values()) if (m.id().equals(itemId)) return m;
        return null;
    }

    /** Tragos del depósito de la de hidratación. */
    public static final int TRAGOS = 8;

    /** Calidad (0-4) → multiplicador de la durabilidad. */
    public static final double[] DURA_CALIDAD = {0.6, 0.8, 1.0, 1.25, 1.5};

    /** Palabras de los ids que cuentan para cada espacio especial (además de la etiqueta imcraftprof:mochila/<tipo>). */
    public static final List<String> PALABRAS_MUNICION = List.of("ammo", "bullet", "cartridge", "magazine", "cargador", "municion", "shell", "round");
    public static final List<String> PALABRAS_PISTOLA = List.of("glock", "pistol", "m1911", "1911", "deagle", "desert_eagle", "p320", "cz75",
            "revolver", "usp", "beretta", "m9", "p226", "fiveseven", "five_seven", "makarov", "tokarev", "uzi", "mac10", "mp7", "handgun");

    private Mochilas() {}
}
