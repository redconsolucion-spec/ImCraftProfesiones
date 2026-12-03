package com.imcraft.profesiones.client.secadero;

import com.imcraft.profesiones.block.secadero.SecaderoBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Lo que se está secando, acostado sobre la rejilla (2 × 2). */
public class SecaderoRenderer implements BlockEntityRenderer<SecaderoBlockEntity> {

    private static final double[][] LUGAR = {{0.28, 0.28}, {0.72, 0.28}, {0.28, 0.72}, {0.72, 0.72}};

    public SecaderoRenderer(BlockEntityRendererProvider.Context ctx) {
    }

    @Override
    public void render(SecaderoBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int luz, int overlay) {
        for (int i = 0; i < SecaderoBlockEntity.LUGARES; i++) {
            ItemStack x = be.items().get(i);
            if (x.isEmpty()) continue;
            ps.pushPose();
            ps.translate(LUGAR[i][0], 0.52, LUGAR[i][1]);
            ps.mulPose(Axis.XP.rotationDegrees(90));
            ps.scale(0.38F, 0.38F, 0.38F);
            Minecraft.getInstance().getItemRenderer().renderStatic(x, ItemDisplayContext.FIXED, luz, overlay, ps, buf, be.getLevel(), (int) be.getBlockPos().asLong() + i);
            ps.popPose();
        }
    }
}
