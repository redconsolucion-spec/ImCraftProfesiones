package com.imcraft.profesiones.server;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.Capability;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/**
 * 5.21.1: vendar una parte del cuerpo desde «Mi personaje», sin depender de First Aid al compilar.
 * Hace lo mismo que el servidor de First Aid New 1.3.6 al recibir {@code MessageApplyHealingItem} (verificado con
 * {@code inspect_mods.yml}): {@code ItemHealing.createNewHealer(copia de 1)} → {@code parte.activeHealer}, gasta uno y
 * sincroniza ({@code CommonUtils.syncDamageModel}). La diferencia: la venda puede estar en cualquier lugar del inventario.
 */
public final class FirstAidCompat {

    /** Mismo orden que la silueta de la pantalla ({@code client/SaludVista.CAMPOS}). */
    public static final String[] CAMPOS = {"head", "body", "leftArm", "rightArm", "leftLeg", "rightLeg", "leftFoot", "rightFoot"};
    public static final String[] NOMBRES = {"la cabeza", "el torso", "el brazo izquierdo", "el brazo derecho",
            "la pierna izquierda", "la pierna derecha", "el pie izquierdo", "el pie derecho"};

    private static boolean probado, hay;
    private static Capability<?> cap;
    private static Class<?> itemHealing;
    private static Field[] campos;
    private static Field vida, curador;
    private static Method max, crear, sincronizar;

    public static boolean hay() {
        if (probado) return hay;
        probado = true;
        try {
            cap = (Capability<?>) Class.forName("ichttt.mods.firstaid.api.CapabilityExtendedHealthSystem").getField("INSTANCE").get(null);
            Class<?> modelo = Class.forName("ichttt.mods.firstaid.api.damagesystem.AbstractPlayerDamageModel");
            Class<?> parte = Class.forName("ichttt.mods.firstaid.api.damagesystem.AbstractDamageablePart");
            itemHealing = Class.forName("ichttt.mods.firstaid.api.healing.ItemHealing");
            campos = new Field[CAMPOS.length];
            for (int i = 0; i < CAMPOS.length; i++) campos[i] = campo(modelo, CAMPOS[i]);
            vida = campo(parte, "currentHealth");
            curador = campo(parte, "activeHealer");
            max = parte.getMethod("getMaxHealth");
            for (Method m : itemHealing.getMethods()) {
                if (m.getName().equals("createNewHealer") && m.getParameterCount() == 1 && m.getParameterTypes()[0] == ItemStack.class) crear = m;
            }
            try {
                for (Method m : Class.forName("ichttt.mods.firstaid.common.util.CommonUtils").getMethods()) {
                    if (m.getName().equals("syncDamageModel") && Modifier.isStatic(m.getModifiers()) && m.getParameterCount() == 1
                            && m.getParameterTypes()[0].isAssignableFrom(ServerPlayer.class)) sincronizar = m;
                }
            } catch (Throwable ignored) {
            }
            hay = cap != null && crear != null;
        } catch (Throwable ex) {
            com.imcraft.profesiones.ImcraftProfesiones.LOGGER.warn("[ImCraft] First Aid no se pudo enlazar para vendar desde «Mi personaje»: {}", ex.toString());
            hay = false;
        }
        return hay;
    }

    /** Lo que cura ahora esa parte (nombre del objeto), o null si nada. Sirve también en el cliente (el modelo se sincroniza). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static String curando(Player p, int i) {
        if (!hay() || i < 0 || i >= CAMPOS.length) return null;
        try {
            Object modelo = p.getCapability((Capability) cap).resolve().orElse(null);
            Object parte = modelo == null ? null : campos[i].get(modelo);
            Object h = parte == null ? null : curador.get(parte);
            if (h == null) return null;
            try {
                Object st = campo(h.getClass(), "stack").get(h);
                if (st instanceof ItemStack s && !s.isEmpty()) return s.getHoverName().getString();
            } catch (Throwable ignored) {
            }
            return "una venda";
        } catch (Throwable ex) {
            return null;
        }
    }

    /** 5.22.0: vida actual de las 8 partes (orden de {@link #CAMPOS}), o null sin First Aid. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static float[] vidas(Player p) {
        if (!hay()) return null;
        try {
            Object modelo = p.getCapability((Capability) cap).resolve().orElse(null);
            if (modelo == null) return null;
            float[] out = new float[CAMPOS.length];
            for (int i = 0; i < CAMPOS.length; i++) {
                Object parte = campos[i].get(modelo);
                if (parte == null) return null;
                out[i] = vida.getFloat(parte);
            }
            return out;
        } catch (Throwable ex) {
            return null;
        }
    }

    public static boolean esVenda(ItemStack st) {
        return hay() && !st.isEmpty() && itemHealing.isInstance(st.getItem());
    }

    /** La venda o curita a usar: la de la mano, la de la otra mano o la primera del inventario. */
    private static ItemStack buscar(Player p) {
        if (esVenda(p.getMainHandItem())) return p.getMainHandItem();
        if (esVenda(p.getOffhandItem())) return p.getOffhandItem();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack st = p.getInventory().getItem(i);
            if (esVenda(st)) return st;
        }
        return ItemStack.EMPTY;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void vendar(ServerPlayer p, int i) {
        if (i < 0 || i >= CAMPOS.length) return;
        if (!hay()) {
            aviso(p, "No se puede vendar desde aquí: usa la venda con clic derecho.", ChatFormatting.YELLOW);
            return;
        }
        try {
            Object modelo = p.getCapability((Capability) cap).resolve().orElse(null);
            if (modelo == null) return;
            Object parte = campos[i].get(modelo);
            if (parte == null) return;
            if (curador.get(parte) != null) {
                aviso(p, "Ya tienes una venda puesta en " + NOMBRES[i] + ".", ChatFormatting.YELLOW);
                return;
            }
            float actual = vida.getFloat(parte), tope = ((Number) max.invoke(parte)).floatValue();
            if (actual >= tope) {
                aviso(p, "No tienes nada en " + NOMBRES[i] + ".", ChatFormatting.YELLOW);
                return;
            }
            ItemStack st = buscar(p);
            if (st.isEmpty()) {
                aviso(p, "No traes vendas ni curitas.", ChatFormatting.YELLOW);
                return;
            }
            ItemStack uno = st.copy();
            uno.setCount(1);
            Object healer = crear.invoke(st.getItem(), uno);
            if (healer == null) {
                aviso(p, "Eso no sirve para " + NOMBRES[i] + ".", ChatFormatting.YELLOW);
                return;
            }
            curador.set(parte, healer);
            String nombre = st.getHoverName().getString();
            if (!p.getAbilities().instabuild) st.shrink(1);
            if (sincronizar != null) sincronizar.invoke(null, p);
            p.level().playSound(null, p.blockPosition(), SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, 0.8F, 1.0F);
            SkillData.addXp(p, "primeros_auxilios", 5);
            aviso(p, "Te pusiste " + nombre.toLowerCase() + " en " + NOMBRES[i] + ".", ChatFormatting.GREEN);
        } catch (Throwable ex) {
            com.imcraft.profesiones.ImcraftProfesiones.LOGGER.warn("[ImCraft] No se pudo vendar con First Aid: {}", ex.toString());
            aviso(p, "No se pudo vendar desde aquí: usa la venda con clic derecho.", ChatFormatting.YELLOW);
        }
    }

    private static void aviso(ServerPlayer p, String txt, ChatFormatting c) {
        p.displayClientMessage(Component.literal(txt).withStyle(c), true);
    }

    private static Field campo(Class<?> c, String nombre) throws NoSuchFieldException {
        for (Class<?> k = c; k != null; k = k.getSuperclass()) {
            try {
                Field f = k.getDeclaredField(nombre);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) {
            }
        }
        throw new NoSuchFieldException(nombre);
    }

    private FirstAidCompat() {}
}
