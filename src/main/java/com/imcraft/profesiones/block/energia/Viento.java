package com.imcraft.profesiones.block.energia;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.storage.ServerLevelData;

import java.util.Locale;

/**
 * Viento del mundo (5.15.1; antes vivía en el molino). Ruido suave sobre el tiempo (un punto nuevo cada minuto, igual
 * para todo el mundo según la semilla), más fuerte en lo alto. Como el ruido sale de la semilla, se sabe cómo estará en
 * un minuto: de ahí sale «subiendo / bajando» del anemómetro.
 */
public final class Viento {

    /** Ticks por punto del ruido (1 min). */
    public static final int PASO = 1200;

    private Viento() {}

    /** Viento base de 0 a 1 en el tick {@code t} (sin altura). */
    public static double base(long seed, double t) {
        double x = t / PASO;
        long i = (long) Math.floor(x);
        double f = x - i;
        double a = azar(seed, i), b = azar(seed, i + 1);
        double s = f * f * (3 - 2 * f);
        return a + (b - a) * s;
    }

    /** Factor de la altura: y=64 → ×0.6, y=128 o más → ×1.2 (mínimo ×0.4). */
    public static double alto(int y) {
        return Mth.clamp(0.6 + (y - 64) / 64.0 * 0.6, 0.4, 1.2);
    }

    /** Viento de 0 a 1 en el lugar, ahora (lo que usa el molino; no cuenta lluvia ni tormenta). */
    public static double ahora(ServerLevel lvl, BlockPos pos) {
        return en(lvl, pos, 0);
    }

    /** Viento de 0 a 1 en el lugar dentro de {@code ticks}. */
    public static double en(ServerLevel lvl, BlockPos pos, int ticks) {
        return Mth.clamp(base(lvl.getSeed(), lvl.getGameTime() + ticks) * alto(pos.getY()), 0, 1);
    }

    /** Lo que marca un anemómetro: con lluvia sopla un poco más y en tormenta hay ráfagas fuertes. */
    public static double medido(ServerLevel lvl, BlockPos pos, int ticks) {
        double v = en(lvl, pos, ticks);
        if (lvl.isThundering()) return Math.max(0.9, Math.min(1.4, v + 0.7));
        if (lvl.isRaining()) v = Math.min(1, v * 1.2);
        return v;
    }

    /** km/h aproximados (1.0 = 60 km/h; tormenta hasta ~85). */
    public static int kmh(double v) {
        return (int) Math.round(v * 60);
    }

    /** -1 baja, 0 estable, 1 sube (comparando con dentro de 1 min). */
    public static int tendencia(ServerLevel lvl, BlockPos pos) {
        if (lvl.isThundering()) return 0;
        double d = en(lvl, pos, PASO) - en(lvl, pos, 0);
        return d > 0.05 ? 1 : d < -0.05 ? -1 : 0;
    }

    /** true si se viene una tormenta en el próximo minuto y medio. */
    public static boolean tormentaCerca(ServerLevel lvl) {
        if (lvl.isThundering() || !(lvl.getLevelData() instanceof ServerLevelData d)) return false;
        if (d.getClearWeatherTime() > 0) return false;
        boolean lluvia = d.isRaining() || d.getRainTime() < 1800;
        return lluvia && !d.isThundering() && d.getThunderTime() < 1800;
    }

    /** Texto para el anemómetro: «Viento 22 km/h (37 %), subiendo: en 1 min ≈ 50 %». */
    public static String texto(ServerLevel lvl, BlockPos pos) {
        double v = medido(lvl, pos, 0);
        StringBuilder s = new StringBuilder(String.format(Locale.ROOT, "Viento %d km/h (%.0f %%)", kmh(v), Math.min(100, v * 100)));
        if (lvl.isThundering()) s.append(": TORMENTA, ráfagas peligrosas (frena los molinos)");
        else {
            int t = tendencia(lvl, pos);
            double luego = medido(lvl, pos, PASO);
            s.append(t > 0 ? ", subiendo" : t < 0 ? ", bajando" : ", estable");
            if (t != 0) s.append(String.format(Locale.ROOT, ": en 1 min ≈ %.0f %%", Math.min(100, luego * 100)));
            if (lvl.isRaining()) s.append(" (con lluvia)");
            if (tormentaCerca(lvl)) s.append(". Se acerca una tormenta");
        }
        return s.append('.').toString();
    }

    private static double azar(long seed, long i) {
        long h = seed ^ (i * 0x9E3779B97F4A7C15L);
        h ^= h >>> 33;
        h *= 0xff51afd7ed558ccdL;
        h ^= h >>> 33;
        return (h >>> 11) / (double) (1L << 53);
    }
}
