package com.imcraft.profesiones.data;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Padecimientos por riesgos de trabajo. Cada tipo lleva un contador de puntos que sube al exponerse sin protección
 * y baja con el tiempo. Etapas: sano, leve, moderado, grave y severo (este último dura hasta morir).
 * Sin clases de cliente: se usa en los dos lados.
 */
public final class Padecimientos {

    public static final int SANO = 0, LEVE = 1, MODERADO = 2, GRAVE = 3, SEVERO = 4;
    /** Puntos mínimos de cada etapa (leve, moderado, grave, severo). */
    public static final int[] UMBRAL = {1, 3, 6, 10};
    public static final String[] ETAPAS = {"sano", "leve", "moderado", "grave", "severo"};

    /**
     * @param id        clave interna
     * @param nombre    cómo se llama ("Vista dañada")
     * @param parte     de qué ("la vista")
     * @param exposicion mensaje al lastimarse sin protección
     * @param grave     qué hace en grave
     * @param severo    qué hace en severo (ya no se quita)
     * @param diario    cómo quedan las hojas del diario si escribes así ("" = no afecta)
     */
    public record Tipo(String id, String nombre, String parte, String exposicion, String grave, String severo, String diario) {}

    public static final List<Tipo> TIPOS = List.of(
            new Tipo("ojos", "Vista dañada", "la vista",
                    "Te saltó una chispa al ojo. Te arde.",
                    "Ves borroso por las orillas.",
                    "Casi no ves: no puedes soldar, hacer piezas finas ni armas.",
                    "renglones encimados y palabras repetidas"),
            new Tipo("pulmones", "Pulmones dañados", "los pulmones",
                    "Respiraste humo y polvo. Toses.",
                    "Te da tos seguido y te cansas al correr.",
                    "Toses sangre y te quedas sin aire al correr; la tos atrae zombies.",
                    "hojas manchadas de sangre"),
            new Tipo("manos", "Manos quemadas", "las manos",
                    "Te quemaste las manos.",
                    "Golpeas y trabajas más lento.",
                    "Se te cae lo que traes en la mano; no puedes forjar ni hacer trabajo fino.",
                    "renglones chuecos, casi ilegibles"),
            new Tipo("oidos", "Sordera", "el oído",
                    "Un zumbido te taladra los oídos.",
                    "Oyes la mitad.",
                    "Casi no oyes nada, ni a los zombies.",
                    ""),
            new Tipo("intoxicacion", "Intoxicación", "el estómago",
                    "Te mareaste con los vapores.",
                    "Te dan náuseas y hambre.",
                    "Intoxicación crónica: menos vida máxima y náuseas seguido.",
                    "frases sin sentido a media página"),
            new Tipo("infeccion", "Infección", "las defensas",
                    "Te cortaste con algo sucio.",
                    "Andas débil y con fiebre.",
                    "Infección crónica: menos vida máxima y siempre débil.",
                    "la letra de alguien con fiebre"),
            new Tipo("espalda", "Espalda lastimada", "la espalda",
                    "Algo tronó en tu espalda.",
                    "Caminas más lento.",
                    "Hernia: caminas mucho más lento.",
                    ""),
            new Tipo("dedos", "Dedos lastimados", "los dedos",
                    "Te machucaste los dedos.",
                    "Atacas y recargas más lento.",
                    "Te faltan dedos: no usas escudo, arco ni ballesta.",
                    "renglones chuecos, casi ilegibles"),
            new Tipo("nervios", "Nervios dañados", "los nervios",
                    "Te tiemblan las manos por los vapores.",
                    "Te tiembla la mira.",
                    "Temblor fuerte: no puedes hacer trabajo fino.",
                    "letra temblorosa"),
            new Tipo("piel", "Piel dañada", "la piel",
                    "Te quemaste la piel.",
                    "Te curas más lento.",
                    "Te curas a la mitad y la armadura pesada te lastima.",
                    ""),
            new Tipo("cabeza", "Golpe en la cabeza", "la cabeza",
                    "Te pegaste en la cabeza. Todo da vueltas.",
                    "Te mareas a ratos.",
                    "Conmoción: te mareas seguido y al dormir olvidas parte de lo aprendido.",
                    "frases sin sentido a media página"),
            new Tipo("estres", "Estrés", "la cabeza",
                    "Eso estuvo muy cerca. Te tiemblan las piernas.",
                    "Duermes mal y amaneces débil.",
                    "Te da pánico con zombies cerca.",
                    ""));

    private static final Map<String, Tipo> BY_ID = new LinkedHashMap<>();

    static {
        for (Tipo t : TIPOS) BY_ID.put(t.id(), t);
    }

    public static Tipo get(String id) {
        return BY_ID.get(id);
    }

    /** Etapa según los puntos (sin contar la marca de severo permanente). */
    public static int etapa(int puntos) {
        int e = SANO;
        for (int i = 0; i < UMBRAL.length; i++) if (puntos >= UMBRAL[i]) e = i + 1;
        return e;
    }

    public static String etapaNombre(int etapa) {
        return ETAPAS[Math.max(0, Math.min(ETAPAS.length - 1, etapa))];
    }

    private Padecimientos() {}
}
