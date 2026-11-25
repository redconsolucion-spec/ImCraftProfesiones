package com.imcraft.profesiones.client.outfit;

import com.imcraft.profesiones.ImcraftProfesiones;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sabe qué conjuntos ya tienen modelo 3D. Los que no, se siguen dibujando con la textura plana de siempre.
 * Basta con agregar geo/outfit/<id>.geo.json y sus texturas para que un conjunto pase a 3D.
 */
public final class OutfitModels {

    private static final Map<String, Boolean> HAS_MODEL = new ConcurrentHashMap<>();
    private static final Map<String, ResourceLocation> TEXTURES = new ConcurrentHashMap<>();

    public static boolean has3d(String outfitId) {
        return HAS_MODEL.computeIfAbsent(outfitId, id -> Minecraft.getInstance().getResourceManager()
                .getResource(new ResourceLocation(ImcraftProfesiones.MODID, "geo/outfit/" + id + ".geo.json"))
                .isPresent());
    }

    public static ResourceLocation texture(String outfitId, String suffix) {
        return TEXTURES.computeIfAbsent(outfitId + suffix,
                key -> new ResourceLocation(ImcraftProfesiones.MODID, "textures/outfit/" + key + ".png"));
    }

    /** Al recargar recursos (F3+T) vuelve a revisar qué modelos existen. */
    public static void clear() {
        HAS_MODEL.clear();
    }

    private OutfitModels() {}
}
