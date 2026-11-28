package com.imcraft.profesiones.block.ambiente;

import java.util.List;

/** Generado por tools/ambiente.py: no editar a mano. Forma (en 16avos, mirando al norte), si choca, luz y tipo. */
public final class AmbienteDatos {

    public record Datos(String id, double x0, double y0, double z0, double x1, double y1, double z1, boolean solido, int luz,
                        String tipo) {}

    public static final List<Datos> TODOS = List.of(
        new Datos("tablones_clavados", 0.0, 0.0, 13.0, 16.0, 15.0, 16.0, true, 0, "pared"),
        new Datos("cadaver_acostado", 0.0, 0.0, 1.0, 16.0, 3.0, 15.0, false, 0, "suelo"),
        new Datos("cadaver_sentado", 2.0, 0.0, 2.0, 14.0, 16.0, 16.0, false, 0, "pared"),
        new Datos("cadaver_bolsa", 1.0, 0.0, 4.0, 15.0, 5.0, 12.0, false, 0, "suelo"),
        new Datos("sangre", 1.0, 0.0, 0.0, 16.0, 1.0, 13.0, false, 0, "suelo"),
        new Datos("basura", 1.0, 0.0, 1.0, 14.0, 5.0, 14.0, false, 0, "suelo"),
        new Datos("escombro", 0.0, 0.0, 0.0, 16.0, 11.0, 16.0, true, 0, "suelo"),
        new Datos("colchon_tirado", 0.0, 0.0, 1.0, 16.0, 4.0, 15.0, false, 0, "suelo"),
        new Datos("fogata_bote", 3.0, 0.0, 3.0, 13.0, 16.0, 13.0, true, 13, "suelo"),
        new Datos("frascos_hierbas", 0.0, 0.0, 10.0, 16.0, 14.0, 16.0, true, 0, "pared"),
        new Datos("hierbas_colgando", 5.0, 3.0, 5.0, 11.0, 16.0, 11.0, false, 0, "techo"),
        new Datos("veladoras", 2.0, 0.0, 2.0, 13.0, 7.0, 13.0, false, 10, "suelo"),
        new Datos("altar_flores", 0.0, 0.0, 4.0, 16.0, 16.0, 16.0, true, 7, "pared"),
        new Datos("sahumerio", 5.0, 0.0, 5.0, 11.0, 7.0, 11.0, false, 6, "suelo"),
        new Datos("frascos_medicina", 1.0, 0.0, 2.0, 14.0, 8.0, 13.0, false, 0, "suelo"),
        new Datos("mortero", 3.0, 0.0, 3.0, 13.0, 13.0, 13.0, false, 0, "suelo"),
        new Datos("paquetes", 0.0, 0.0, 1.0, 15.0, 12.0, 14.0, true, 0, "suelo"),
        new Datos("fajos_billetes", 1.0, 0.0, 2.0, 15.0, 6.0, 15.0, false, 0, "suelo"),
        new Datos("maletin_dinero", 1.0, 0.0, 2.0, 15.0, 14.0, 14.0, false, 0, "suelo"),
        new Datos("bascula", 3.0, 0.0, 2.8, 13.0, 3.5, 13.0, false, 0, "suelo"),
        new Datos("rifle_bipode", 5.0, 0.0, 0.0, 11.0, 8.5, 15.0, false, 0, "suelo"),
        new Datos("casquillos", 2.0, 0.0, 2.0, 15.0, 1.0, 13.0, false, 0, "suelo"),
        new Datos("binoculares", 4.0, 0.0, 5.0, 12.0, 3.0, 11.0, false, 0, "suelo"),
        new Datos("latas", 1.0, 0.0, 1.0, 15.0, 10.0, 11.0, true, 0, "suelo"),
        new Datos("garrafones", 1.0, 0.0, 1.0, 15.0, 11.0, 15.0, true, 0, "suelo"),
        new Datos("radio_onda_corta", 1.0, 0.0, 2.5, 15.0, 16.0, 13.0, false, 0, "suelo"),
        new Datos("litera", 0.0, 0.0, 0.0, 16.0, 16.0, 16.0, true, 0, "suelo"),
        new Datos("tanque_contencion", 1.0, 0.0, 1.0, 15.0, 16.0, 15.0, true, 8, "suelo"),
        new Datos("microscopio", 4.0, 0.0, 4.0, 12.0, 13.0, 12.0, false, 0, "suelo"),
        new Datos("matraces", 1.0, 0.0, 2.0, 13.0, 8.0, 14.0, false, 4, "suelo"),
        new Datos("vitrina_medallas", 2.0, 3.0, 13.8, 14.0, 13.0, 16.0, false, 0, "pared"),
        new Datos("casco_viejo", 3.0, 0.0, 3.0, 13.0, 6.0, 13.0, false, 0, "suelo"),
        new Datos("bandera_doblada", 3.0, 0.0, 4.0, 13.0, 4.2, 12.0, false, 0, "suelo"),
        new Datos("esposas", 3.0, 0.0, 5.0, 13.0, 1.0, 11.0, false, 0, "suelo"),
        new Datos("radio_policia", 5.0, 0.0, 5.8, 11.0, 14.0, 10.0, false, 0, "suelo"),
        new Datos("escudo_antimotin", 2.0, 0.0, 11.8, 14.0, 16.0, 13.7, false, 0, "pared"),
        new Datos("cabeza_venado", 3.0, 3.0, 4.5, 13.0, 16.0, 16.0, false, 0, "pared"),
        new Datos("piel_suelo", 0.0, 0.0, 1.0, 16.0, 1.0, 15.0, false, 0, "suelo"),
        new Datos("trampa", 3.0, 0.0, 3.0, 13.0, 4.0, 13.0, false, 0, "suelo"),
        new Datos("lingotes", 1.0, 0.0, 2.0, 14.0, 9.0, 11.0, true, 0, "suelo"),
        new Datos("estatua", 3.0, 0.0, 3.0, 13.0, 16.0, 13.0, true, 0, "suelo"),
        new Datos("cortina_hospital", 0.0, 2.0, 7.5, 16.0, 16.0, 8.5, false, 0, "suelo"),
        new Datos("suero", 5.0, 0.0, 5.0, 11.0, 16.0, 11.0, false, 0, "suelo"),
        new Datos("camilla", 0.0, 0.0, 1.0, 16.0, 11.0, 15.0, true, 0, "suelo")
    );

    private AmbienteDatos() {}
}
