package com.imcraft.profesiones.client.outfit;

import com.imcraft.profesiones.outfit.OutfitArmorItem;
import com.imcraft.profesiones.outfit.OutfitHelper;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

/**
 * Dibuja la ropa en 3D. La textura cambia según el estado de la pieza:
 * limpia (60 % o más), sucia (25-60 %) y rota (menos de 25 %).
 */
public class OutfitArmorRenderer extends GeoArmorRenderer<OutfitArmorItem> {

    public static final float DIRTY_BELOW = 0.60F;

    private final String outfitId;
    /** Mientras se dibuja una sola manga en primera persona: true = derecha, false = izquierda. */
    private Boolean onlyArm;

    public OutfitArmorRenderer(String outfitId) {
        super(new OutfitGeoModel(outfitId));
        this.outfitId = outfitId;
    }

    @Override
    public ResourceLocation getTextureLocation(OutfitArmorItem animatable) {
        ItemStack stack = getCurrentStack();
        String suffix = "";
        if (stack != null && !stack.isEmpty()) {
            float condition = OutfitHelper.condition(stack);
            if (condition < OutfitHelper.TORN_BELOW) suffix = "_roto";
            else if (condition < DIRTY_BELOW) suffix = "_sucio";
        }
        return OutfitModels.texture(outfitId, suffix);
    }

    /** Dibuja solo la manga derecha o izquierda (primera persona). Llamar después de prepForRender. */
    public void renderArm(PoseStack poseStack, int light, boolean right) {
        onlyArm = right;
        try {
            renderToBuffer(poseStack, null, light, OverlayTexture.NO_OVERLAY, 1F, 1F, 1F, 1F);
        } finally {
            onlyArm = null;
        }
    }

    @Override
    protected void applyBoneVisibilityBySlot(EquipmentSlot currentSlot) {
        super.applyBoneVisibilityBySlot(currentSlot);
        if (onlyArm != null) {
            setBoneVisible(getBodyBone(), false);
            setBoneVisible(onlyArm ? getLeftArmBone() : getRightArmBone(), false);
        }
    }
}
