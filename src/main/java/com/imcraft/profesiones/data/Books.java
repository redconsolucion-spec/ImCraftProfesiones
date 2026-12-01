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

    public static final int VOLUMES = 5;

    /**
     * @param bonusText texto del bono pequeño de CADA volumen
     * @param craftItem sin uso (los libros no se fabrican)
     */
    public record Skill(String id, String name, String bonusText, String craftItem, Consumer<Book> bonus) {}

    /**
     * Un libro por habilidad (ver Skills). Cada volumen multiplica la experiencia de su rango de niveles
     * (Vol. I: 0-1 x3, II: 2-3 x5, III: 4-5 x8, IV: 6-7 x12, V: 8-9 x16) y además da este bono pequeño.
     */
    public static final List<Skill> SKILLS = List.of(
            new Skill("combate", "Combate", "+2% daño cuerpo a cuerpo", "", b -> b.damage(0.02)),
            new Skill("punteria", "Puntería", "+3% daño con proyectiles", "", b -> b.projectile(0.03)),
            new Skill("mineria", "Minería", "+4% velocidad con pico", "", b -> b.pick(0.04)),
            new Skill("tala", "Tala", "+4% velocidad con hacha", "", b -> b.axe(0.04)),
            new Skill("agricultura", "Agricultura", "+3% cosecha doble", "", b -> b.crops(0.03)),
            new Skill("pesca", "Pesca", "+3% pesca doble", "", b -> b.fish(0.03)),
            new Skill("cocina", "Cocina", "-2% hambre", "", b -> b.hunger(-0.02)),
            new Skill("primeros_auxilios", "Primeros auxilios", "+4% curación", "", b -> b.healing(0.04)),
            new Skill("atletismo", "Atletismo", "+1% velocidad", "", b -> b.speed(0.01)),
            new Skill("costura", "Costura", "+5% reparación al parchar", "", b -> b.repair(0.05)),
            new Skill("herreria", "Herrería", "Aprendes más rápido a forjar", "", b -> { }),
            new Skill("mecanica", "Mecánica", "Aprendes más rápido la mecánica", "", b -> { }),
            new Skill("carpinteria", "Carpintería", "Aprendes más rápido la carpintería", "", b -> { }),
            new Skill("albanileria", "Albañilería", "Aprendes más rápido a construir", "", b -> { }),
            new Skill("electronica", "Electrónica", "Aprendes más rápido la electrónica", "", b -> { }),
            new Skill("quimica", "Química", "Aprendes más rápido la química", "", b -> { })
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
