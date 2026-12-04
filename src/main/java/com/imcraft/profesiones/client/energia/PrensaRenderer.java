package com.imcraft.profesiones.client.energia;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.block.aceite.PrensaBlock;
import com.imcraft.profesiones.block.aceite.PrensaBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Tornillo y manivela de la prensa a mano (5.15.3a): giran un cuarto de vuelta en cada vuelta que da el jugador. */
public class PrensaRenderer implements BlockEntityRenderer<PrensaBlockEntity> {

    public static final ResourceLocation TORNILLO = new ResourceLocation(ImcraftProfesiones.MODID, "block/aceite/prensa_tornillo_manivela");

    public PrensaRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(PrensaBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int luz, int overlay) {
        be.angulo += (be.objetivo - be.angulo) * 0.15F;
        float rot = be.getBlockState().getValue(PrensaBlock.FACING).toYRot() + 180;
        ps.pushPose();
        ps.translate(0.5, 0, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(-rot - be.angulo));
        ps.translate(-0.5, 0, -0.5);
        MolinoRenderer.modelo(ps, buf, Minecraft.getInstance().getBlockRenderer().getModelRenderer(), be.getBlockState(),
                Minecraft.getInstance().getModelManager().getModel(TORNILLO), luz);
        ps.popPose();
    }
}
