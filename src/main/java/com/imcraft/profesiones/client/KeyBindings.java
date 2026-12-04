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

    @SubscribeEvent
    public static void onRegister(RegisterKeyMappingsEvent event) {
        event.register(OPEN_CHARACTER);
        event.register(HABILIDAD);
        event.register(MOCHILA);
        event.register(BEBER);
    }

    private KeyBindings() {}
}
