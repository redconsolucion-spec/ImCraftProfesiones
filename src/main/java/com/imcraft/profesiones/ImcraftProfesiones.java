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
        com.imcraft.profesiones.block.ModBlocks.init();
        com.imcraft.profesiones.mochila.MochilaRegistro.init();
        com.imcraft.profesiones.almacen.AlmacenRegistro.init();
        com.imcraft.profesiones.block.ModBlocks.BLOCKS.register(modBus);
        com.imcraft.profesiones.block.ModBlocks.BLOCK_ENTITIES.register(modBus);
        com.imcraft.profesiones.block.ModBlocks.MENUS.register(modBus);
        ModItems.ITEMS.register(modBus);
        com.imcraft.profesiones.server.CantidadesRecipe.SERIALIZER.getId(); // registra "con_cantidades"
        com.imcraft.profesiones.server.EnsambleRecipe.SERIALIZERS.register(modBus);
        com.imcraft.profesiones.server.ZoneLoot.SERIALIZERS.register(modBus);
        com.imcraft.profesiones.server.Sal.FEATURES.register(modBus);
        modBus.addListener(this::addToCreativeTabs);
        modBus.addListener((net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent e) ->
                com.imcraft.profesiones.world.LostCitiesCompat.requestApi());
        modBus.addListener(com.imcraft.profesiones.world.CityPack::onAddPackFinders);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(com.imcraft.profesiones.world.CityPack::onServerStarted);
        Network.register();
        LOGGER.info("ImCraft Profesiones cargado");
    }

    private void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) ModItems.ARMAS.values().forEach(event::accept);
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModItems.DIARIO);
            event.accept(ModItems.TRAPO);
            ModItems.RETALES.values().forEach(event::accept);
            com.imcraft.profesiones.mochila.MochilaRegistro.ITEMS.values().forEach(event::accept);
            com.imcraft.profesiones.mochila.MochilaRegistro.MEJORAS.values().forEach(event::accept);
            event.accept(com.imcraft.profesiones.mochila.MochilaRegistro.BOLSA);
            event.accept(com.imcraft.profesiones.mochila.MochilaRegistro.SABANA);
            event.accept(com.imcraft.profesiones.mochila.MochilaRegistro.PILAS);
            com.imcraft.profesiones.almacen.AlmacenRegistro.ITEMS.values().forEach(event::accept);
            event.accept(com.imcraft.profesiones.almacen.AlmacenRegistro.TERMINAL_ITEM);
            event.accept(com.imcraft.profesiones.almacen.AlmacenRegistro.CANDADO);
            com.imcraft.profesiones.almacen.AlmacenRegistro.PIEZA.values().forEach(event::accept);
            com.imcraft.profesiones.almacen.AlmacenRegistro.RED_ITEMS.forEach(event::accept);   // 5.16.0
            event.accept(com.imcraft.profesiones.almacen.AlmacenRegistro.JUNTAS);
            event.accept(ModItems.AGUJA);
            for (var pieza : ModItems.PROTECCION.values()) event.accept(pieza);
            for (var it : ModItems.MANTENIMIENTO.values()) event.accept(it);
            for (var it : ModItems.MEDICINAS.values()) event.accept(it);
            for (var it : ModItems.MEJORAS.values()) event.accept(it);
            for (var it : ModItems.MOLDES.values()) event.accept(it);
            for (var it : ModItems.PIEZAS.values()) event.accept(it);
            event.accept(ModItems.ATIZADOR);
            event.accept(ModItems.ESCORIA);
            event.accept(ModItems.CLAVOS);
            event.accept(ModItems.REMACHES);
            event.accept(ModItems.VARILLA_DELGADA);
            event.accept(ModItems.ELECTRODOS);
            event.accept(ModItems.FUNDENTE);
            event.accept(ModItems.TANQUE_VACIO);
            event.accept(ModItems.TANQUE_OXIGENO);
            event.accept(ModItems.TANQUE_ACETILENO);
            event.accept(ModItems.TANQUE_GAS);
            event.accept(ModItems.CARBURO);
            event.accept(ModItems.CHATARRA);
            event.accept(ModItems.ALAMBRE_COBRE);
            event.accept(ModItems.MANGO_CORTO);
            ModItems.CABEZAS.values().forEach(event::accept);
            event.accept(ModItems.MANGO_LARGO);
            event.accept(ModItems.MANGO_FORRADO);
            event.accept(ModItems.DUELA);
            event.accept(ModItems.CULATA);
            event.accept(ModItems.TENDON);
            event.accept(ModItems.COMIDA_PODRIDA);
            event.accept(ModItems.BASCULA);
            com.imcraft.profesiones.block.ModBlocks.SAL_ITEMS.forEach(event::accept);
            event.accept(ModItems.ROCA_SALINA_MOLIDA);
            event.accept(ModItems.BRUJULA_SAL);
            event.accept(ModItems.FRASCO);
            event.accept(ModItems.LATA_VACIA);
            event.accept(ModItems.LATA_ABIERTA);
            event.accept(ModItems.ABRELATAS);
            event.accept(com.imcraft.profesiones.block.ModBlocks.SECADERO_ITEM);
            event.accept(com.imcraft.profesiones.block.ModBlocks.AHUMADOR_ITEM);
            event.accept(com.imcraft.profesiones.block.ModBlocks.COMPOSTERA_ITEM);
            event.accept(ModItems.COMPOSTA);
            event.accept(ModItems.VARA);
            event.accept(ModItems.ACOLCHADO);
            event.accept(ModItems.MANGO_HUESO);
            event.accept(ModItems.CUERDA_FIBRA);
            event.accept(ModItems.PIEDRA_AFILAR);
            event.accept(ModItems.DESARMADOR);
            event.accept(ModItems.CIZALLA);
            event.accept(ModItems.SOPLETE);
            event.accept(ModItems.MANGUERA);
            ModItems.DIY.values().forEach(event::accept);
            ModItems.VHS.values().forEach(event::accept);
            event.accept(com.imcraft.profesiones.block.ModBlocks.BIODIGESTOR_ITEM);
            event.accept(com.imcraft.profesiones.block.ModBlocks.ALAMBIQUE_ITEM);
            for (var x : java.util.List.of(ModItems.ETANOL, ModItems.CENIZA, ModItems.LEJIA, ModItems.SEBO, ModItems.CAL_VIVA, ModItems.CEMENTO,
                    ModItems.SALITRE, ModItems.AZUFRE)) event.accept(x);
            event.accept(com.imcraft.profesiones.block.ModBlocks.CARBONERA_ITEM);
            com.imcraft.profesiones.block.ModBlocks.ENERGIA_ITEMS.forEach(event::accept);
            ModItems.REFUERZOS.values().forEach(event::accept);
            ModItems.CHASIS.values().forEach(event::accept);
            for (var magazine : ModItems.MAGAZINES.values()) {
                event.accept(magazine);
            }
            for (var book : ModItems.BOOKS.values()) {
                event.accept(book);
            }
        }
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(com.imcraft.profesiones.block.ModBlocks.GABINETE_ITEM);
            event.accept(com.imcraft.profesiones.block.ModBlocks.CAJA_ITEM);
            for (var it : com.imcraft.profesiones.block.ModBlocks.MUEBLE_ITEMS) event.accept(it);
            for (var it : com.imcraft.profesiones.block.ModBlocks.MESA_ITEMS) event.accept(it);
            for (var it : com.imcraft.profesiones.block.ModBlocks.BARRICADA_ITEMS) event.accept(it);
        }
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            for (var piece : ModItems.OUTFIT_PIECES.values()) {
                event.accept(piece);
            }
        }
    }
}
