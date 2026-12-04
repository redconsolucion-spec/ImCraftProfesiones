package com.imcraft.profesiones.almacen;

/** 5.16.0: lo que empuja el aire de la red de tubos. */
public enum NeumaticoTipo {
    COMPRESOR("compresor_aire", "Compresor de aire"),
    FUELLE("fuelle_pedal", "Fuelle de pedal");

    public final String id, nombre;

    NeumaticoTipo(String id, String nombre) {
        this.id = id;
        this.nombre = nombre;
    }
}
