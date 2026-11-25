package com.imcraft.profesiones.mixin;

import com.imcraft.profesiones.client.outfit.FirstPersonSleeves;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Después de dibujar el brazo en primera persona, dibuja encima la manga de la ropa 3D. */
@Mixin(PlayerRenderer.class)
public abstract class PlayerRendererMixin {

    @Inject(method = "renderHand", at = @At("TAIL"))
    private void imcraftprof$renderSleeve(PoseStack poseStack, MultiBufferSource buffer, int light,
                                          AbstractClientPlayer player, ModelPart arm, ModelPart sleeve,
                                          CallbackInfo ci) {
        FirstPersonSleeves.render(((PlayerRenderer) (Object) this).getModel(), poseStack, light, player, arm);
    }
}
