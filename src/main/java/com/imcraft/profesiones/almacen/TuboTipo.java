package com.imcraft.profesiones.almacen;

/** 5.16.0: los tres tubos de la red. */
public enum TuboTipo {
    METAL("tubo_metal", "Tubo de metal", "Opaco y resistente. Las ratas no lo roen."),
    VIDRIO("tubo_vidrio", "Tubo de vidrio", "Se ve pasar lo que mueves (también los demás). Frágil: se rompe a golpes y se ensucia."),
    ESMERILADO("tubo_esmerilado", "Tubo de vidrio esmerilado", "Solo se ve la sombra de lo que pasa. Algo más resistente que el vidrio.");

    public final String id, nombre, ayuda;

    TuboTipo(String id, String nombre, String ayuda) {
        this.id = id;
        this.nombre = nombre;
        this.ayuda = ayuda;
    }

    public boolean vidrio() {
        return this != METAL;
    }
}
