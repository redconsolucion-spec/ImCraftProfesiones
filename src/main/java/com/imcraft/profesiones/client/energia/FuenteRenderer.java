package com.imcraft.profesiones.client.energia;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.block.fuente.FuenteBlock;
import com.imcraft.profesiones.block.fuente.FuenteBlockEntity;
import com.imcraft.profesiones.block.fuente.FuenteTipo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Hélice de la turbina de río y volante de la caldera de vapor (5.15.4). */
public class FuenteRenderer implements BlockEntityRenderer<FuenteBlockEntity> {

    public static final ResourceLocation HELICE = rl("turbina_helice"), VOLANTE = rl("caldera_volante"), VOLANTE_BIOGAS = rl("biogas_volante");

    static ResourceLocation rl(String n) {
        return new ResourceLocation(ImcraftProfesiones.MODID, "block/fuente/" + n);
    }

    public FuenteRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(FuenteBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int luz, int overlay) {
        if (be.getLevel() == null || !(be.getBlockState().getBlock() instanceof FuenteBlock b) || b.tipo == FuenteTipo.TERMOPAR) return;
        var mm = Minecraft.getInstance().getModelManager();
        var r = Minecraft.getInstance().getBlockRenderer().getModelRenderer();
        long t = be.getLevel().getGameTime();
        float vel = b.tipo == FuenteTipo.TURBINA ? (float) be.fuerza * 18F : b.tipo == FuenteTipo.BIOGAS ? (be.trabajando ? 20F : 0F)
                : be.presion > 40 && be.agua > 0.1 ? 9F : 0F;
        be.angulo = (be.angulo + (t - be.ultimoTick + pt - be.ultimoPt) * vel) % 360F;
        be.ultimoTick = t;
        be.ultimoPt = pt;
        ps.pushPose();
        ps.translate(0.5, 0, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(-(be.getBlockState().getValue(FuenteBlock.FACING).toYRot() + 180)));
        ps.translate(-0.5, 0, -0.5);
        if (b.tipo == FuenteTipo.TURBINA) {
            ps.translate(0.5, 0.5, 0);
            ps.mulPose(Axis.ZP.rotationDegrees(be.angulo));
            ps.translate(-0.5, -0.5, 0);
            MolinoRenderer.modelo(ps, buf, r, be.getBlockState(), mm.getModel(HELICE), luz);
        } else if (b.tipo == FuenteTipo.BIOGAS) {
            ps.translate(0, 6 / 16F, 8 / 16F);   // eje del volante en (x, 6, 8)
            ps.mulPose(Axis.XP.rotationDegrees(be.angulo));
            ps.translate(0, -6 / 16F, -8 / 16F);
            MolinoRenderer.modelo(ps, buf, r, be.getBlockState(), mm.getModel(VOLANTE_BIOGAS), luz);
        } else {
            ps.translate(0, 9 / 16F, 11 / 16F);   // eje del volante en (x, 9, 11)
            ps.mulPose(Axis.XP.rotationDegrees(be.angulo));
            ps.translate(0, -9 / 16F, -11 / 16F);
            MolinoRenderer.modelo(ps, buf, r, be.getBlockState(), mm.getModel(VOLANTE), luz);
        }
        ps.popPose();
    }
}
