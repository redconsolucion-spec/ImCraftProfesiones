package com.imcraft.profesiones.client.energia;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.block.energia.AnemometroBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Cazoletas del anemómetro de poste (5.15.1): giran según el viento que manda el servidor (más rápido con más viento). */
public class AnemometroRenderer implements BlockEntityRenderer<AnemometroBlockEntity> {

    public static final ResourceLocation CAZOLETAS = new ResourceLocation(ImcraftProfesiones.MODID, "block/energia/anemometro_cazoletas");

    public AnemometroRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(AnemometroBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int luz, int overlay) {
        if (be.getLevel() == null) return;
        long t = be.getLevel().getGameTime();
        float dt = Math.min(40, t - be.ultimoTick + pt - be.ultimoPt);
        be.ultimoTick = t;
        be.ultimoPt = pt;
        // grados por tick: casi quieto con calma, ~50 con viento fuerte; cambia suave (inercia de las cazoletas)
        float meta = be.viento < 4 ? 0 : 2 + be.viento * 0.45F;
        be.velocidad += (meta - be.velocidad) * Math.min(1, dt * 0.03F);
        be.angulo = (be.angulo + be.velocidad * dt) % 360F;
        ps.pushPose();
        ps.translate(0.5, 0, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(-be.angulo));
        ps.translate(-0.5, 0, -0.5);
        MolinoRenderer.modelo(ps, buf, Minecraft.getInstance().getBlockRenderer().getModelRenderer(), be.getBlockState(),
                Minecraft.getInstance().getModelManager().getModel(CAZOLETAS), luz);
        ps.popPose();
    }
}
