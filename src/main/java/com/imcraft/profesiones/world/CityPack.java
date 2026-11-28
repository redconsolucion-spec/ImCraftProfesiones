package com.imcraft.profesiones.world;

import com.imcraft.profesiones.ImcraftProfesiones;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.fml.ModList;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Registra el paquete "ciudades" (estilos de ciudad con nuestros edificios) por encima de todos los mods,
 * para que Lost Cities Modern Tweaks u otro paquete no lo tape sin importar el orden de carga.
 */
public final class CityPack {
    private CityPack() {}

    public static final String ID = "imcraftprof_ciudades";

    public static final String TERRAIN_ID = "imcraftprof_terreno";

    public static void onAddPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.SERVER_DATA) return;
        if (ModList.get().isLoaded("lostcities")) register(event, ID, "ciudades", "ImCraft: edificios en ciudades");
        // Terreno plano con ríos, mar, árboles y cuevas (antes había que copiar el datapack a mano).
        var cfg = com.imcraft.profesiones.config.KitConfig.settings();
        if (cfg.terreno_plano) register(event, TERRAIN_ID, "terreno", "ImCraft: terreno plano con ríos, mar y cuevas");
        if (cfg.terreno_sin_mar) register(event, "imcraftprof_sin_mar", "sin_mar", "ImCraft: sin mar (ríos y lagos sí)");
        if (cfg.biomas_limitados) register(event, "imcraftprof_biomas", "biomas", "ImCraft: biomas limitados");
        if (cfg.quitar_aldeas) register(event, "imcraftprof_sin_aldeas", "sin_aldeas", "ImCraft: sin aldeas");
        if (cfg.horror_solo_decoracion && ModList.get().isLoaded("horror_element_mod"))
            register(event, "imcraftprof_sin_horror", "sin_horror", "ImCraft: Horror Elements solo como decoración");
    }

    private static void register(AddPackFindersEvent event, String packId, String folder, String title) {
        Path path = ModList.get().getModFileById(ImcraftProfesiones.MODID).getFile().findResource(folder);
        if (!Files.exists(path)) {
            ImcraftProfesiones.LOGGER.warn("No se encontró el paquete {} en {}", folder, path);
            return;
        }
        event.addRepositorySource(consumer -> {
            Pack pack = Pack.readMetaAndCreate(packId, Component.literal(title), true,
                    id -> new PathPackResources(id, path, true),
                    PackType.SERVER_DATA, Pack.Position.TOP, PackSource.BUILT_IN);
            if (pack != null) {
                consumer.accept(pack);
                ImcraftProfesiones.LOGGER.info("Paquete {} de ImCraft registrado (prioridad alta)", folder);
            }
        });
    }
}
