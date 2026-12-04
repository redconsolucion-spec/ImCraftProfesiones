package com.imcraft.profesiones.server;

import com.imcraft.profesiones.block.energia.EnergiaBlock;
import com.imcraft.profesiones.block.energia.EnergiaBlockEntity;
import com.imcraft.profesiones.block.energia.EnergiaData;
import com.imcraft.profesiones.block.energia.EnergiaTipo;
import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.world.ServiceBlocker;
import com.imcraft.profesiones.world.WorldServices;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.List;

/**
 * ¿Hay corriente aquí? En orden:
 * <ol>
 *   <li>luz de la red mientras no haya corte;</li>
 *   <li>un generador de Refurbished encendido cerca;</li>
 *   <li>una fuente casera produciendo (panel, molino o pedal con ACTIVO) a {@link #RADIO} bloques;</li>
 *   <li>bancos de baterías con carga a {@link #RADIO} bloques.</li>
 * </ol>
 * Las tres primeras no descuentan nada (la fuente da lo que produce al momento); solo las baterías se gastan.
 */
public final class Energia {

    /** Radio en bloques para fuentes caseras y baterías. */
    public static final double RADIO = 12;

    /** Hay corriente para un consumo pequeño (1 unidad). */
    public static boolean hay(ServerLevel level, BlockPos pos) {
        return hay(level, pos, 1);
    }

    /** Hay corriente para gastar {@code u} unidades, sin gastarlas. */
    public static boolean hay(ServerLevel level, BlockPos pos, int u) {
        if (gratis(level, pos)) return true;
        int total = 0;
        for (EnergiaBlockEntity b : baterias(level, pos)) {
            total += b.carga;
            if (total >= u) return true;
        }
        return false;
    }

    /** 5.14.5: unidades que hay en las baterías cercanas, o Integer.MAX_VALUE si la corriente es gratis (red, generador o fuente). */
    public static int disponible(ServerLevel level, BlockPos pos) {
        if (gratis(level, pos)) return Integer.MAX_VALUE;
        long total = 0;
        for (EnergiaBlockEntity b : baterias(level, pos)) total += b.carga;
        return (int) Math.min(Integer.MAX_VALUE - 1, total);
    }

    /**
     * Gasta {@code u} unidades de la corriente que haya. Devuelve false (y no gasta nada) si no alcanza.
     * Las baterías se gastan empezando por la más cargada.
     */
    public static boolean gastar(ServerLevel level, BlockPos pos, int u) {
        if (u <= 0 || gratis(level, pos)) return true;
        List<EnergiaBlockEntity> bs = baterias(level, pos);
        int total = 0;
        for (EnergiaBlockEntity b : bs) total += b.carga;
        if (total < u) return false;
        bs.sort((a, b) -> Integer.compare(b.carga, a.carga));
        int falta = u;
        for (EnergiaBlockEntity b : bs) {
            int q = Math.min(falta, b.carga);
            if (q <= 0) continue;
            b.carga -= q;
            b.setChanged();
            falta -= q;
            if (falta == 0) break;
        }
        return true;
    }

    /** Red, generador de Refurbished o fuente casera activa cerca: no gasta baterías. */
    private static boolean gratis(ServerLevel level, BlockPos pos) {
        KitConfig.Ajustes a = KitConfig.settings();
        if (!a.corte_servicios || !WorldServices.powerOut(level)) return true;
        if (ServiceBlocker.generatorNear(level, pos, a.corte_radio_generador)) return true;
        for (EnergiaBlockEntity b : fuentes(level, pos)) {
            if (b.tipo() != EnergiaTipo.BANCO_BATERIAS && b.getBlockState().getValue(EnergiaBlock.ACTIVO)) return true;
        }
        return false;
    }

    private static List<EnergiaBlockEntity> baterias(ServerLevel level, BlockPos pos) {
        List<EnergiaBlockEntity> out = new ArrayList<>();
        for (EnergiaBlockEntity b : fuentes(level, pos)) {
            if (b.tipo() == EnergiaTipo.BANCO_BATERIAS && b.carga > 0) out.add(b);
        }
        return out;
    }

    /** Fuentes cercanas cargadas en memoria; las posiciones que ya no tienen el bloque se borran del registro. */
    private static List<EnergiaBlockEntity> fuentes(ServerLevel level, BlockPos pos) {
        EnergiaData d = EnergiaData.get(level);
        List<EnergiaBlockEntity> out = new ArrayList<>();
        for (BlockPos p : d.cerca(pos, RADIO)) {
            if (!level.isLoaded(p)) continue;
            if (level.getBlockEntity(p) instanceof EnergiaBlockEntity b) out.add(b);
            else d.quitar(p);
        }
        return out;
    }

    private Energia() {}
}
