package com.imcraft.profesiones.world.plano;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

/** Nombres de lugares al estilo de los pueblos de Norteamérica (como Knox Country). Nunca repite en un mapa. */
public final class Nombres {

    private static final String[] RAIZ = {"Ash", "Birch", "Cedar", "Clear", "Cold", "Crow", "Deer", "Elm", "Fair", "Fox", "Glen",
            "Gray", "Green", "Hart", "Hazel", "Holly", "Iron", "Lake", "Maple", "Mill", "Oak", "Pine", "Red", "Rock", "Rose",
            "Salt", "Silver", "Spring", "Stone", "Sun", "Willow", "Wolf", "Black", "Brook", "Copper", "Elder", "Haw", "Lin",
            "Marsh", "North", "South", "West", "East", "Thorn", "White"};
    private static final String[] SUFIJO = {"field", "wood", "dale", "ford", "brook", "ridge", "ville", "ton", "view",
            "haven", "burg", "crest", "mont", "stead", "wick", "port", "bury", "ley"};
    private static final String[] APARTE = {"Falls", "Creek", "Springs", "Hollow", "Point", "Hill", "Valley", "Junction",
            "Crossing", "Lake", "Bend", "Grove"};
    private static final String[] APELLIDO = {"Harlan", "Ellison", "Carver", "Whitmore", "Bradford", "Calloway", "Prescott",
            "Holloway", "Kingsley", "Merritt", "Thornton", "Langford", "Ashby", "Garrison", "Hollis", "Bexley", "Danforth",
            "Wexford", "Radford", "Stanton", "Mercer", "Lowell", "Barrow", "Clayton", "Hadley", "Pierce", "Sutton", "Warrick"};
    private static final String[] CIUDAD = {"Port %s", "West %s", "East %s", "Fort %s", "Mount %s", "%s City", "%s"};
    private static final String[] METRO = {"New %s", "Great %s", "%s Bay", "Saint %s"};
    private static final String[] SUBURBIO = {"%s Ridge", "%s Heights", "%s Park", "%s Estates", "%s Gardens"};

    private final Random r;
    private final Set<String> usados = new HashSet<>();

    public Nombres(long seed) {
        r = new Random(seed ^ 0x4E4F4D42L);
    }

    private String pick(String[] a) {
        return a[r.nextInt(a.length)];
    }

    private String compuesto() {
        String raiz = pick(RAIZ);
        return r.nextInt(3) == 0 ? raiz + " " + pick(APARTE) : raiz + pick(SUFIJO);
    }

    private String uno(Plano.Tipo t) {
        return switch (t) {
            case METROPOLI -> String.format(pick(METRO), pick(APELLIDO));
            case CIUDAD -> String.format(pick(CIUDAD), r.nextBoolean() ? pick(APELLIDO) : pick(RAIZ) + pick(SUFIJO));
            case SUBURBIO -> String.format(pick(SUBURBIO), r.nextBoolean() ? pick(APELLIDO) : pick(RAIZ) + pick(SUFIJO));
            default -> compuesto();
        };
    }

    public String nuevo(Plano.Tipo t) {
        for (int i = 0; i < 200; i++) {
            String n = uno(t);
            String base = n.replaceAll("^(Port|West|East|Fort|Mount|New|Great|Saint) | (City|Bay|Ridge|Heights|Park|Estates|Gardens)$", "");
            if (usados.add(base)) return n;
        }
        return uno(t) + " " + (usados.size() + 1);
    }
}
