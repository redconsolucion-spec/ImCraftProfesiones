package com.imcraft.profesiones.client.mochila;

import com.imcraft.profesiones.mochila.MochilaBlock;
import com.imcraft.profesiones.mochila.MochilaBlockEntity;
import com.imcraft.profesiones.mochila.MochilaItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Mochila en el piso: modelo item/mochila/&lt;id&gt;_piso (base en y=0), girada hacia donde la dejaron. */
public class MochilaPisoRenderer implements BlockEntityRenderer<MochilaBlockEntity> {

    public MochilaPisoRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(MochilaBlockEntity be, float pt, PoseStack pose, MultiBufferSource buf, int light, int overlay) {
        ItemStack st = be.mochila();
        if (!(st.getItem() instanceof MochilaItem item)) return;
        Minecraft mc = Minecraft.getInstance();
        BakedModel baked = mc.getModelManager().getModel(MochilaRenderer.modelo(item.def.id(), "piso"));
        if (baked == null || baked == mc.getModelManager().getMissingModel()) return;
        float giro = -be.getBlockState().getValue(MochilaBlock.FACING).toYRot();
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(giro));
        mc.getItemRenderer().render(st, ItemDisplayContext.NONE, false, pose, buf, light, OverlayTexture.NO_OVERLAY, baked);
        pose.popPose();
    }
}
