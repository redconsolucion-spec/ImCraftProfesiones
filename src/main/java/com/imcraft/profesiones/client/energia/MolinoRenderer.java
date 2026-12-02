package com.imcraft.profesiones.client.energia;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.block.ModBlocks;
import com.imcraft.profesiones.block.energia.EnergiaBlock;
import com.imcraft.profesiones.block.energia.EnergiaBlockEntity;
import com.imcraft.profesiones.block.energia.EnergiaTipo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Dibuja lo alto del molino de viento (la torre arriba de 2 bloques va en dos segmentos, 3 y 6 bloques arriba)
 * y las aspas, que giran mientras el molino está ACTIVO. Los modelos salen de tools/energia_recursos.py.
 */
public class MolinoRenderer implements BlockEntityRenderer<EnergiaBlockEntity> {

    /** Altura del eje de las aspas en píxeles del modelo completo (energia_recursos.HUB) y su profundidad. */
    private static final float[] EJE_Y = {52, 83}, EJE_Z = {2.6F, 1.9F};
    /** Grados por tick girando. */
    private static final float[] VEL = {9F, 6F};

    public MolinoRenderer(BlockEntityRendererProvider.Context ctx) {}

    private static ResourceLocation rl(String nv, String parte) {
        return new ResourceLocation(ImcraftProfesiones.MODID, "block/energia/molino_viento_" + nv + "_" + parte);
    }

    @Override
    public void render(EnergiaBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int luz, int overlay) {
        BlockState st = be.getBlockState();
        if (!(st.getBlock() instanceof EnergiaBlock b) || b.tipo != EnergiaTipo.MOLINO_VIENTO || be.getLevel() == null) return;
        int m = st.getValue(EnergiaBlock.MEJORADO) ? 1 : 0;
        String nv = m == 1 ? "m" : "b";
        var mm = Minecraft.getInstance().getModelManager();
        ModelBlockRenderer r = Minecraft.getInstance().getBlockRenderer().getModelRenderer();
        BlockPos pos = be.getBlockPos();
        int rot = (int) st.getValue(EnergiaBlock.FACING).toYRot() + 180; // norte = 0, como el blockstate

        ps.pushPose();
        ps.translate(0.5, 0, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(-rot));
        ps.translate(-0.5, 0, -0.5);

        // segmentos de la torre: s1 recortado de y 32-80 y bajado 48 px (3 bloques); s2 de 80-128 y bajado 96 px (6 bloques)
        pieza(ps, buf, r, st, mm.getModel(rl(nv, "s1")), 3, be, pos);
        pieza(ps, buf, r, st, mm.getModel(rl(nv, "s2")), 6, be, pos);

        // aspas: bajadas (eje - 8) px, así que el eje queda en (8, 8, z) px de su modelo
        float sube = (EJE_Y[m] - 8) / 16F;
        long t = be.getLevel().getGameTime();
        if (st.getValue(EnergiaBlock.ACTIVO)) be.anguloAspas += (t - be.ultimoTickAspas + pt - be.ultimoPtAspas) * VEL[m];
        be.ultimoTickAspas = t;
        be.ultimoPtAspas = pt;
        be.anguloAspas %= 360F;
        ps.pushPose();
        ps.translate(0, sube, 0);
        float z = EJE_Z[m] / 16F;
        ps.translate(0.5, 0.5, z);
        ps.mulPose(Axis.ZP.rotationDegrees(be.anguloAspas));
        ps.translate(-0.5, -0.5, -z);
        int l = LevelRenderer.getLightColor(be.getLevel(), pos.above((int) Math.floor(sube + 0.5)));
        r.renderModel(ps.last(), buf.getBuffer(RenderType.cutout()), st, mm.getModel(rl(nv, "aspas")), 1, 1, 1, l,
                OverlayTexture.NO_OVERLAY, ModelData.EMPTY, RenderType.cutout());
        ps.popPose();

        ps.popPose();
    }

    private static void pieza(PoseStack ps, MultiBufferSource buf, ModelBlockRenderer r, BlockState st, BakedModel mod, int arriba,
                              EnergiaBlockEntity be, BlockPos pos) {
        ps.pushPose();
        ps.translate(0, arriba, 0);
        int l = LevelRenderer.getLightColor(be.getLevel(), pos.above(arriba));
        r.renderModel(ps.last(), buf.getBuffer(RenderType.cutout()), st, mod, 1, 1, 1, l, OverlayTexture.NO_OVERLAY,
                ModelData.EMPTY, RenderType.cutout());
        ps.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(EnergiaBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 96;
    }

    /** Registro del renderer, de los modelos extra del molino y del modelo «mejorado» de los objetos. */
    @Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Registro {

        @SubscribeEvent
        public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerBlockEntityRenderer(ModBlocks.ENERGIA_BE.get(), MolinoRenderer::new);
        }

        @SubscribeEvent
        public static void onModels(ModelEvent.RegisterAdditional event) {
            for (String nv : new String[]{"b", "m"})
                for (String parte : new String[]{"s1", "s2", "aspas"}) event.register(rl(nv, parte));
        }

        @SubscribeEvent
        public static void onSetup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                ResourceLocation prop = new ResourceLocation(ImcraftProfesiones.MODID, "mejorado");
                for (var b : ModBlocks.ENERGIA.values())
                    ItemProperties.register(b.get().asItem(), prop, (st, lvl, ent, seed) -> {
                        CompoundTag t = st.getTagElement("BlockStateTag");
                        return t != null && "true".equals(t.getString("mejorado")) ? 1F : 0F;
                    });
            });
        }

        private Registro() {}
    }
}
