package com.imcraft.profesiones.data;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 5.22.0: heridas por parte del cuerpo, como en Project Zomboid. Sin clases de cliente.
 * Las 17 partes se apoyan en las 8 de First Aid para la vida ({@link Parte#fa()}: índice en el orden de
 * {@code SaludVista.CAMPOS}: cabeza, torso, brazo izq., brazo der., pierna izq., pierna der., pie izq., pie der.).
 * Entrega 1: se crean según el daño, se ven en «Mi personaje» y sanan solas con el tiempo. Los tratamientos (2),
 * efectos, infección y amputación (3) y la cura (4) vienen después (ESTADO §6.7).
 */
public final class Heridas {

    /**
     * @param fa     parte de First Aid de la que toma la vida
     * @param x,y,w,h caja en la silueta (unidades; 16 × 34)
     * @param centro donde se dibuja la venda de First Aid de esa parte
     * @param extremidad se podrá amputar (entrega 3)
     */
    public record Parte(String id, String nombre, int fa, int x, int y, int w, int h, boolean centro, boolean extremidad) {}

    /** En pantalla el lado izquierdo del personaje va a la izquierda (se ve de espaldas, como en PZ). */
    public static final List<Parte> PARTES = List.of(
            new Parte("cabeza", "Cabeza", 0, 4, 0, 8, 7, true, false),
            new Parte("cuello", "Cuello", 0, 6, 7, 4, 2, false, false),
            new Parte("pecho", "Pecho", 1, 4, 9, 8, 5, false, false),
            new Parte("abdomen", "Abdomen", 1, 4, 14, 8, 4, true, false),
            new Parte("ingle", "Ingle", 1, 4, 18, 8, 3, false, false),
            new Parte("brazo_izq", "Brazo izquierdo", 2, 0, 9, 4, 5, false, true),
            new Parte("antebrazo_izq", "Antebrazo izquierdo", 2, 0, 14, 4, 5, true, true),
            new Parte("mano_izq", "Mano izquierda", 2, 0, 19, 4, 3, false, true),
            new Parte("brazo_der", "Brazo derecho", 3, 12, 9, 4, 5, false, true),
            new Parte("antebrazo_der", "Antebrazo derecho", 3, 12, 14, 4, 5, true, true),
            new Parte("mano_der", "Mano derecha", 3, 12, 19, 4, 3, false, true),
            new Parte("muslo_izq", "Muslo izquierdo", 4, 4, 21, 4, 6, false, true),
            new Parte("espinilla_izq", "Espinilla izquierda", 4, 4, 27, 4, 5, true, true),
            new Parte("muslo_der", "Muslo derecho", 5, 8, 21, 4, 6, false, true),
            new Parte("espinilla_der", "Espinilla derecha", 5, 8, 27, 4, 5, true, true),
            new Parte("pie_izq", "Pie izquierdo", 6, 4, 32, 4, 2, true, true),
            new Parte("pie_der", "Pie derecho", 7, 8, 32, 4, 2, true, true));

    /**
     * @param dias     días del juego en sanar sola (entrega 1; con tratamientos cambiará)
     * @param sangra   segundos que sangra al hacerse (0 = no sangra)
     * @param gravedad 1 leve … 4 muy grave (para ordenar y colorear)
     */
    public record Tipo(String id, String nombre, double dias, int sangra, int gravedad, String nota) {}

    public static final List<Tipo> TIPOS = List.of(
            new Tipo("mordida", "Mordida", 3, 300, 4, "Un zombi te mordió. Puede infectarse."),
            new Tipo("bala", "Bala alojada", 4, 300, 4, "La bala sigue adentro: hay que sacarla."),
            new Tipo("fractura", "Fractura", 7, 0, 4, "Hueso roto: hay que entablillar y reposar."),
            new Tipo("laceracion", "Laceración", 2, 240, 3, "Desgarro profundo: hay que vendar y desinfectar."),
            new Tipo("quemadura", "Quemadura", 3, 0, 3, "Piel quemada: pomada y vendas limpias."),
            new Tipo("flecha", "Flecha clavada", 3, 240, 3, "La punta sigue adentro: hay que sacarla."),
            new Tipo("cortada", "Cortada", 2, 240, 2, "Herida con filo: vendar; si es honda, suturar."),
            new Tipo("rasguno", "Rasguño", 1, 60, 1, "Rasguño superficial. Mejor desinfectarlo."),
            new Tipo("golpe", "Golpe", 1, 0, 1, "Moretón. Se quita solo."));

    private static final Map<String, Parte> PARTE = new LinkedHashMap<>();
    private static final Map<String, Tipo> TIPO = new LinkedHashMap<>();

    static {
        for (Parte p : PARTES) PARTE.put(p.id(), p);
        for (Tipo t : TIPOS) TIPO.put(t.id(), t);
    }

    public static Parte parte(String id) {
        return PARTE.get(id);
    }

    public static Tipo tipo(String id) {
        return TIPO.get(id);
    }

    /**
     * Una herida. Tiempos en ticks absolutos del mundo ({@code getGameTime}).
     * @param sana      cuándo se cierra sola
     * @param sangraHasta hasta cuándo sangra (0 = no)
     */
    public record Herida(String tipo, String parte, long inicio, long sana, long sangraHasta) {
        public boolean sangra(long ahora) {
            return sangraHasta > ahora;
        }

        public int gravedad() {
            Tipo t = Heridas.tipo(tipo);
            return t == null ? 0 : t.gravedad();
        }
    }

    private Heridas() {}
}
