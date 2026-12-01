package com.imcraft.profesiones.mixin;

import com.imcraft.profesiones.client.RefuerzosRender;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Dibuja los refuerzos del auto con el mismo marco que su carrocería (justo antes de render(...) de Vehicle Restored). */
@Pseudo
@Mixin(targets = {"com.mrcrayfish.vehicle.client.render.AbstractVehicleRenderer",
        "com.mrcrayfish.vehicle.client.render.AbstractLandVehicleRenderer"}, remap = false)
public abstract class VrRenderMixin {

    @Inject(method = "setupTransformsAndRender", remap = false, require = 0,
            at = @At(value = "INVOKE", remap = false,
                    target = "render(Lcom/mrcrayfish/vehicle/entity/VehicleEntity;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;FI)V"))
    private void imcraftprof$refuerzos(@Coerce Entity auto, PoseStack ps, MultiBufferSource buf, float pt, int luz, CallbackInfo ci) {
        RefuerzosRender.dibujar(auto, ps, buf, luz);
    }
}
