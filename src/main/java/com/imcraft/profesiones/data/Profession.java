package com.imcraft.profesiones.data;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Una profesión al estilo Project Zomboid. */
public final class Profession extends Modifiable<Profession> {

    public final String id;
    public final String name;
    /** Puntos que da (+) o cuesta (-) la profesión. */
    public final int points;
    public final String desc;
    public final List<String> freeTraits = new ArrayList<>();

    public Profession(String id, String name, int points, String desc) {
        this.id = id;
        this.name = name;
        this.points = points;
        this.desc = desc;
    }

    public Profession free(String... traitIds) {
        freeTraits.addAll(Arrays.asList(traitIds));
        return this;
    }

}
