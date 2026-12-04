package com.imcraft.profesiones.client.almacen;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.almacen.TuboBlock;
import com.imcraft.profesiones.almacen.TuboTipo;
import com.imcraft.profesiones.network.ViajePacket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * 5.16.1: lo que viaja por los tubos. Se dibuja solo dentro de los tubos de vidrio (en el esmerilado, como sombra
 * oscura; en el muy sucio, nada). Se dibuja antes que lo translúcido para que el vidrio quede encima.
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID, value = Dist.CLIENT)
public final class ViajesCliente {

    private record Viaje(List<BlockPos> camino, ItemStack st, long inicio, int ticks) {}

    private static final List<Viaje> VIAJES = new ArrayList<>();

    public static void llego(ViajePacket v) {
        var l = Minecraft.getInstance().level;
        if (l == null || v.camino.size() < 2) return;
        if (VIAJES.size() > 64) VIAJES.remove(0);
        VIAJES.add(new Viaje(v.camino, v.st, l.getGameTime(), Math.max(1, v.ticks)));
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS || VIAJES.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        var l = mc.level;
        if (l == null) {
            VIAJES.clear();
            return;
        }
        float ahora = l.getGameTime() + e.getPartialTick();
        Vec3 cam = e.getCamera().getPosition();
        PoseStack ps = e.getPoseStack();
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        for (Iterator<Viaje> it = VIAJES.iterator(); it.hasNext(); ) {
            Viaje v = it.next();
            float t = (ahora - v.inicio) / v.ticks;
            if (t >= 1) {
                it.remove();
                continue;
            }
            if (t < 0) continue;
            int n = v.camino.size() - 1;
            float f = t * n;
            int i = Math.min(n - 1, (int) f);
            float k = f - i;
            BlockPos a = v.camino.get(i), b = v.camino.get(i + 1);
            BlockPos aqui = k < 0.5F ? a : b;
            BlockState st = l.getBlockState(aqui);
            if (!(st.getBlock() instanceof TuboBlock tb) || !tb.tipo.vidrio() || st.getValue(TuboBlock.SUCIO) >= 2) continue;
            double x = a.getX() + (b.getX() - a.getX()) * k + 0.5, y = a.getY() + (b.getY() - a.getY()) * k + 0.5,
                    z = a.getZ() + (b.getZ() - a.getZ()) * k + 0.5;
            if (cam.distanceToSqr(x, y, z) > 64 * 64) continue;
            boolean sombra = tb.tipo == TuboTipo.ESMERILADO || st.getValue(TuboBlock.SUCIO) == 1;
            int luz = sombra ? 0 : LevelRenderer.getLightColor(l, aqui);
            ps.pushPose();
            ps.translate(x - cam.x, y - cam.y, z - cam.z);
            ps.mulPose(Axis.YP.rotationDegrees((ahora * 6) % 360));
            ps.scale(0.28F, 0.28F, 0.28F);
            mc.getItemRenderer().renderStatic(v.st, ItemDisplayContext.FIXED, luz, OverlayTexture.NO_OVERLAY, ps, buf, l, 0);
            ps.popPose();
        }
        buf.endBatch();
    }

    private ViajesCliente() {}
}
