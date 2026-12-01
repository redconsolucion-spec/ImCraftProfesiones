package com.imcraft.profesiones.client.proteccion;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.data.Proteccion;
import com.imcraft.profesiones.item.ModItems;
import com.imcraft.profesiones.item.ProteccionItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
import top.theillusivec4.curios.api.client.ICurioRenderer;

/**
 * Dibuja el equipo de protección sobre el jugador. Cada pieza tiene un modelo por parte del cuerpo
 * (models/item/proteccion/&lt;id&gt;_cabeza, _cuerpo, _brazo), hecho con cubos en las coordenadas de esa parte.
 */
public final class ProteccionRenderer implements ICurioRenderer {

    public static ResourceLocation modelo(String id, String parte) {
        return new ResourceLocation(ImcraftProfesiones.MODID, "item/proteccion/" + id + "_" + parte);
    }

    @Override
    public <T extends LivingEntity, M extends EntityModel<T>> void render(ItemStack stack, SlotContext slotContext, PoseStack pose,
            RenderLayerParent<T, M> parent, MultiBufferSource buffers, int light, float limbSwing, float limbSwingAmount,
            float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        if (!(stack.getItem() instanceof ProteccionItem item)) return;
        if (!(parent.getModel() instanceof HumanoidModel<?> model)) return;
        Proteccion.Pieza p = item.pieza;
        for (String parte : p.partes()) {
            switch (parte) {
                case "cabeza" -> dibujar(stack, model.head, modelo(p.id(), "cabeza"), 0, pose, buffers, light);
                case "cuerpo" -> dibujar(stack, model.body, modelo(p.id(), "cuerpo"), 0, pose, buffers, light);
                case "brazo" -> dibujar(stack, model.rightArm, modelo(p.id(), "brazo"), 0, pose, buffers, light);
                case "brazos" -> {
                    dibujar(stack, model.rightArm, modelo(p.id(), "brazo"), 0, pose, buffers, light);
                    // El brazo izquierdo tiene su cubo 2 píxeles más a la derecha que el derecho
                    dibujar(stack, model.leftArm, modelo(p.id(), "brazo"), 2, pose, buffers, light);
                }
                default -> {
                }
            }
        }
    }

    private static void dibujar(ItemStack stack, ModelPart part, ResourceLocation loc, float dx, PoseStack pose,
                                MultiBufferSource buffers, int light) {
        if (!part.visible) return;
        Minecraft mc = Minecraft.getInstance();
        BakedModel baked = mc.getModelManager().getModel(loc);
        if (baked == null || baked == mc.getModelManager().getMissingModel()) return;
        pose.pushPose();
        part.translateAndRotate(pose);
        if (dx != 0) pose.translate(dx / 16F, 0, 0);
        // El modelo está guardado con x e y volteadas (ver tools/proteccion_vista/modelos.py)
        pose.scale(-1F, -1F, 1F);
        mc.getItemRenderer().render(stack, ItemDisplayContext.NONE, false, pose, buffers, light, OverlayTexture.NO_OVERLAY, baked);
        pose.popPose();
    }

    // ------------------------------------------------------------ registro

    @Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Registro {

        @SubscribeEvent
        public static void onSetup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> ModItems.PROTECCION.values().forEach(item ->
                    CuriosRendererRegistry.register(item.get(), ProteccionRenderer::new)));
        }

        @SubscribeEvent
        public static void onModels(ModelEvent.RegisterAdditional event) {
            for (Proteccion.Pieza p : Proteccion.PIEZAS) {
                for (String parte : p.partes()) {
                    event.register(modelo(p.id(), parte.equals("brazos") ? "brazo" : parte));
                }
            }
        }

        private Registro() {}
    }
}
