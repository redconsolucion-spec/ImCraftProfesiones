package com.imcraft.profesiones.block.energia;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fuente que entra a la red como un generador (5.15.3b; antes solo el generador armado): RedElectrica le pide después de
 * las fuentes caseras y antes de las baterías, y lo que le sobra carga las baterías cercanas.
 */
public interface FuenteRed {

    /** u/s que puede dar ahora. */
    double potencia();

    /** ¿Da corriente ahora? */
    boolean funcionando();

    /** Lo que le pidieron y lo que dio en este segundo. */
    void pedir(double u);

    void entregar(double u);

    BlockPos posicion();

    // ------------------------------------------------------------------ registro de las cargadas por mundo
    Map<ResourceKey<Level>, Set<Long>> CARGADAS = new ConcurrentHashMap<>();

    static void agregar(ServerLevel l, BlockPos p) {
        CARGADAS.computeIfAbsent(l.dimension(), k -> ConcurrentHashMap.newKeySet()).add(p.asLong());
    }

    static void quitar(ServerLevel l, BlockPos p) {
        Set<Long> s = CARGADAS.get(l.dimension());
        if (s != null) s.remove(p.asLong());
    }

    static List<FuenteRed> de(ServerLevel l) {
        List<FuenteRed> out = new ArrayList<>();
        Set<Long> s = CARGADAS.get(l.dimension());
        if (s == null) return out;
        for (Long k : new HashSet<>(s)) {
            BlockPos p = BlockPos.of(k);
            if (l.isLoaded(p) && l.getBlockEntity(p) instanceof FuenteRed f) out.add(f);
            else s.remove(k);
        }
        return out;
    }
}
