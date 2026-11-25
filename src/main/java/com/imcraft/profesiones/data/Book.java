package com.imcraft.profesiones.data;

/** Un volumen de un libro de habilidad (ej. Combate Vol. II). */
public final class Book extends Modifiable<Book> {

    public final Books.Skill skill;
    public final int volume;
    /** Ej. "combate_2". El objeto se registra como "libro_combate_2". */
    public final String id;

    Book(Books.Skill skill, int volume) {
        this.skill = skill;
        this.volume = volume;
        this.id = skill.id() + "_" + volume;
    }

    public String displayName() {
        return skill.name() + " Vol. " + Books.roman(volume);
    }

    /** Id del volumen anterior, o null si es el Vol. I. */
    public String previousId() {
        return volume > 1 ? skill.id() + "_" + (volume - 1) : null;
    }
}
