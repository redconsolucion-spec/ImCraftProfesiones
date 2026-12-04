package com.imcraft.profesiones.client.energia;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.block.generador.Casilla;
import com.imcraft.profesiones.block.generador.GeneradorBlock;
import com.imcraft.profesiones.block.generador.GeneradorBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * Generador armado (5.15.2): el bastidor va en el modelo del bloque; aquí se dibuja cada pieza puesta según su casilla y
 * nivel (modelos de tools/generador3d.py mod). Encendido, el motor y lo que va encima tiemblan un poco.
 */
public class GeneradorRenderer implements BlockEntityRenderer<GeneradorBlockEntity> {

    public static final String[] MODELOS = {"motor_vr", "motor_diesel", "turbo", "alternador", "alternador_reforzado", "radiador",
            "radiador_ventilador", "centralita", "centralita_transferencia", "tanque_extra", "toma_deposito", "filtro", "filtro_doble",
            "escape", "silenciador", "silenciador_residencial", "arranque", "carcasa"};

    public GeneradorRenderer(BlockEntityRendererProvider.Context ctx) {}

    public static ResourceLocation rl(String n) {
        return new ResourceLocation(ImcraftProfesiones.MODID, "block/generador/" + n);
    }

    /** Qué modelos van según lo puesto. Los del motor (tiemblan) primero; devuelve cuántos son del motor en [0]. */
    static List<String> piezas(GeneradorBlockEntity be, int[] delMotor) {
        List<String> l = new ArrayList<>();
        int m = be.nivel(Casilla.MOTOR);
        if (m == 1) l.add("motor_vr");
        if (m >= 2) l.add("motor_diesel");
        if (m >= 3) l.add("turbo");
        int f = be.nivel(Casilla.FILTRO);
        if (f >= 1) l.add(f >= 2 ? "filtro_doble" : "filtro");
        int e = be.nivel(Casilla.ESCAPE);
        if (e >= 1) l.add(e >= 2 ? "silenciador_residencial" : "silenciador");
        else if (m > 0) l.add("escape");
        delMotor[0] = l.size();
        int a = be.nivel(Casilla.ALTERNADOR);
        if (a >= 1) l.add(a >= 2 ? "alternador_reforzado" : "alternador");
        int r = be.nivel(Casilla.REFRIGERACION);
        if (r >= 1) l.add(r >= 2 ? "radiador_ventilador" : "radiador");
        int c = be.nivel(Casilla.CENTRALITA);
        if (c >= 1) l.add(c >= 2 ? "centralita_transferencia" : "centralita");
        int d = be.nivel(Casilla.DEPOSITO);
        if (d >= 1) l.add("tanque_extra");
        if (d >= 2) l.add("toma_deposito");
        if (be.nivel(Casilla.ARRANQUE) >= 1) l.add("arranque");
        if (be.nivel(Casilla.CARCASA) >= 1) l.add("carcasa");
        return l;
    }

    @Override
    public void render(GeneradorBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int luz, int overlay) {
        if (be.getLevel() == null) return;
        BlockState st = be.getBlockState();
        if (!(st.getBlock() instanceof GeneradorBlock) || st.getValue(GeneradorBlock.COLA)) return;
        var mm = Minecraft.getInstance().getModelManager();
        ModelBlockRenderer r = Minecraft.getInstance().getBlockRenderer().getModelRenderer();
        int[] dm = {0};
        List<String> l = piezas(be, dm);
        ps.pushPose();
        ps.translate(0.5, 0, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(-st.getValue(GeneradorBlock.FACING).toYRot()));
        ps.translate(-0.5, 0, -0.5);
        float t = be.getLevel().getGameTime() + pt;
        for (int i = 0; i < l.size(); i++) {
            boolean tiembla = be.encendido && i < dm[0];
            if (tiembla) {
                ps.pushPose();
                ps.translate(Math.sin(t * 2.7) * 0.004, Math.sin(t * 3.9) * 0.003, Math.cos(t * 3.1) * 0.003);
            }
            MolinoRenderer.modelo(ps, buf, r, st, mm.getModel(rl(l.get(i))), luz);
            if (tiembla) ps.popPose();
        }
        ps.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(GeneradorBlockEntity be) {
        return true;
    }
}
