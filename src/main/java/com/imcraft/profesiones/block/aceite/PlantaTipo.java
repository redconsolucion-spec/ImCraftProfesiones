package com.imcraft.profesiones.block.aceite;

/** Las 3 máquinas de la planta de biodiésel (5.15.3b): prensa eléctrica → reactor por lotes → decantador. */
public enum PlantaTipo {
    PRENSA("prensa_electrica", "Prensa de aceite eléctrica"),
    REACTOR("reactor_biodiesel", "Reactor de biodiésel"),
    DECANTADOR("decantador", "Decantador");

    public final String id, nombre;

    PlantaTipo(String id, String nombre) {
        this.id = id;
        this.nombre = nombre;
    }
}
