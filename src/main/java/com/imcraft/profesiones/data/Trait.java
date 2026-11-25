package com.imcraft.profesiones.data;

/**
 * Un rasgo al estilo Project Zomboid.
 * points < 0  -> rasgo positivo (cuesta puntos)
 * points > 0  -> rasgo negativo (da puntos)
 * Los rasgos con el mismo "group" son incompatibles entre sí (ej. Fuerte / Débil).
 */
public final class Trait extends Modifiable<Trait> {

    public final String id;
    public final String name;
    public final int points;
    public final String group;
    public final String desc;

    public Trait(String id, String name, int points, String group, String desc) {
        this.id = id;
        this.name = name;
        this.points = points;
        this.group = group;
        this.desc = desc;
    }

    public boolean isPositive() {
        return points < 0;
    }
}
