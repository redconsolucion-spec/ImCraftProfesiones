package com.imcraft.profesiones.block.ambiente;

import java.util.List;

/** Generado por tools/ambiente.py: no editar a mano. Forma (en 16avos, mirando al norte), si choca, luz y tipo. */
public final class AmbienteDatos {

    public record Datos(String id, double x0, double y0, double z0, double x1, double y1, double z1, boolean solido, int luz,
                        String tipo) {}

    public static final List<Datos> TODOS = List.of(
        new Datos("hierbas_colgando", 5.0, 3.0, 5.0, 11.0, 16.0, 11.0, false, 0, "techo"),
        new Datos("altar_flores", 0.0, 0.0, 4.0, 16.0, 16.0, 16.0, true, 7, "pared"),
        new Datos("fajos_billetes", 1.0, 0.0, 2.0, 15.0, 6.0, 15.0, false, 0, "suelo"),
        new Datos("vitrina_medallas", 2.0, 3.0, 13.8, 14.0, 13.0, 16.0, false, 0, "pared"),
        new Datos("esposas", 3.0, 0.0, 5.0, 13.0, 1.0, 11.0, false, 0, "suelo"),
        new Datos("escudo_antimotin", 2.0, 0.0, 11.8, 14.0, 16.0, 13.7, false, 0, "pared")
    );

    private AmbienteDatos() {}
}
