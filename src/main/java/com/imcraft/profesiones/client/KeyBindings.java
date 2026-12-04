package com.imcraft.profesiones.client;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** Tecla para abrir "Mi personaje" (K por defecto, se cambia en Opciones > Controles). */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class KeyBindings {

    public static final KeyMapping OPEN_CHARACTER = new KeyMapping(
            "key.imcraftprof.character",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_K,
            "key.categories.imcraftprof");

    /** Habilidad del objeto en la mano (temperamentos; R por defecto). */
    public static final KeyMapping HABILIDAD = new KeyMapping(
            "key.imcraftprof.habilidad",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            "key.categories.imcraftprof");

    /** 5.13.1: abrir la mochila puesta (B) y beber de la de hidratación (N). */
    public static final KeyMapping MOCHILA = new KeyMapping(
            "key.imcraftprof.mochila",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_B,
            "key.categories.imcraftprof");
    public static final KeyMapping BEBER = new KeyMapping(
            "key.imcraftprof.beber",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_N,
            "key.categories.imcraftprof");

    /** 5.13.5: bolsa rápida (V), portaarma (H) y linterna del tirante (J). */
    public static final KeyMapping RAPIDO = new KeyMapping("key.imcraftprof.rapido", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.categories.imcraftprof");
    public static final KeyMapping PORTAARMA = new KeyMapping("key.imcraftprof.portaarma", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, "key.categories.imcraftprof");
    public static final KeyMapping LINTERNA = new KeyMapping("key.imcraftprof.linterna", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, "key.categories.imcraftprof");

    @SubscribeEvent
    public static void onRegister(RegisterKeyMappingsEvent event) {
        event.register(RAPIDO);
        event.register(PORTAARMA);
        event.register(LINTERNA);
        event.register(OPEN_CHARACTER);
        event.register(HABILIDAD);
        event.register(MOCHILA);
        event.register(BEBER);
    }

    private KeyBindings() {}
}
