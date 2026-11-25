package com.imcraft.profesiones.data;

import java.util.Collection;
import java.util.EnumSet;

/**
 * Suma de todos los modificadores que tiene un jugador (profesión + rasgos).
 * Los valores "porcentaje" son aditivos: 0.25 = +25 %, -0.15 = -15 %.
 */
public final class Stats {

    public enum Flag {
        /** Visión nocturna en lugares oscuros. */
        NIGHT_VISION,
        /** Inmune al efecto Hambre (comida en mal estado). */
        IRON_GUT,
        /** El efecto Hambre también provoca Náusea. */
        WEAK_STOMACH,
        /** Inmune a Ceguera y Oscuridad. */
        BRAVE,
        /** Recibir daño de un monstruo provoca Debilidad. */
        COWARD,
        /** Velocidad II con poca vida. */
        ADRENALINE,
        /** Correr gasta mucha más hambre. */
        ASTHMA,
        /** Dormir provoca Lentitud y Fatiga minera. */
        INSOMNIA,
        /** Inmune a los rayos. */
        LIGHTNING_IMMUNE
    }

    // Atributos
    public double attackDamage;   // multiplicador de daño cuerpo a cuerpo
    public double moveSpeed;      // multiplicador de velocidad
    public double maxHealth;      // puntos de vida extra (2 = 1 corazón)
    public double attackSpeed;    // multiplicador de velocidad de ataque
    public double luck;           // suerte (botín y pesca)
    public double knockback;      // empuje extra

    // Multiplicadores por evento
    public double damageTaken;
    public double healing;
    public double fallDamage;
    public double hunger;
    public double xp;
    public double mining;         // velocidad de minado general
    public double pickSpeed;      // extra con pico
    public double axeSpeed;       // extra con hacha
    public double fireDamage;
    public double projectileDamage;
    public double explosionDamage;
    public double visibility;     // distancia a la que te detectan los monstruos
    public double damageVsMobs;   // daño hecho a criaturas (pacifista)
    public double cropChance;     // probabilidad de cosecha doble
    public double fishChance;     // probabilidad de pesca doble
    public int extraFood;         // hambre extra al comer

    public final EnumSet<Flag> flags = EnumSet.noneOf(Flag.class);

    public static final Stats EMPTY = new Stats();

    public void add(Stats o) {
        attackDamage += o.attackDamage;
        moveSpeed += o.moveSpeed;
        maxHealth += o.maxHealth;
        attackSpeed += o.attackSpeed;
        luck += o.luck;
        knockback += o.knockback;
        damageTaken += o.damageTaken;
        healing += o.healing;
        fallDamage += o.fallDamage;
        hunger += o.hunger;
        xp += o.xp;
        mining += o.mining;
        pickSpeed += o.pickSpeed;
        axeSpeed += o.axeSpeed;
        fireDamage += o.fireDamage;
        projectileDamage += o.projectileDamage;
        explosionDamage += o.explosionDamage;
        visibility += o.visibility;
        damageVsMobs += o.damageVsMobs;
        cropChance += o.cropChance;
        fishChance += o.fishChance;
        extraFood += o.extraFood;
        flags.addAll(o.flags);
    }

    public boolean has(Flag f) {
        return flags.contains(f);
    }

    /** Multiplicador final, nunca negativo. */
    public static float mul(double pct) {
        return (float) Math.max(0.0, 1.0 + pct);
    }

    /** Profesión + rasgos + libros leídos. */
    public static Stats of(String professionId, Collection<String> traitIds, Collection<String> bookIds) {
        Stats s = of(professionId, traitIds);
        for (String id : bookIds) {
            Book b = Books.get(id);
            if (b != null) s.add(b.mods);
        }
        return s;
    }

    /** Calcula las estadísticas de una profesión + lista de rasgos. */
    public static Stats of(String professionId, Collection<String> traitIds) {
        Stats s = new Stats();
        Profession p = Professions.get(professionId);
        if (p != null) {
            s.add(p.mods);
            for (String g : p.freeTraits) {
                Trait t = Traits.get(g);
                if (t != null) s.add(t.mods);
            }
        }
        for (String id : traitIds) {
            Trait t = Traits.get(id);
            if (t != null) s.add(t.mods);
        }
        return s;
    }
}
