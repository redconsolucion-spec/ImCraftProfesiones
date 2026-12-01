package com.imcraft.profesiones.data;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Medicinas para los padecimientos. Sin clases de cliente. */
public final class Tratamientos {

    /**
     * @param id       id del objeto
     * @param nombre   nombre en español
     * @param tipos    padecimientos que trata
     * @param puntos   puntos que quita (más 1 por cada 4 niveles de Primeros auxilios); el severo no baja
     * @param alivio   minutos (del mundo real) sin síntomas, también en severo; los bloqueos de severo siguen
     */
    public record Medicina(String id, String nombre, List<String> tipos, int puntos, int alivio) {}

    public static final List<Medicina> MEDICINAS = List.of(
            new Medicina("gotas_ojos", "Gotas para los ojos", List.of("ojos"), 3, 10),
            new Medicina("gotas_oidos", "Gotas para los oídos", List.of("oidos"), 3, 10),
            new Medicina("inhalador", "Inhalador", List.of("pulmones"), 3, 8),
            new Medicina("pomada_quemaduras", "Pomada para quemaduras", List.of("manos", "piel"), 3, 10),
            new Medicina("antibioticos", "Antibióticos", List.of("infeccion"), 4, 15),
            new Medicina("carbon_activado", "Carbón activado", List.of("intoxicacion"), 4, 10),
            new Medicina("analgesicos", "Analgésicos", List.of("espalda", "cabeza", "dedos"), 2, 12),
            new Medicina("ferula", "Férula", List.of("dedos"), 4, 15),
            new Medicina("complejo_b", "Complejo B", List.of("nervios"), 3, 10),
            new Medicina("te_tila", "Té de tila", List.of("estres"), 3, 10));

    private static final Map<String, Medicina> BY_ID = new LinkedHashMap<>();

    static {
        for (Medicina m : MEDICINAS) BY_ID.put(m.id(), m);
    }

    public static Medicina get(String id) {
        return BY_ID.get(id);
    }

    private Tratamientos() {}
}
