package com.imcraft.profesiones.client.outfit;

import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.outfit.OutfitArmorItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/**
 * Dibuja la manga de la ropa 3D sobre el brazo en primera persona.
 * Se llama desde PlayerRendererMixin cada vez que Minecraft (o un mod de armas) dibuja la mano.
 */
public final class FirstPersonSleeves {

    public static void render(PlayerModel<AbstractClientPlayer> model, PoseStack poseStack, int light,
                              AbstractClientPlayer player, ModelPart arm) {
        try {
            if (!KitConfig.settings().mangas_primera_persona) return;
            ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
            if (!(chest.getItem() instanceof OutfitArmorItem item) || !OutfitModels.has3d(item.outfit.id)) return;
            HumanoidModel<?> m = IClientItemExtensions.of(chest).getHumanoidArmorModel(player, chest, EquipmentSlot.CHEST, model);
            if (m instanceof OutfitArmorRenderer renderer) {
                renderer.renderArm(poseStack, light, arm == model.rightArm);
            }
        } catch (RuntimeException e) {
            // Nunca romper el dibujo de la mano por la manga.
        }
    }

    private FirstPersonSleeves() {}
}
