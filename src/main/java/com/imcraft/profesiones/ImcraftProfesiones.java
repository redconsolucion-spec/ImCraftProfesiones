package com.imcraft.profesiones;

import com.imcraft.profesiones.item.ModItems;
import com.imcraft.profesiones.network.Network;
import com.mojang.logging.LogUtils;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

/**
 * ImCraft: Profesiones
 * Profesiones, rasgos y libros de habilidad al estilo Project Zomboid para Minecraft Forge 1.20.1.
 */
@Mod(ImcraftProfesiones.MODID)
public class ImcraftProfesiones {

    public static final String MODID = "imcraftprof";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ImcraftProfesiones() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.ITEMS.register(modBus);
        modBus.addListener(this::addToCreativeTabs);
        Network.register();
        LOGGER.info("ImCraft Profesiones cargado");
    }

    private void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            for (var book : ModItems.BOOKS.values()) {
                event.accept(book);
            }
        }
    }
}
