package com.imcraft.profesiones.client.energia;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.block.aceite.PlantaBlock;
import com.imcraft.profesiones.block.aceite.PlantaBlockEntity;
import com.imcraft.profesiones.block.aceite.PlantaTipo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * Planta de biodiésel (5.15.3b): polea de la prensa girando, agitador y tanque grande del reactor, y el nivel en la
 * mirilla del reactor y del decantador.
 */
public class PlantaRenderer implements BlockEntityRenderer<PlantaBlockEntity> {

    public static final ResourceLocation POLEA = rl("prensa_electrica_polea"), AGITADOR = rl("reactor_agitador"),
            AGITADOR_GIRO = rl("reactor_agitador_giro"), TANQUE = rl("reactor_tanque_grande"), NIVEL = rl("planta_nivel");

    static ResourceLocation rl(String n) {
        return new ResourceLocation(ImcraftProfesiones.MODID, "block/aceite/" + n);
    }

    public PlantaRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(PlantaBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int luz, int overlay) {
        if (be.getLevel() == null || !(be.getBlockState().getBlock() instanceof PlantaBlock b)) return;
        var mm = Minecraft.getInstance().getModelManager();
        var r = Minecraft.getInstance().getBlockRenderer().getModelRenderer();
        var st = be.getBlockState();
        long t = be.getLevel().getGameTime();
        if (be.trabajando) be.angulo = (be.angulo + (t - be.ultimoTick + pt - be.ultimoPt) * 12F) % 360F;
        be.ultimoTick = t;
        be.ultimoPt = pt;
        ps.pushPose();
        ps.translate(0.5, 0, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(-(st.getValue(PlantaBlock.FACING).toYRot() + 180)));
        ps.translate(-0.5, 0, -0.5);
        if (b.tipo == PlantaTipo.PRENSA) {
            ps.pushPose();
            ps.translate(0, 6 / 16F, 8 / 16F);   // eje de la polea en (x, 6, 8)
            ps.mulPose(Axis.XP.rotationDegrees(be.angulo));
            ps.translate(0, -6 / 16F, -8 / 16F);
            MolinoRenderer.modelo(ps, buf, r, st, mm.getModel(POLEA), luz);
            ps.popPose();
        } else {
            float y0 = b.tipo == PlantaTipo.REACTOR ? 3 : 6, h = b.tipo == PlantaTipo.REACTOR ? 9 : 8;
            if (be.nivel > 0.01) {
                ps.pushPose();
                ps.translate(0, y0 / 16F, 0);
                ps.scale(1, Math.min(1, be.nivel) * h / 16F, 1);
                MolinoRenderer.modelo(ps, buf, r, st, mm.getModel(NIVEL), luz);
                ps.popPose();
            }
            if (b.tipo == PlantaTipo.REACTOR) {
                if (be.tanqueGrande) MolinoRenderer.modelo(ps, buf, r, st, mm.getModel(TANQUE), luz);
                if (be.agitador) {
                    ps.pushPose();
                    if (be.tanqueGrande) ps.translate(0, 8 / 16F, 0);
                    MolinoRenderer.modelo(ps, buf, r, st, mm.getModel(AGITADOR), luz);
                    ps.translate(0.5, 0, 0.5);
                    ps.mulPose(Axis.YP.rotationDegrees(be.angulo));
                    ps.translate(-0.5, 0, -0.5);
                    MolinoRenderer.modelo(ps, buf, r, st, mm.getModel(AGITADOR_GIRO), luz);
                    ps.popPose();
                }
            }
        }
        ps.popPose();
    }
}
