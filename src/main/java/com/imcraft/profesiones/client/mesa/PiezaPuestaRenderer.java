package com.imcraft.profesiones.client.mesa;

import com.imcraft.profesiones.block.PiezaPuestaBlock;
import com.imcraft.profesiones.block.PiezaPuestaBlockEntity;
import com.imcraft.profesiones.item.PiezaItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;

/** Dibuja la pieza puesta acostada sobre el bloque, girada hacia donde miraba quien la puso; al rojo brilla. */
public class PiezaPuestaRenderer implements BlockEntityRenderer<PiezaPuestaBlockEntity> {

    public PiezaPuestaRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(PiezaPuestaBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int luz, int overlay) {
        if (be.pieza.isEmpty() || be.getLevel() == null) return;
        float giro = be.getBlockState().getValue(PiezaPuestaBlock.FACING).toYRot();
        if (PiezaItem.alRojo(be.pieza, be.getLevel())) luz = LightTexture.FULL_BRIGHT;
        ps.pushPose();
        ps.translate(0.5, 0.11, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(-giro));
        ps.mulPose(Axis.XP.rotationDegrees(90));
        ps.scale(0.7F, 0.7F, 0.7F);
        Minecraft.getInstance().getItemRenderer().renderStatic(be.pieza, ItemDisplayContext.FIXED, luz, overlay, ps, buf,
                be.getLevel(), (int) be.getBlockPos().asLong());
        ps.popPose();
    }
}
