package com.imcraft.profesiones.client;

import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * 5.21.0: lo que «Mi personaje» lee de otros mods para la pestaña Salud, sin depender de ellos al compilar.
 * <ul>
 *   <li>First Aid New (verificado en 1.3.6+forge1.20.1): {@code CapabilityExtendedHealthSystem.INSTANCE} da el
 *       {@code AbstractPlayerDamageModel} con los campos {@code head, body, leftArm, rightArm, leftLeg, rightLeg,
 *       leftFoot, rightFoot}; cada parte trae {@code currentHealth} (float) y {@code getMaxHealth()}.</li>
 *   <li>Tough As Nails 9.2: {@code ThirstHelper.getThirst(p).getThirst()/getHydration()} y
 *       {@code TemperatureHelper.getTemperatureForPlayer(p)} (enum ICY, COLD, NEUTRAL, WARM, HOT).</li>
 * </ul>
 * Si algo no está o cambió, se devuelve null y la pantalla lo omite.
 */
public final class SaludVista {

    /** Partes en el orden en que se dibujan. */
    public static final String[] CAMPOS = {"head", "body", "leftArm", "rightArm", "leftLeg", "rightLeg", "leftFoot", "rightFoot"};
    public static final String[] NOMBRES = {"Cabeza", "Torso", "Brazo izquierdo", "Brazo derecho",
            "Pierna izquierda", "Pierna derecha", "Pie izquierdo", "Pie derecho"};

    private static boolean faProbado, faHay;
    private static Capability<?> faCap;
    private static Field[] faCampos;
    private static Field faVida;
    private static Method faMax;

    /** Vida de cada parte {actual, máxima} en el orden de {@link #CAMPOS}, o null sin First Aid. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static float[][] partes(Player p) {
        if (!faProbado) {
            faProbado = true;
            try {
                faCap = (Capability<?>) Class.forName("ichttt.mods.firstaid.api.CapabilityExtendedHealthSystem")
                        .getField("INSTANCE").get(null);
                Class<?> modelo = Class.forName("ichttt.mods.firstaid.api.damagesystem.AbstractPlayerDamageModel");
                Class<?> parte = Class.forName("ichttt.mods.firstaid.api.damagesystem.AbstractDamageablePart");
                faCampos = new Field[CAMPOS.length];
                for (int i = 0; i < CAMPOS.length; i++) faCampos[i] = campo(modelo, CAMPOS[i]);
                faVida = campo(parte, "currentHealth");
                faMax = parte.getMethod("getMaxHealth");
                faHay = faCap != null;
            } catch (Throwable ex) {
                faHay = false;
            }
        }
        if (!faHay || p == null) return null;
        try {
            Object m = p.getCapability((Capability) faCap).resolve().orElse(null);
            if (m == null) return null;
            float[][] out = new float[CAMPOS.length][2];
            for (int i = 0; i < CAMPOS.length; i++) {
                Object pt = faCampos[i].get(m);
                if (pt == null) return null;
                out[i][0] = faVida.getFloat(pt);
                out[i][1] = ((Number) faMax.invoke(pt)).floatValue();
            }
            return out;
        } catch (Throwable ex) {
            return null;
        }
    }

    private static boolean tanProbado, tanSed, tanTemp;
    private static Method tanGetThirst, tanThirst, tanHydration, tanGetTemp;

    private static void probarTan() {
        if (tanProbado) return;
        tanProbado = true;
        try {
            tanGetThirst = Class.forName("toughasnails.api.thirst.ThirstHelper").getMethod("getThirst", Player.class);
            Class<?> it = Class.forName("toughasnails.api.thirst.IThirst");
            tanThirst = it.getMethod("getThirst");
            tanHydration = it.getMethod("getHydration");
            tanSed = true;
        } catch (Throwable ex) {
            tanSed = false;
        }
        try {
            tanGetTemp = Class.forName("toughasnails.api.temperature.TemperatureHelper").getMethod("getTemperatureForPlayer", Player.class);
            tanTemp = true;
        } catch (Throwable ex) {
            tanTemp = false;
        }
    }

    /** {sed 0-20, hidratación} o null sin Tough As Nails. */
    public static float[] sed(Player p) {
        probarTan();
        if (!tanSed || p == null) return null;
        try {
            Object th = tanGetThirst.invoke(null, p);
            if (th == null) return null;
            return new float[]{((Number) tanThirst.invoke(th)).floatValue(), ((Number) tanHydration.invoke(th)).floatValue()};
        } catch (Throwable ex) {
            return null;
        }
    }

    /** Nivel de temperatura en español (0 helado … 4 calor) o -1 sin Tough As Nails. */
    public static int temperatura(Player p) {
        probarTan();
        if (!tanTemp || p == null) return -1;
        try {
            Object t = tanGetTemp.invoke(null, p);
            if (!(t instanceof Enum<?> e)) return -1;
            return switch (e.name()) {
                case "ICY" -> 0;
                case "COLD" -> 1;
                case "NEUTRAL" -> 2;
                case "WARM" -> 3;
                case "HOT" -> 4;
                default -> -1;
            };
        } catch (Throwable ex) {
            return -1;
        }
    }

    public static final String[] TEMPERATURAS = {"Congelándote", "Con frío", "Bien", "Con calor", "Acalorado"};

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

    private SaludVista() {}
}
