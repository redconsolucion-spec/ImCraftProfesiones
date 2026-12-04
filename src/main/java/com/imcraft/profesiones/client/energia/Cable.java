package com.imcraft.profesiones.client.energia;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Cable o manguera colgando entre dos puntos (relativos al bloque que dibuja), en tramos de un modelo de 1 bloque a lo largo de z. */
final class Cable {

    private Cable() {}

    static void dibujar(PoseStack ps, MultiBufferSource buf, ModelBlockRenderer r, BlockState st, BakedModel mod, int luz, Vec3 a, Vec3 b) {
        double largo = a.distanceTo(b), caida = Math.min(1.2, largo * 0.08);
        int n = 10;
        Vec3 antes = a;
        for (int i = 1; i <= n; i++) {
            double t = i / (double) n;
            Vec3 p = a.lerp(b, t).add(0, -caida * 4 * t * (1 - t), 0);
            Vec3 d = p.subtract(antes);
            double l = d.length();
            if (l > 1e-4) {
                ps.pushPose();
                ps.translate(antes.x, antes.y, antes.z);
                ps.mulPose(Axis.YP.rotation((float) Math.atan2(d.x, d.z)));
                ps.mulPose(Axis.XP.rotation((float) Math.asin(-d.y / l)));
                ps.scale(1, 1, (float) l);
                ps.translate(-0.5, -0.5, 0);
                MolinoRenderer.modelo(ps, buf, r, st, mod, luz);
                ps.popPose();
            }
            antes = p;
        }
    }
}
