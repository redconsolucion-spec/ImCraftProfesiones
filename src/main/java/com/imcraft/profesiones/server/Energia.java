package com.imcraft.profesiones.server;

import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.world.ServiceBlocker;
import com.imcraft.profesiones.world.WorldServices;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** ¿Hay corriente aquí? Luz de la red mientras no haya corte, o un generador de Refurbished encendido cerca. */
public final class Energia {

    public static boolean hay(ServerLevel level, BlockPos pos) {
        KitConfig.Ajustes a = KitConfig.settings();
        if (!a.corte_servicios || !WorldServices.powerOut(level)) return true;
        return ServiceBlocker.generatorNear(level, pos, a.corte_radio_generador);
    }

    private Energia() {}
}
