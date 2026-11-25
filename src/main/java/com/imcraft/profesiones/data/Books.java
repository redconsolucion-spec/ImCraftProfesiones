package com.imcraft.profesiones.data;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Libros de habilidad al estilo Project Zomboid.
 * Cada volumen leído suma su bono de forma permanente.
 */
public final class Books {

    public static final int VOLUMES = 3;

    /**
     * @param bonusText texto del bono de CADA volumen
     * @param craftItem (sin uso: los libros no se fabrican)
     */
    public record Skill(String id, String name, String bonusText, String craftItem, Consumer<Book> bonus) {}

    public static final List<Skill> SKILLS = List.of(
            new Skill("combate", "Combate", "+5% daño cuerpo a cuerpo", "minecraft:iron_sword",
                    b -> b.damage(0.05)),
            new Skill("atletismo", "Atletismo", "+3% velocidad de movimiento", "minecraft:sugar",
                    b -> b.speed(0.03)),
            new Skill("primeros_auxilios", "Primeros auxilios", "+10% curación", "minecraft:glistering_melon_slice",
                    b -> b.healing(0.10)),
            new Skill("mineria", "Minería", "+10% velocidad minando con pico", "minecraft:iron_pickaxe",
                    b -> b.pick(0.10)),
            new Skill("tala", "Tala", "+10% velocidad talando con hacha", "minecraft:iron_axe",
                    b -> b.axe(0.10)),
            new Skill("agricultura", "Agricultura", "+10% probabilidad de cosecha doble", "minecraft:wheat",
                    b -> b.crops(0.10)),
            new Skill("pesca", "Pesca", "+10% probabilidad de pesca doble", "minecraft:fishing_rod",
                    b -> b.fish(0.10)),
            new Skill("nutricion", "Nutrición", "-5% hambre", "minecraft:bread",
                    b -> b.hunger(-0.05)),
            new Skill("resistencia", "Resistencia", "+1 corazón", "minecraft:shield",
                    b -> b.health(2))
    );

    private static final Map<String, Book> ALL = new LinkedHashMap<>();

    static {
        for (Skill s : SKILLS) {
            for (int v = 1; v <= VOLUMES; v++) {
                Book b = new Book(s, v);
                s.bonus().accept(b);
                ALL.put(b.id, b);
            }
        }
    }

    public static Book get(String id) {
        return id == null ? null : ALL.get(id);
    }

    public static Collection<Book> all() {
        return Collections.unmodifiableCollection(ALL.values());
    }

    public static List<Book> ofVolume(int volume) {
        List<Book> out = new ArrayList<>();
        for (Book b : ALL.values()) if (b.volume == volume) out.add(b);
        return out;
    }

    public static String roman(int v) {
        return switch (v) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> String.valueOf(v);
        };
    }

    /** Texto corto con el volumen más alto leído de cada habilidad: "Combate II, Pesca I". */
    public static String summary(Collection<String> readIds) {
        StringBuilder sb = new StringBuilder();
        for (Skill s : SKILLS) {
            int best = 0;
            for (int v = 1; v <= VOLUMES; v++) {
                if (readIds.contains(s.id() + "_" + v)) best = v;
            }
            if (best > 0) {
                if (sb.length() > 0) sb.append(", ");
                sb.append(s.name()).append(' ').append(roman(best));
            }
        }
        return sb.toString();
    }

    private Books() {}
}
