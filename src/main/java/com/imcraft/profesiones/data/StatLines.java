package com.imcraft.profesiones.data;

import com.imcraft.profesiones.data.Stats.Flag;

import java.util.ArrayList;
import java.util.List;

/** Convierte unas estadísticas en líneas de texto legibles ("Daño  +25%"). */
public final class StatLines {

    public record Line(String label, String value, boolean good) {}

    public static List<Line> of(Stats s) {
        List<Line> out = new ArrayList<>();
        // Más es mejor
        pct(out, "Daño cuerpo a cuerpo", s.attackDamage, true);
        pct(out, "Velocidad", s.moveSpeed, true);
        if (s.maxHealth != 0) {
            double hearts = s.maxHealth / 2.0;
            String v = (hearts > 0 ? "+" : "") + (hearts == Math.floor(hearts) ? String.valueOf((int) hearts) : String.valueOf(hearts));
            out.add(new Line("Corazones", v, hearts > 0));
        }
        pct(out, "Velocidad de ataque", s.attackSpeed, true);
        num(out, "Suerte", s.luck, true);
        num(out, "Empuje", s.knockback, true);
        pct(out, "Curación", s.healing, true);
        pct(out, "Experiencia", s.xp, true);
        pct(out, "Minado", s.mining, true);
        pct(out, "Minado con pico", s.pickSpeed, true);
        pct(out, "Tala con hacha", s.axeSpeed, true);
        pct(out, "Daño con proyectiles", s.projectileDamage, true);
        pct(out, "Daño a criaturas", s.damageVsMobs, true);
        pct(out, "Cosecha doble", s.cropChance, true);
        pct(out, "Pesca doble", s.fishChance, true);
        pct(out, "Reparación de ropa", s.repair, true);
        if (s.extraFood != 0) out.add(new Line("Comida extra", "+" + s.extraFood, s.extraFood > 0));
        // Menos es mejor
        tope(out, "Daño recibido", s.damageTaken);
        tope(out, "Daño por caída", s.fallDamage);
        tope(out, "Daño por fuego", s.fireDamage);
        tope(out, "Daño por explosión", s.explosionDamage);
        pct(out, "Hambre", s.hunger, false);
        pct(out, "Te detectan a", s.visibility, false);
        // Especiales
        flag(out, s, Flag.NIGHT_VISION, "Visión nocturna", true);
        flag(out, s, Flag.IRON_GUT, "Inmune a intoxicación", true);
        flag(out, s, Flag.BRAVE, "Inmune a ceguera", true);
        flag(out, s, Flag.ADRENALINE, "Adrenalina con poca vida", true);
        flag(out, s, Flag.LIGHTNING_IMMUNE, "Inmune a rayos", true);
        flag(out, s, Flag.FREEZE_IMMUNE, "No te congelas", true);
        flag(out, s, Flag.WEAK_STOMACH, "Náusea al intoxicarte", false);
        flag(out, s, Flag.COWARD, "Debilidad al ser herido", false);
        flag(out, s, Flag.ASTHMA, "Asma al correr", false);
        flag(out, s, Flag.INSOMNIA, "Insomnio", false);
        return out;
    }

    private static void pct(List<Line> out, String label, double v, boolean moreIsBetter) {
        long p = Math.round(v * 100);
        if (p == 0) return;
        out.add(new Line(label, (p > 0 ? "+" : "") + p + "%", (p > 0) == moreIsBetter));
    }

    /** 5.21.0: protección con tope (no pasa de −90 %); si llegó al tope lo dice. */
    private static void tope(List<Line> out, String label, double v) {
        double t = Stats.proteccion(v);
        long p = Math.round(t * 100);
        if (p == 0) return;
        out.add(new Line(label + (t > v + 1e-6 ? " (tope)" : ""), (p > 0 ? "+" : "") + p + "%", p < 0));
    }

    private static void num(List<Line> out, String label, double v, boolean moreIsBetter) {
        if (Math.abs(v) < 0.001) return;
        String txt = v == Math.floor(v) ? String.valueOf((long) v) : String.format(java.util.Locale.ROOT, "%.1f", v);
        out.add(new Line(label, (v > 0 ? "+" : "") + txt, (v > 0) == moreIsBetter));
    }

    private static void flag(List<Line> out, Stats s, Flag f, String label, boolean good) {
        if (s.has(f)) out.add(new Line(label, "", good));
    }

    private StatLines() {}
}
