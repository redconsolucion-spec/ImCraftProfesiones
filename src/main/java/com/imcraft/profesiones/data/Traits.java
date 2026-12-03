package com.imcraft.profesiones.data;

import com.imcraft.profesiones.data.Stats.Flag;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Lista de rasgos, basada en los de Project Zomboid. */
public final class Traits {

    private static final Map<String, Trait> ALL = new LinkedHashMap<>();

    private static Trait add(Trait t) {
        ALL.put(t.id, t);
        return t;
    }

    static {
        // ---------------- POSITIVOS (cuestan puntos) ----------------
        add(new Trait("fuerte", "Fuerte", -10, "fuerza",
                "+25% daño cuerpo a cuerpo y más empuje a los enemigos.")
                .damage(0.25).knockback(0.5));
        add(new Trait("robusto", "Robusto", -6, "fuerza",
                "+10% daño cuerpo a cuerpo y +1 corazón.")
                .damage(0.10).health(2));
        add(new Trait("atletico", "Atlético", -6, "forma",
                "+12% velocidad de movimiento.")
                .speed(0.12));
        add(new Trait("en_forma", "En forma", -6, "forma",
                "+2 corazones y +5% velocidad.")
                .health(4).speed(0.05));
        add(new Trait("aprendiz_rapido", "Aprendiz rápido", -6, "aprendizaje",
                "+30% de experiencia ganada.")
                .xp(0.30));
        add(new Trait("afortunado", "Afortunado", -4, "suerte",
                "+1 de suerte: mejor botín en cofres y pesca.")
                .luck(1));
        add(new Trait("ojos_de_gato", "Ojos de gato", -2, "vision",
                "Ves en la oscuridad (visión nocturna en lugares oscuros).")
                .flag(Flag.NIGHT_VISION));
        add(new Trait("comedor_ligero", "Comedor ligero", -4, "apetito",
                "Te da hambre un 25% más lento.")
                .hunger(-0.25));
        add(new Trait("piel_gruesa", "Piel gruesa", -8, "piel",
                "-15% de daño recibido.")
                .damageTaken(-0.15));
        add(new Trait("curacion_rapida", "Curación rápida", -6, "curacion",
                "Te curas un 40% más rápido.")
                .healing(0.40));
        add(new Trait("agil", "Ágil", -4, "caidas",
                "-40% de daño por caída.")
                .fall(-0.40));
        add(new Trait("estomago_de_hierro", "Estómago de hierro", -3, "estomago",
                "Inmune a la intoxicación por comida (efecto Hambre).")
                .flag(Flag.IRON_GUT));
        add(new Trait("discreto", "Discreto", -4, "visibilidad",
                "Los monstruos te detectan a la mitad de distancia.")
                .visibility(-0.5));
        add(new Trait("valiente", "Valiente", -4, "miedo",
                "Inmune a Ceguera y Oscuridad.")
                .flag(Flag.BRAVE));
        add(new Trait("diestro", "Diestro", -2, "destreza",
                "+10% velocidad de ataque.")
                .attackSpeed(0.10));
        add(new Trait("hachero", "Hachero", -4, null,
                "+50% velocidad talando con hacha.")
                .axe(0.50));
        add(new Trait("manitas", "Manitas", -8, null,
                "+20% velocidad para romper cualquier bloque.")
                .mining(0.20));
        add(new Trait("pescador_aficionado", "Pescador aficionado", -4, null,
                "30% de probabilidad de pescar el doble.")
                .fish(0.30));
        add(new Trait("adrenalina", "Adicto a la adrenalina", -4, null,
                "Con menos de 30% de vida obtienes Velocidad II.")
                .flag(Flag.ADRENALINE));

        // ---------------- NEGATIVOS (dan puntos) ----------------
        add(new Trait("debil", "Débil", 10, "fuerza",
                "-25% daño cuerpo a cuerpo y menos empuje.")
                .damage(-0.25).knockback(-0.3));
        add(new Trait("endeble", "Endeble", 6, "fuerza",
                "-10% daño cuerpo a cuerpo y -1 corazón.")
                .damage(-0.10).health(-2));
        add(new Trait("fuera_de_forma", "Fuera de forma", 6, "forma",
                "-8% velocidad de movimiento.")
                .speed(-0.08));
        add(new Trait("sedentario", "Sedentario", 10, "forma",
                "-15% velocidad y -2 corazones.")
                .speed(-0.15).health(-4));
        add(new Trait("aprendiz_lento", "Aprendiz lento", 6, "aprendizaje",
                "-30% de experiencia ganada.")
                .xp(-0.30));
        add(new Trait("desafortunado", "Desafortunado", 4, "suerte",
                "-1 de suerte: peor botín en cofres y pesca.")
                .luck(-1));
        add(new Trait("gloton", "Glotón", 4, "apetito",
                "Te da hambre un 25% más rápido.")
                .hunger(0.25));
        add(new Trait("piel_fina", "Piel fina", 8, "piel",
                "+15% de daño recibido.")
                .damageTaken(0.15));
        add(new Trait("curacion_lenta", "Curación lenta", 6, "curacion",
                "Te curas un 40% más lento.")
                .healing(-0.40));
        add(new Trait("torpe", "Torpe", 2, "caidas",
                "+40% de daño por caída.")
                .fall(0.40));
        add(new Trait("estomago_debil", "Estómago débil", 3, "estomago",
                "La comida en mal estado también te da Náusea.")
                .flag(Flag.WEAK_STOMACH));
        add(new Trait("llamativo", "Llamativo", 4, "visibilidad",
                "Los monstruos te detectan desde un 50% más lejos.")
                .visibility(0.5));
        add(new Trait("cobarde", "Cobarde", 2, "miedo",
                "Al recibir daño de un monstruo te entra Debilidad.")
                .flag(Flag.COWARD));
        add(new Trait("asmatico", "Asmático", 5, null,
                "Correr te da mucha más hambre.")
                .flag(Flag.ASTHMA));
        // 5.4.1: los rasgos de peso solo dan el peso inicial; los efectos salen del rango de peso (server/Peso)
        add(new Trait("sobrepeso", "Sobrepeso", 6, "peso",
                "Empiezas con 88-95 kg: más lento y te cansas antes. Comiendo menos y moviéndote puedes bajar."));
        add(new Trait("obeso", "Obeso", 10, "peso",
                "Empiezas con 102-110 kg: lento, te cansas mucho y las caídas duelen más. Se puede bajar con tiempo."));
        add(new Trait("bajo_peso", "Bajo peso", 6, "peso",
                "Empiezas con 58-63 kg: menos daño. Comiendo bien puedes subir."));
        add(new Trait("pacifista", "Pacifista", 4, null,
                "-25% de daño a las criaturas.")
                .vsMobs(-0.25));
        add(new Trait("insomne", "Insomne", 6, null,
                "Dormir no te descansa: al despertar tienes Lentitud y Fatiga minera 1 min.")
                .flag(Flag.INSOMNIA));
    }

    public static Trait get(String id) {
        return id == null ? null : ALL.get(id);
    }

    public static Collection<Trait> all() {
        return Collections.unmodifiableCollection(ALL.values());
    }

    /** Positivos primero, luego negativos, en orden de definición. */
    public static List<Trait> sorted() {
        List<Trait> list = new ArrayList<>();
        for (Trait t : ALL.values()) if (t.isPositive()) list.add(t);
        for (Trait t : ALL.values()) if (!t.isPositive()) list.add(t);
        return list;
    }

    private Traits() {}
}
