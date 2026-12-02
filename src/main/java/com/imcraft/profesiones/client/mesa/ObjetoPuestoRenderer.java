package com.imcraft.profesiones.client.mesa;

import com.imcraft.profesiones.block.Colocables;
import com.imcraft.profesiones.block.ObjetoPuestoBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;

/**
 * Dibuja los objetos puestos con su modelo 3D de ítem, sin las transformaciones de inventario (modelo en espacio de bloque).
 * Los grandes van asentados con el frente (-z del modelo) hacia quien los puso; los de pila van uno encima de otro
 * y, si están modelados de pie (libros, revistas, VHS), se acuestan con la portada hacia arriba.
 */
public class ObjetoPuestoRenderer implements BlockEntityRenderer<ObjetoPuestoBlockEntity> {

    public ObjetoPuestoRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(ObjetoPuestoBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int luz, int overlay) {
        if (be.objetos.isEmpty() || be.getLevel() == null) return;
        float y = 0;
        int semilla = (int) be.getBlockPos().asLong();
        for (ObjetoPuestoBlockEntity.Puesto o : be.objetos) {
            Colocables.Spec s = Colocables.de(o.item());
            if (s == null) continue;
            float e = s.escala();
            if (s.tipo() == Colocables.Tipo.MONTON) {   // modelo aparte según el tamaño, en espacio de bloque
                BakedModel m = Minecraft.getInstance().getModelManager().getModel(Colocables.modeloMonton(o.item()));
                ps.pushPose();
                ps.translate(0.5, y, 0.5);
                ps.mulPose(Axis.YP.rotationDegrees(-o.giro()));
                ps.translate(0, 0.5, 0);
                Minecraft.getInstance().getItemRenderer().render(o.item(), ItemDisplayContext.NONE, false, ps, buf, luz, overlay, m);
                ps.popPose();
                continue;
            }
            ps.pushPose();
            ps.translate(0.5, y, 0.5);
            if (s.acostar()) {
                ps.mulPose(Axis.YP.rotationDegrees(-o.giro()));
                ps.translate(0, e * (8F - s.base()) / 16F, 0);
                ps.mulPose(Axis.XP.rotationDegrees(-90));
            } else {
                ps.mulPose(Axis.YP.rotationDegrees(180F - o.giro()));
                ps.translate(0, e * 0.5F - s.base() * e / 16F, 0);
            }
            ps.scale(e, e, e);
            Minecraft.getInstance().getItemRenderer().renderStatic(o.item(), ItemDisplayContext.NONE, luz, overlay, ps, buf,
                    be.getLevel(), semilla++);
            ps.popPose();
            y += s.alto();
        }
    }
}
