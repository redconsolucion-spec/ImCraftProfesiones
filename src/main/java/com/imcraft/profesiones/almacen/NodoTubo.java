package com.imcraft.profesiones.almacen;

/**
 * 5.16.0: bloque al que se le pegan los tubos de la red de almacenamiento (tubos, compresor, fuelle y contenedores).
 * Los tubos se unen solos con cualquier cara de un nodo.
 */
public interface NodoTubo {

    /** ¿Los objetos siguen de largo por aquí? (tubos y motores sí; los contenedores son el final del camino). */
    default boolean dejaPasar() {
        return true;
    }
}
