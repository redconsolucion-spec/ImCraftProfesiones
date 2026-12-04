package com.imcraft.profesiones.client.mochila;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.mochila.MochilaItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioRenderer;

/** Dibuja la mochila puesta sobre la espalda (modelo item/mochila/&lt;id&gt;_puesta de tools/mochilas3d.py). */
public final class MochilaRenderer implements ICurioRenderer {

    /** Mejoras que se dibujan según el tamaño de cada mochila (tools/mochilas3d.py, LOCALES). */
    public static final java.util.List<String> LOCALES = java.util.List.of("bolsillos", "molle", "papeles", "termica", "impermeable",
            "fondo", "candado", "silencioso", "reflejantes", "portaarma", "mosquetones", "cantimplora", "doble_fondo");

    public static ResourceLocation modelo(String id, String parte) {
        return new ResourceLocation(ImcraftProfesiones.MODID, "item/mochila/" + id + "_" + parte);
    }

    @Override
    public <T extends LivingEntity, M extends EntityModel<T>> void render(ItemStack stack, SlotContext ctx, PoseStack pose,
            RenderLayerParent<T, M> parent, MultiBufferSource buffers, int light, float limbSwing, float limbSwingAmount,
            float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        if (!(stack.getItem() instanceof MochilaItem item)) return;
        if (!(parent.getModel() instanceof HumanoidModel<?> model) || !model.body.visible) return;
        Minecraft mc = Minecraft.getInstance();
        java.util.List<ResourceLocation> partes = new java.util.ArrayList<>();
        java.util.List<String> mej = MochilaItem.mejoras(stack);
        // 5.13.4: con funda de camuflaje se dibuja la versión camuflada
        partes.add(modelo(item.def.id(), mej.contains("camuflaje") && !item.def.id().equals("bolsa_trapos") ? "camo" : "puesta"));
        for (String k : LOCALES) if (mej.contains(k)) partes.add(modelo(item.def.id(), "m_" + k));
        if (mej.contains("rapido")) partes.add(new ResourceLocation(ImcraftProfesiones.MODID, "item/mochila/mej_rapido"));
        if (mej.contains("linterna")) partes.add(new ResourceLocation(ImcraftProfesiones.MODID, "item/mochila/mej_linterna"));
        // 5.13.2: mejoras de peso que se ven
        if (mej.contains("correas")) partes.add(new ResourceLocation(ImcraftProfesiones.MODID, "item/mochila/mej_correas"));
        if (mej.contains("cinturon")) partes.add(new ResourceLocation(ImcraftProfesiones.MODID, "item/mochila/mej_cinturon"));
        if (mej.contains("armazon") && !item.def.armazon()) partes.add(modelo(item.def.id(), "armazon"));
        pose.pushPose();
        model.body.translateAndRotate(pose);
        // el modelo está guardado con x e y volteadas (ver tools/mochilas3d.py, a_cuerpo)
        pose.scale(-1F, -1F, 1F);
        for (ResourceLocation loc : partes) {
            BakedModel baked = mc.getModelManager().getModel(loc);
            if (baked == null || baked == mc.getModelManager().getMissingModel()) continue;
            mc.getItemRenderer().render(stack, ItemDisplayContext.NONE, false, pose, buffers, light, OverlayTexture.NO_OVERLAY, baked);
        }
        pose.popPose();
    }
}
