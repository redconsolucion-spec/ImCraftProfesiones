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
        if (cfg.chasis_autos && ModList.get().isLoaded("vehicle_restored"))
            register(event, "imcraftprof_chasis", "chasis", "ImCraft: chasis para autos de Vehicle Restored");
        if (cfg.horror_solo_decoracion && ModList.get().isLoaded("horror_element_mod"))
            register(event, "imcraftprof_sin_horror", "sin_horror", "ImCraft: Horror Elements solo como decoración");
    }

    /**
     * Al abrir el mundo: qué paquetes de datos quedaron activos y qué tan parejo sale el terreno (para saber si el
     * terreno plano se aplicó; los mundos creados antes de activarlo se quedan con el terreno vanilla).
     */
    public static void onServerStarted(net.minecraftforge.event.server.ServerStartedEvent event) {
        try {
            var server = event.getServer();
            var activos = server.getPackRepository().getSelectedIds();
            boolean terreno = activos.contains(TERRAIN_ID);
            ImcraftProfesiones.LOGGER.info("Paquetes de datos activos: {}", activos);
            var level = server.overworld();
            var gen = level.getChunkSource().getGenerator();
            var rs = level.getChunkSource().randomState();
            var spawn = level.getSharedSpawnPos();
            int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
            for (int i = 0; i < 25; i++) {
                int x = spawn.getX() + (i % 5 - 2) * 400, z = spawn.getZ() + (i / 5 - 2) * 400;
                int h = gen.getBaseHeight(x, z, net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG, level, rs);
                min = Math.min(min, h);
                max = Math.max(max, h);
            }
            if (terreno && max - min <= 3)
                ImcraftProfesiones.LOGGER.info("Terreno plano activo: superficie entre y={} y y={}", min, max);
            else
                ImcraftProfesiones.LOGGER.warn("TERRENO NO PLANO en este mundo (paquete {} {}; superficie entre y={} y y={}). "
                        + "Solo aplica a mundos nuevos creados con terreno_plano = true.", TERRAIN_ID, terreno ? "activo" : "NO activo", min, max);
        } catch (RuntimeException e) {
            ImcraftProfesiones.LOGGER.warn("No se pudo revisar el terreno", e);
        }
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
