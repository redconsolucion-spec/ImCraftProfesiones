package com.imcraft.profesiones.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.imcraft.profesiones.ImcraftProfesiones;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Dibuja los refuerzos sobre los autos de Vehicle Restored. Las piezas vienen de assets/imcraftprof/refuerzos_autos.json
 * (cuadros en coordenadas del modelo del auto, generados con tools/autos_vista/exportar.py) y se dibujan con el mismo
 * marco que la carrocería (lo llama VrRenderMixin).
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID, value = Dist.CLIENT)
public final class RefuerzosRender {

    private static final ResourceLocation BLANCO = new ResourceLocation(ImcraftProfesiones.MODID, "textures/misc/blanco.png");
    private static final Map<Integer, Map<String, String>> AUTOS = new ConcurrentHashMap<>();
    /** auto → pieza → cuadros (cada uno: 12 posiciones, 3 de normal, color). */
    private static Map<String, Map<String, float[][]>> GEOMETRIA;

    public static void recibir(int entidad, Map<String, String> piezas) {
        if (piezas.isEmpty()) AUTOS.remove(entidad);
        else AUTOS.put(entidad, piezas);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        AUTOS.clear();
    }

    private static Map<String, Map<String, float[][]>> geometria() {
        if (GEOMETRIA != null) return GEOMETRIA;
        Map<String, Map<String, float[][]>> out = new HashMap<>();
        try {
            var res = Minecraft.getInstance().getResourceManager()
                    .getResource(new ResourceLocation(ImcraftProfesiones.MODID, "refuerzos_autos.json"));
            if (res.isPresent()) {
                try (Reader r = new InputStreamReader(res.get().open(), StandardCharsets.UTF_8)) {
                    JsonObject root = JsonParser.parseReader(r).getAsJsonObject();
                    for (var auto : root.entrySet()) {
                        Map<String, float[][]> piezas = new HashMap<>();
                        for (var pz : auto.getValue().getAsJsonObject().entrySet()) {
                            JsonArray arr = pz.getValue().getAsJsonArray();
                            float[][] qs = new float[arr.size()][];
                            int i = 0;
                            for (JsonElement q : arr) {
                                JsonArray a = q.getAsJsonArray();
                                float[] f = new float[16];
                                for (int k = 0; k < 16; k++) f[k] = a.get(k).getAsFloat();
                                qs[i++] = f;
                            }
                            piezas.put(pz.getKey(), qs);
                        }
                        out.put(auto.getKey(), piezas);
                    }
                }
            }
        } catch (Exception ex) {
            ImcraftProfesiones.LOGGER.error("[ImCraft] No se pudieron leer los refuerzos de autos", ex);
        }
        GEOMETRIA = out;
        return out;
    }

    /** Lo llama el mixin justo antes de dibujar la carrocería (mismo marco que el modelo del auto). */
    public static void dibujar(Entity auto, PoseStack ps, MultiBufferSource buf, int luz) {
        Map<String, String> piezas = AUTOS.get(auto.getId());
        if (piezas == null || piezas.isEmpty()) return;
        ResourceLocation tipo = ForgeRegistries.ENTITY_TYPES.getKey(auto.getType());
        if (tipo == null) return;
        Map<String, float[][]> geo = geometria().get(tipo.getPath());
        if (geo == null) return;
        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(BLANCO));
        ps.pushPose();
        ps.translate(-0.5, -0.5, -0.5);
        ps.scale(1 / 16F, 1 / 16F, 1 / 16F);
        Matrix4f m = ps.last().pose();
        Matrix3f n = ps.last().normal();
        for (String id : piezas.values()) {
            float[][] qs = geo.get(id);
            if (qs == null) continue;
            for (float[] q : qs) {
                int rgb = (int) q[15];
                int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
                for (int v = 0; v < 4; v++) {
                    vc.vertex(m, q[v * 3], q[v * 3 + 1], q[v * 3 + 2]).color(r, g, b, 255).uv(0.5F, 0.5F)
                            .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(luz).normal(n, q[12], q[13], q[14]).endVertex();
                }
            }
        }
        ps.popPose();
    }

    private RefuerzosRender() {}
}
