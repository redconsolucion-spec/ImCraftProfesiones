package com.imcraft.profesiones.data;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Reglas compartidas entre cliente (pantalla) y servidor (validación). */
public final class Rules {

    /** Puntos con los que empieza todo personaje (en PZ es 0). */
    public static final int BASE_POINTS = 0;

    public static int points(Profession p, List<String> traits) {
        int total = BASE_POINTS + (p == null ? 0 : p.points);
        for (String id : traits) {
            Trait t = Traits.get(id);
            if (t != null) total += t.points;
        }
        return total;
    }

    /** Grupos ya ocupados por los rasgos gratis de la profesión y los elegidos. */
    public static Set<String> usedGroups(Profession p, List<String> traits) {
        Set<String> groups = new HashSet<>();
        if (p != null) {
            for (String id : p.freeTraits) {
                Trait t = Traits.get(id);
                if (t != null && t.group != null) groups.add(t.group);
            }
        }
        for (String id : traits) {
            Trait t = Traits.get(id);
            if (t != null && t.group != null) groups.add(t.group);
        }
        return groups;
    }

    /** ¿Se puede añadir este rasgo a la selección actual? (sin contar puntos) */
    public static boolean canAdd(Profession p, List<String> traits, Trait t) {
        if (t == null || traits.contains(t.id)) return false;
        if (p != null && p.freeTraits.contains(t.id)) return false;
        return t.group == null || !usedGroups(p, traits).contains(t.group);
    }

    /** Devuelve null si la elección es válida, o el motivo si no lo es. */
    public static String validate(String professionId, List<String> traits) {
        Profession p = Professions.get(professionId);
        if (p == null) return "Profesión desconocida.";
        Set<String> seen = new HashSet<>();
        Set<String> groups = new HashSet<>();
        for (String id : p.freeTraits) {
            Trait t = Traits.get(id);
            if (t != null && t.group != null) groups.add(t.group);
        }
        for (String id : traits) {
            Trait t = Traits.get(id);
            if (t == null) return "Rasgo desconocido: " + id;
            if (!seen.add(id) || p.freeTraits.contains(id)) return "Rasgo repetido: " + t.name;
            if (t.group != null && !groups.add(t.group)) return "Rasgos incompatibles: " + t.name;
        }
        if (points(p, traits) < 0) return "No tienes suficientes puntos.";
        return null;
    }

    private Rules() {}
}
