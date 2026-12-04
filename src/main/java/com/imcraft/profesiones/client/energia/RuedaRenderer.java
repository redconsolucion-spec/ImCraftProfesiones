package com.imcraft.profesiones.client.energia;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.block.aceite.MolinoAceiteBlock;
import com.imcraft.profesiones.block.aceite.MolinoAceiteBlockEntity;
import com.imcraft.profesiones.block.aceite.RuedaBlock;
import com.imcraft.profesiones.block.aceite.RuedaBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Rueda hidráulica (gira según la fuerza del agua; alternador si lo tiene) y corredera del molino de aceite (5.15.3b). */
public class RuedaRenderer<T extends BlockEntity> implements BlockEntityRenderer<T> {

    public static final ResourceLocation RUEDA = rl("rueda_giro"), ALTERNADOR = rl("rueda_alternador"), CORREDERA = rl("molino_aceite_corredera");

    static ResourceLocation rl(String n) {
        return new ResourceLocation(ImcraftProfesiones.MODID, "block/aceite/" + n);
    }

    public RuedaRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(T be0, float pt, PoseStack ps, MultiBufferSource buf, int luz, int overlay) {
        if (be0.getLevel() == null) return;
        var mm = Minecraft.getInstance().getModelManager();
        var r = Minecraft.getInstance().getBlockRenderer().getModelRenderer();
        long t = be0.getLevel().getGameTime();
        ps.pushPose();
        ps.translate(0.5, 0, 0.5);
        if (be0 instanceof RuedaBlockEntity be) {
            ps.mulPose(Axis.YP.rotationDegrees(-(be.getBlockState().getValue(RuedaBlock.FACING).toYRot() + 180)));
            ps.translate(-0.5, 0, -0.5);
            be.angulo = (be.angulo + (float) (t - be.ultimoTick + pt - be.ultimoPt) * (float) be.fuerza * 3F) % 360F;
            be.ultimoTick = t;
            be.ultimoPt = pt;
            if (be.alternador) MolinoRenderer.modelo(ps, buf, r, be.getBlockState(), mm.getModel(ALTERNADOR), luz);
            ps.translate(0.5, 0.5, 0.5);
            ps.mulPose(Axis.XP.rotationDegrees(be.angulo));
            ps.translate(-0.5, -0.5, -0.5);
            MolinoRenderer.modelo(ps, buf, r, be.getBlockState(), mm.getModel(RUEDA), luz);
        } else if (be0 instanceof MolinoAceiteBlockEntity be) {
            if (be.girando) be.angulo = (be.angulo + (float) (t - be.ultimoTick + pt - be.ultimoPt) * 2.5F) % 360F;
            be.ultimoTick = t;
            be.ultimoPt = pt;
            ps.mulPose(Axis.YP.rotationDegrees(-(be.getBlockState().getValue(MolinoAceiteBlock.FACING).toYRot() + 180) - be.angulo));
            ps.translate(-0.5, 0, -0.5);
            MolinoRenderer.modelo(ps, buf, r, be.getBlockState(), mm.getModel(CORREDERA), luz);
        }
        ps.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(T be) {
        return true;
    }
}
