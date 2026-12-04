package com.imcraft.profesiones.block.generador;

/**
 * Casillas del generador armado (5.15.2; docs/PROPUESTA_ENERGIA.md). Cada una guarda un nivel: 0 vacía, 1 la pieza,
 * 2+ sus mejoras en orden. {@code piezas[n-1]} es el objeto del nivel n (en el motor, el nivel 1 es el motor de Vehicle
 * Restored que se haya puesto y se guarda aparte). Borde en la ventana: rojo = obligatoria vacía, verde = al máximo,
 * azul = lo demás.
 */
public enum Casilla {
    MOTOR("Motor", true, "mecanica", "", "motor_diesel", "turbocompresor"),
    ALTERNADOR("Alternador", true, "electronica", "alternador", "devanado_cobre"),
    REFRIGERACION("Refrigeración", true, "mecanica", "radiador", "ventilador_electrico"),
    CENTRALITA("Centralita", true, "electronica", "centralita", "transferencia_automatica"),
    DEPOSITO("Depósito", false, "mecanica", "tanque_extra", "toma_deposito"),
    FILTRO("Filtro de aire", false, "mecanica", "filtro_aire", "prefiltro_ciclonico"),
    ESCAPE("Salida de gases", false, "mecanica", "silenciador", "silenciador_residencial"),
    ARRANQUE("Puesta en marcha", false, "electronica", "arranque_electrico"),
    CARCASA("Carcasa", false, "mecanica", "carcasa_insonorizada");

    public final String nombre, tema;
    public final boolean obligatoria;
    /** Objeto (ruta en imcraftprof) de cada nivel; "" = el motor de Vehicle Restored. */
    public final String[] piezas;

    Casilla(String nombre, boolean obligatoria, String tema, String... piezas) {
        this.nombre = nombre;
        this.obligatoria = obligatoria;
        this.tema = tema;
        this.piezas = piezas;
    }

    public int maximo() {
        return piezas.length;
    }

    /** 0 rojo (obligatoria vacía), 1 azul, 2 verde (al máximo). El depósito viene con el bastidor: nunca rojo. */
    public int color(int nivel) {
        if (nivel >= maximo()) return 2;
        return obligatoria && nivel == 0 ? 0 : 1;
    }
}
