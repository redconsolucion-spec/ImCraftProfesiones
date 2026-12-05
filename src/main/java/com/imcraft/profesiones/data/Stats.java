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
        LIGHTNING_IMMUNE,
        /** No se congela en nieve polvo. */
        FREEZE_IMMUNE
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
    public double repair;         // reparación extra de ropa (costura)

    public final EnumSet<Flag> flags = EnumSet.noneOf(Flag.class);

    public static final Stats EMPTY = new Stats();

    public void add(Stats o) {
        addScaled(o, 1.0);
    }

    /** Suma otras estadísticas multiplicadas por f (las banderas se suman igual). */
    public void addScaled(Stats o, double f) {
        attackDamage += o.attackDamage * f;
        moveSpeed += o.moveSpeed * f;
        maxHealth += o.maxHealth * f;
        attackSpeed += o.attackSpeed * f;
        luck += o.luck * f;
        knockback += o.knockback * f;
        damageTaken += o.damageTaken * f;
        healing += o.healing * f;
        fallDamage += o.fallDamage * f;
        hunger += o.hunger * f;
        xp += o.xp * f;
        mining += o.mining * f;
        pickSpeed += o.pickSpeed * f;
        axeSpeed += o.axeSpeed * f;
        fireDamage += o.fireDamage * f;
        projectileDamage += o.projectileDamage * f;
        explosionDamage += o.explosionDamage * f;
        visibility += o.visibility * f;
        damageVsMobs += o.damageVsMobs * f;
        cropChance += o.cropChance * f;
        fishChance += o.fishChance * f;
        repair += o.repair * f;
        extraFood += (int) Math.round(o.extraFood * f);
        flags.addAll(o.flags);
    }

    public boolean has(Flag f) {
        return flags.contains(f);
    }

    /** 5.21.0: lo que bajan las protecciones (recibido, fuego, explosión, caída), con tope: nunca menos de 1 − tope. */
    public static double proteccion(double pct) {
        double tope = Math.max(0, Math.min(1, com.imcraft.profesiones.config.KitConfig.settings().tope_proteccion));
        return Math.max(-tope, pct);
    }

    public static float mulProteccion(double pct) {
        return mul(proteccion(pct));
    }

    /** Multiplicador final, nunca negativo. */
    public static float mul(double pct) {
        return (float) Math.max(0.0, 1.0 + pct);
    }

    /** Profesión + rasgos + libros leídos. */
    public static Stats of(String professionId, Collection<String> traitIds, Collection<String> bookIds) {
        return of(professionId, traitIds, bookIds, java.util.Map.of(), 1.0, 1.0);
    }

    /**
     * Todo junto: profesión, rasgos (x traitMul), libros leídos (x bookMul) y niveles de habilidad.
     * @param skillXp experiencia por habilidad
     */
    public static Stats of(String professionId, Collection<String> traitIds, Collection<String> bookIds,
                           java.util.Map<String, Double> skillXp, double traitMul, double bookMul) {
        Stats s = new Stats();
        s.addScaled(of(professionId, traitIds), traitMul);
        for (String id : bookIds) {
            Book b = Books.get(id);
            if (b != null) s.addScaled(b.mods, bookMul);
        }
        s.add(Skills.statsFor(skillXp));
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
