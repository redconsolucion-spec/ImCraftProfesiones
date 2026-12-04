package com.imcraft.profesiones.client.energia;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.block.aceite.DepositoBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Depósito grande (5.15.3c): la columna del medidor de nivel sube y baja con los litros. */
public class DepositoRenderer implements BlockEntityRenderer<DepositoBlockEntity> {

    public static final ResourceLocation NIVEL = new ResourceLocation(ImcraftProfesiones.MODID, "block/aceite/deposito_nivel");

    public DepositoRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(DepositoBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int luz, int overlay) {
        double f = Math.min(1, be.litros / DepositoBlockEntity.CAPACIDAD);
        if (f < 0.005) return;
        ps.pushPose();
        ps.translate(0, 6 / 16F, 0);   // la mirilla va de y 6 a 42 px
        ps.scale(1, (float) (f * 36 / 16), 1);
        MolinoRenderer.modelo(ps, buf, Minecraft.getInstance().getBlockRenderer().getModelRenderer(), be.getBlockState(),
                Minecraft.getInstance().getModelManager().getModel(NIVEL), luz);
        ps.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(DepositoBlockEntity be) {
        return true;
    }
}
