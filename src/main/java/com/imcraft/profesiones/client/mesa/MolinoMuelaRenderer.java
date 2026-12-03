package com.imcraft.profesiones.client.mesa;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.block.mesa.MesaBlock;
import com.imcraft.profesiones.block.mesa.MesaBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;

/**
 * 5.11: dibuja la muela de arriba del molino (y la manivela, si no tiene motor) girando mientras muele.
 * El resto del molino va en su blockstate (tools/molino3d.py). Eje de la muela: (8, 8.5) px del modelo con el frente al norte.
 */
public class MolinoMuelaRenderer implements BlockEntityRenderer<MesaBlockEntity> {

    public static final ResourceLocation MUELA = new ResourceLocation(ImcraftProfesiones.MODID, "block/mesas/molino_muela");
    public static final ResourceLocation MUELA_RAJADA = new ResourceLocation(ImcraftProfesiones.MODID, "block/mesas/molino_muela_rajada");
    public static final ResourceLocation MANIVELA = new ResourceLocation(ImcraftProfesiones.MODID, "block/mesas/molino_manivela");
    /** Grados por tick con la mano (el motor y las muelas labradas lo multiplican). */
    private static final float VEL = 4.5F;

    public MolinoMuelaRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(MesaBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int luz, int overlay) {
        BlockState st = be.getBlockState();
        if (!(st.getBlock() instanceof MesaBlock mb) || !mb.mesa.id().equals("molino") || st.getValue(MesaBlock.LADO) || be.getLevel() == null) return;
        int estado = st.getValue(MesaBlock.ESTADO);
        long t = be.getLevel().getGameTime();
        if (estado != 2 && be.girandoHasta > t) be.anguloMuela += (t - be.ultimoTick + pt - be.ultimoPt) * VEL * be.velGiro;
        be.ultimoTick = t;
        be.ultimoPt = pt;
        be.anguloMuela %= 360F;

        var mm = Minecraft.getInstance().getModelManager();
        ModelBlockRenderer r = Minecraft.getInstance().getBlockRenderer().getModelRenderer();
        int rot = (int) st.getValue(MesaBlock.FACING).toYRot() + 180;   // norte = 0, como el blockstate
        ps.pushPose();
        ps.translate(0.5, 0, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(-rot));
        ps.translate(-0.5, 0, -0.5);
        ps.translate(0.5, 0, 8.5 / 16);
        ps.mulPose(Axis.YP.rotationDegrees(-be.anguloMuela));
        ps.translate(-0.5, 0, -8.5 / 16);
        r.renderModel(ps.last(), buf.getBuffer(RenderType.cutout()), st, mm.getModel(estado == 2 ? MUELA_RAJADA : MUELA), 1, 1, 1, luz,
                OverlayTexture.NO_OVERLAY, ModelData.EMPTY, RenderType.cutout());
        if (estado != 2 && st.getValue(MesaBlock.M0) != 1)   // con motor no hay manivela; roto, está tirada (blockstate)
            r.renderModel(ps.last(), buf.getBuffer(RenderType.cutout()), st, mm.getModel(MANIVELA), 1, 1, 1, luz,
                    OverlayTexture.NO_OVERLAY, ModelData.EMPTY, RenderType.cutout());
        ps.popPose();
    }
}
