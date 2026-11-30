package com.imcraft.profesiones.world;

import com.imcraft.profesiones.config.KitConfig;
import net.minecraft.server.level.ServerLevel;

/** Zona de un punto (campo, pueblo, ciudad, metrópoli) según el plano propio o la ciudad de Lost Cities y su radio. */
public final class Zones {

    public enum Zone { CAMPO, PUEBLO, CIUDAD, METROPOLI }

    public static Zone at(ServerLevel level, int x, int z) {
        if (!LostCitiesCompat.present()) return Zone.CAMPO;
        LostCitiesCompat.Chunk c = LostCitiesCompat.chunk(level, x >> 4, z >> 4);
        if (c == null || !c.city()) return Zone.CAMPO;
        return of(c);
    }

    /** Zona de un chunk de Lost Cities ya consultado. */
    public static Zone of(LostCitiesCompat.Chunk c) {
        if (c == null || !c.city()) return Zone.CAMPO;
        if (c.zone() != null) return Zone.valueOf(c.zone());
        KitConfig.Ajustes s = KitConfig.settings();
        float r = c.radius();
        if (r <= 0) return Zone.CIUDAD;
        if (r < s.ciudad_radio_pueblo) return Zone.PUEBLO;
        if (r >= s.ciudad_radio_metropoli) return Zone.METROPOLI;
        return Zone.CIUDAD;
    }

    private Zones() {}
}
