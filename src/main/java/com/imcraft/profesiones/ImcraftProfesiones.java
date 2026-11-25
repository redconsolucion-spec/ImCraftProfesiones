package com.imcraft.profesiones;

import com.imcraft.profesiones.network.Network;
import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

/**
 * ImCraft: Profesiones
 * Profesiones y rasgos al estilo Project Zomboid para Minecraft Forge 1.20.1.
 */
@Mod(ImcraftProfesiones.MODID)
public class ImcraftProfesiones {

    public static final String MODID = "imcraftprof";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ImcraftProfesiones() {
        Network.register();
        LOGGER.info("ImCraft Profesiones cargado");
    }
}
