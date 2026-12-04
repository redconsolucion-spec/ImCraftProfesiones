package com.imcraft.profesiones.server;

import com.imcraft.profesiones.block.energia.EnergiaBlockEntity;
import com.imcraft.profesiones.block.energia.EnergiaData;
import com.imcraft.profesiones.block.energia.EnergiaTipo;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.List;

/**
 * ¿Hay corriente aquí? (5.15.0: con cuenta de potencia, ver {@link RedElectrica}).
 * <ol>
 *   <li>luz de la red mientras no haya corte: da todo;</li>
 *   <li>lo que les sobra en este segundo a las fuentes caseras a {@link #RADIO} bloques (panel, molino, pedal);</li>
 *   <li>lo que les queda a los generadores de Refurbished encendidos cerca ({@code energia_generador} u/s cada uno);</li>
 *   <li>bancos de baterías con carga a {@link #RADIO} bloques.</li>
 * </ol>
 * Los aparatos que trabajan de seguido se registran en {@link RedElectrica#consumir}; los gastos de una vez (soldar,
 * videos, fabricar en una mesa eléctrica) pasan por {@link #gastar}.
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
        if (RedElectrica.red(level)) return true;
        return libre(level, pos) >= u;
    }

    /** Unidades a la mano ahora: sobrante de las fuentes + generadores + baterías. */
    public static double libre(ServerLevel level, BlockPos pos) {
        double t = RedElectrica.generadoresLibre(level, pos);
        for (EnergiaBlockEntity b : cerca(level, pos)) t += b.tipo() == EnergiaTipo.BANCO_BATERIAS ? b.disponible() : b.sobrante;
        return t;
    }

    /** 5.14.5: unidades a la mano, o Integer.MAX_VALUE si la red da (sin corte). */
    public static int disponible(ServerLevel level, BlockPos pos) {
        if (RedElectrica.red(level)) return Integer.MAX_VALUE;
        return (int) Math.min(Integer.MAX_VALUE - 1, Math.floor(libre(level, pos)));
    }

    /**
     * Gasta {@code u} unidades de la corriente que haya: primero lo que les sobra a las fuentes, luego los generadores y al
     * final las baterías (la más cargada primero). Devuelve false (y no gasta nada) si no alcanza.
     */
    public static boolean gastar(ServerLevel level, BlockPos pos, int u) {
        if (u <= 0 || RedElectrica.red(level)) return true;
        if (libre(level, pos) < u) return false;
        double falta = u;
        List<EnergiaBlockEntity> bs = new ArrayList<>();
        for (EnergiaBlockEntity b : cerca(level, pos)) {
            if (b.tipo() == EnergiaTipo.BANCO_BATERIAS) {
                if (b.disponible() > 1e-9) bs.add(b);
                continue;
            }
            double q = Math.min(falta, b.sobrante);
            b.sobrante -= q;
            falta -= q;
        }
        if (falta > 1e-9) falta = RedElectrica.deGeneradores(level,
                RedElectrica.generadoresCerca(level, pos, com.imcraft.profesiones.config.KitConfig.settings().corte_radio_generador), falta,
                com.imcraft.profesiones.config.KitConfig.settings());
        bs.sort((a, b) -> Double.compare(b.disponible(), a.disponible()));
        for (EnergiaBlockEntity b : bs) {
            if (falta <= 1e-9) break;
            falta -= b.sacar(falta);
        }
        return true;
    }

    /** Fuentes y baterías cercanas cargadas en memoria; las posiciones que ya no tienen el bloque se borran del registro. */
    private static List<EnergiaBlockEntity> cerca(ServerLevel level, BlockPos pos) {
        EnergiaData d = EnergiaData.get(level);
        List<EnergiaBlockEntity> out = new ArrayList<>();
        for (BlockPos p : d.cerca(pos, RADIO)) {
            if (!level.isLoaded(p)) continue;
            if (level.getBlockEntity(p) instanceof EnergiaBlockEntity b) {
                if (b.desgaste < 100 || b.tipo() == EnergiaTipo.BANCO_BATERIAS) out.add(b);
            } else d.quitar(p);
        }
        return out;
    }

    private Energia() {}
}
