package com.imcraft.profesiones.block.fuente;

/** Fuentes de la 5.15.4: turbina de río, termopar de fogata y caldera de vapor. */
public enum FuenteTipo {
    TURBINA("turbina_rio", "Turbina de río"),
    TERMOPAR("termopar", "Termopar de fogata"),
    CALDERA("caldera_vapor", "Caldera de vapor"),
    BIOGAS("generador_biogas", "Generador de biogás");

    public final String id, nombre;

    FuenteTipo(String id, String nombre) {
        this.id = id;
        this.nombre = nombre;
    }
}
