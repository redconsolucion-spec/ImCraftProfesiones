package com.imcraft.profesiones.client.energia;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.block.ModBlocks;
import com.imcraft.profesiones.block.energia.EnergiaBlock;
import com.imcraft.profesiones.block.energia.EnergiaBlockEntity;
import com.imcraft.profesiones.block.energia.EnergiaTipo;
import com.imcraft.profesiones.block.energia.MejoraEnergia;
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

    /** 5.15.1: modelos de las mejoras puestas (tools/energia3d.py mejoras). */
    private static ResourceLocation mej(String n) {
        return new ResourceLocation(ImcraftProfesiones.MODID, "block/energia/mejora/" + n);
    }

    /** 5.15.5: cable rojo de las pinzas (el negro es la manguera del generador). */
    static final ResourceLocation CABLE_ROJO = new ResourceLocation(ImcraftProfesiones.MODID, "block/energia/mejora/cable_rojo");

    /** Dónde va el sensor del seguidor (px del modelo, centro de su base) en el básico y el mejorado (energia3d.SENSOR). */
    private static final float[][] SENSOR = {{5.0F, 5.6F, 14.6F}, {4.5F, 8.6F, 8.25F}};

    @Override
    public void render(EnergiaBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int luz, int overlay) {
        BlockState st = be.getBlockState();
        if (!(st.getBlock() instanceof EnergiaBlock b) || be.getLevel() == null) return;
        if (b.tipo == EnergiaTipo.BANCO_BATERIAS && be.autoId != 0) {   // 5.15.5: pinzas al auto (cable rojo y negro)
            var e = be.getLevel().getEntity(be.autoId);
            if (e != null) {
                var mm = Minecraft.getInstance().getModelManager();
                ModelBlockRenderer r = Minecraft.getInstance().getBlockRenderer().getModelRenderer();
                var o = be.getBlockPos();
                var frente = e.getPosition(pt).add(e.getLookAngle().scale(1.6)).add(0, 0.7, 0).subtract(o.getX(), o.getY(), o.getZ());
                var lado = new net.minecraft.world.phys.Vec3(-e.getLookAngle().z, 0, e.getLookAngle().x).scale(0.12);
                Cable.dibujar(ps, buf, r, st, mm.getModel(CABLE_ROJO), luz, new net.minecraft.world.phys.Vec3(0.35, 1.2, 0.5), frente.add(lado));
                Cable.dibujar(ps, buf, r, st, mm.getModel(GeneradorRenderer.rl("manguera")), luz, new net.minecraft.world.phys.Vec3(0.65, 1.2, 0.5), frente.subtract(lado));
            }
        }
        if (b.tipo != EnergiaTipo.MOLINO_VIENTO) {
            if (be.mejoras != 0) mejoras(be, b.tipo, st, pt, ps, buf, luz);
            return;
        }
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
        int l = LevelRenderer.getLightColor(be.getLevel(), pos.above((int) Math.floor(sube + 0.5)));
        boolean freno = be.tiene(MejoraEnergia.FRENO);
        if (freno) modelo(ps, buf, r, st, mm.getModel(mej("freno_pinza")), l);   // 5.15.1: la pinza no gira
        ps.translate(0.5, 0.5, z);
        ps.mulPose(Axis.ZP.rotationDegrees(be.anguloAspas));
        ps.translate(-0.5, -0.5, -z);
        ResourceLocation aspas = be.tiene(MejoraEnergia.ASPAS) ? mej("aspas_fibra_" + nv) : rl(nv, "aspas");   // 5.15.1
        r.renderModel(ps.last(), buf.getBuffer(RenderType.cutout()), st, mm.getModel(aspas), 1, 1, 1, l,
                OverlayTexture.NO_OVERLAY, ModelData.EMPTY, RenderType.cutout());
        if (freno) modelo(ps, buf, r, st, mm.getModel(mej("freno_disco")), l);
        ps.popPose();

        ps.popPose();
    }

    /** 5.15.1: seguidor solar (con su sensor que sigue al sol), volante de inercia y regulador de carga. */
    private static void mejoras(EnergiaBlockEntity be, EnergiaTipo tipo, BlockState st, float pt, PoseStack ps, MultiBufferSource buf, int luz) {
        var mm = Minecraft.getInstance().getModelManager();
        ModelBlockRenderer r = Minecraft.getInstance().getBlockRenderer().getModelRenderer();
        int m = st.getValue(EnergiaBlock.MEJORADO) ? 1 : 0;
        String nv = m == 1 ? "m" : "b";
        int rot = (int) st.getValue(EnergiaBlock.FACING).toYRot() + 180;
        ps.pushPose();
        ps.translate(0.5, 0, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(-rot));
        ps.translate(-0.5, 0, -0.5);
        switch (tipo) {
            case PANEL_SOLAR -> {
                if (be.tiene(MejoraEnergia.SEGUIDOR)) {
                    modelo(ps, buf, r, st, mm.getModel(mej("seguidor_" + nv)), luz);
                    // el sensor apunta al sol: este al amanecer, sur a mediodía, oeste al ponerse; de noche espera al este
                    long t = Math.floorMod(be.getLevel().getDayTime(), 24000L);
                    float f = t < 12000 ? (t + pt) / 12000F : 0F;
                    float yaw = 90F - 180F * f;
                    float[] s = SENSOR[m];
                    ps.pushPose();
                    ps.translate((s[0] - 8) / 16F, s[1] / 16F, (s[2] - 8) / 16F);
                    ps.translate(0.5, 0, 0.5);
                    ps.mulPose(Axis.YP.rotationDegrees(yaw + rot));
                    ps.translate(-0.5, 0, -0.5);
                    modelo(ps, buf, r, st, mm.getModel(mej("seguidor_sensor")), luz);
                    ps.popPose();
                }
            }
            case GENERADOR_PEDAL -> {
                if (be.tiene(MejoraEnergia.VOLANTE)) {
                    long t = be.getLevel().getGameTime();
                    if (st.getValue(EnergiaBlock.ACTIVO)) be.anguloVolante += (t - be.ultimoTickVolante + pt - be.ultimoPtVolante) * 14F;
                    be.ultimoTickVolante = t;
                    be.ultimoPtVolante = pt;
                    be.anguloVolante %= 360F;
                    ps.pushPose();
                    ps.translate(16 / 16F, -1 / 16F, 0);   // centro del volante en (24, 7) px
                    ps.translate(0.5, 0.5, 0);
                    ps.mulPose(Axis.ZP.rotationDegrees(-be.anguloVolante));
                    ps.translate(-0.5, -0.5, 0);
                    modelo(ps, buf, r, st, mm.getModel(mej("volante")), luz);
                    ps.popPose();
                }
            }
            case BANCO_BATERIAS -> {
                if (be.tiene(MejoraEnergia.REGULADOR)) {
                    ps.pushPose();
                    ps.translate(m == 1 ? 0 : 1 / 16F, 0, 0);   // pegado al costado oeste (x=1 en el básico, x=0 en el mejorado)
                    modelo(ps, buf, r, st, mm.getModel(mej("regulador")), luz);
                    ps.popPose();
                }
            }
            default -> {}
        }
        ps.popPose();
    }

    static void modelo(PoseStack ps, MultiBufferSource buf, ModelBlockRenderer r, BlockState st, BakedModel mod, int luz) {
        r.renderModel(ps.last(), buf.getBuffer(RenderType.cutout()), st, mod, 1, 1, 1, luz, OverlayTexture.NO_OVERLAY,
                ModelData.EMPTY, RenderType.cutout());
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
            event.registerBlockEntityRenderer(ModBlocks.ANEMOMETRO_BE.get(), AnemometroRenderer::new);   // 5.15.1
            event.registerBlockEntityRenderer(ModBlocks.GENERADOR_BE.get(), GeneradorRenderer::new);   // 5.15.2
            event.registerBlockEntityRenderer(ModBlocks.PRENSA_TORNILLO_BE.get(), PrensaRenderer::new);   // 5.15.3a
            event.registerBlockEntityRenderer(ModBlocks.RUEDA_HIDRAULICA_BE.get(), RuedaRenderer::new);   // 5.15.3b
            event.registerBlockEntityRenderer(ModBlocks.MOLINO_ACEITE_BE.get(), RuedaRenderer::new);
            event.registerBlockEntityRenderer(ModBlocks.PLANTA_BE.get(), PlantaRenderer::new);
            event.registerBlockEntityRenderer(ModBlocks.DEPOSITO_BE.get(), DepositoRenderer::new);   // 5.15.3c
            event.registerBlockEntityRenderer(ModBlocks.FUENTE_BE.get(), FuenteRenderer::new);   // 5.15.4
        }

        @SubscribeEvent
        public static void onModels(ModelEvent.RegisterAdditional event) {
            for (String nv : new String[]{"b", "m"})
                for (String parte : new String[]{"s1", "s2", "aspas"}) event.register(rl(nv, parte));
            // 5.15.1: mejoras y cabeza del anemómetro
            for (String n : new String[]{"seguidor_b", "seguidor_m", "seguidor_sensor", "aspas_fibra_b", "aspas_fibra_m", "freno_disco",
                    "freno_pinza", "volante", "regulador"}) event.register(mej(n));
            event.register(AnemometroRenderer.CAZOLETAS);
            for (String n : GeneradorRenderer.MODELOS) event.register(GeneradorRenderer.rl(n));   // 5.15.2
            event.register(PrensaRenderer.TORNILLO);   // 5.15.3a
            event.register(RuedaRenderer.RUEDA);   // 5.15.3b
            event.register(RuedaRenderer.ALTERNADOR);
            event.register(RuedaRenderer.CORREDERA);
            for (var m : new ResourceLocation[]{PlantaRenderer.POLEA, PlantaRenderer.AGITADOR, PlantaRenderer.AGITADOR_GIRO, PlantaRenderer.TANQUE,
                    PlantaRenderer.NIVEL}) event.register(m);
            event.register(DepositoRenderer.NIVEL);
            event.register(FuenteRenderer.HELICE);   // 5.15.4
            event.register(FuenteRenderer.VOLANTE);
            event.register(FuenteRenderer.VOLANTE_BIOGAS);   // 5.15.5
            event.register(CABLE_ROJO);
        }

        @SubscribeEvent
        public static void onSetup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> net.minecraft.client.gui.screens.MenuScreens.register(ModBlocks.GENERADOR_MENU.get(), GeneradorScreen::new));   // 5.15.2b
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
