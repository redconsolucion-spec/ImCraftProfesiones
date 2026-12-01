package com.imcraft.profesiones.block.energia;

/** Los 4 bloques de energía casera (4.19.0). El kit convierte el básico en mejorado. */
public enum EnergiaTipo {
    PANEL_SOLAR("panel_solar", "Panel solar", "kit_panel_solar"),
    MOLINO_VIENTO("molino_viento", "Molino de viento casero", "kit_molino_viento"),
    GENERADOR_PEDAL("generador_pedal", "Generador de pedal", "kit_generador_pedal"),
    BANCO_BATERIAS("banco_baterias", "Banco de baterías", "kit_banco_baterias");

    public final String id, nombre, kit;

    EnergiaTipo(String id, String nombre, String kit) {
        this.id = id;
        this.nombre = nombre;
        this.kit = kit;
    }
}
