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

    public static void onAddPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.SERVER_DATA) return;
        if (!ModList.get().isLoaded("lostcities")) return;
        Path path = ModList.get().getModFileById(ImcraftProfesiones.MODID).getFile().findResource("ciudades");
        if (!Files.exists(path)) {
            ImcraftProfesiones.LOGGER.warn("No se encontró el paquete de ciudades en {}", path);
            return;
        }
        event.addRepositorySource(consumer -> {
            Pack pack = Pack.readMetaAndCreate(ID, Component.literal("ImCraft: edificios en ciudades"), true,
                    id -> new PathPackResources(id, path, true),
                    PackType.SERVER_DATA, Pack.Position.TOP, PackSource.BUILT_IN);
            if (pack != null) {
                consumer.accept(pack);
                ImcraftProfesiones.LOGGER.info("Paquete de ciudades de ImCraft registrado (prioridad alta)");
            }
        });
    }
}
