package com.imcraft.profesiones.block.mueble;

import net.minecraft.util.StringRepresentable;

/** Qué tan lleno está un mueble: cambia el modelo (anaquel, cartón, estantería). */
public enum Carga implements StringRepresentable {
    VACIO("vacio"), ALGO("algo"), LLENO("lleno");

    private final String name;

    Carga(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public static Carga of(int used, int size) {
        if (used <= 0) return VACIO;
        return used * 2 <= size ? ALGO : LLENO;
    }
}
