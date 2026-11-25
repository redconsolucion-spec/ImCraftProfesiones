package com.imcraft.profesiones.data;

/**
 * Un conjunto de ropa de 4 piezas (cabeza, torso, piernas, pies).
 * Con las 4 piezas puestas se activa su bono (mods).
 */
public final class Outfit extends Modifiable<Outfit> {

    public static final String[] PIECES = {"cabeza", "torso", "piernas", "pies"};

    public final String id;
    /** Nombre del conjunto, ej. "Bombero". */
    public final String name;
    /** Nombre de cada pieza, en el orden de PIECES. */
    public final String[] pieceNames;
    /** Defensa de cada pieza, en el orden de PIECES. */
    public final int[] defense;
    public final float toughness;
    public final int durabilityMultiplier;
    /** Peso para que un zombie aparezca con este conjunto (más = más común). */
    public final int zombieWeight;
    /** Texto del bono del conjunto completo ("" si no tiene). */
    public final String bonusText;

    public Outfit(String id, String name, String[] pieceNames, int[] defense, float toughness,
                  int durabilityMultiplier, int zombieWeight, String bonusText) {
        this.id = id;
        this.name = name;
        this.pieceNames = pieceNames;
        this.defense = defense;
        this.toughness = toughness;
        this.durabilityMultiplier = durabilityMultiplier;
        this.zombieWeight = zombieWeight;
        this.bonusText = bonusText;
    }

    /** Id del objeto de una pieza: "ropa_bombero_torso". */
    public String itemId(int piece) {
        return "ropa_" + id + "_" + PIECES[piece];
    }
}
