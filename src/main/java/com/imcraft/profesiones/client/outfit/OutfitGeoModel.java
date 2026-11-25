package com.imcraft.profesiones.client.outfit;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.outfit.OutfitArmorItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

/** Modelo 3D de un conjunto de ropa: geo/outfit/<id>.geo.json + textures/outfit/<id>.png. */
public class OutfitGeoModel extends GeoModel<OutfitArmorItem> {

    public static final ResourceLocation ANIMATIONS =
            new ResourceLocation(ImcraftProfesiones.MODID, "animations/outfit.animation.json");

    private final ResourceLocation model;
    private final ResourceLocation texture;

    public OutfitGeoModel(String outfitId) {
        this.model = new ResourceLocation(ImcraftProfesiones.MODID, "geo/outfit/" + outfitId + ".geo.json");
        this.texture = OutfitModels.texture(outfitId, "");
    }

    @Override
    public ResourceLocation getModelResource(OutfitArmorItem animatable) {
        return model;
    }

    @Override
    public ResourceLocation getTextureResource(OutfitArmorItem animatable) {
        return texture;
    }

    @Override
    public ResourceLocation getAnimationResource(OutfitArmorItem animatable) {
        return ANIMATIONS;
    }
}
