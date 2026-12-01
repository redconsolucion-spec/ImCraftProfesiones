package com.imcraft.profesiones.server;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;

/** Acceso a los vehículos de Vehicle Restored sin depender del mod al compilar (por reflexión). */
public final class Autos {

    private static boolean listo = false;
    @Nullable private static Class<?> VEHICULO;
    @Nullable private static Method GET_HEALTH, SET_HEALTH, GET_MAX_HEALTH;
    @Nullable private static Class<?> MOTORIZADO;
    @Nullable private static Method GET_FUEL, SET_FUEL;

    private static void preparar() {
        if (listo) return;
        listo = true;
        try {
            VEHICULO = Class.forName("com.mrcrayfish.vehicle.entity.VehicleEntity");
            GET_HEALTH = VEHICULO.getMethod("getHealth");
            SET_HEALTH = VEHICULO.getMethod("setHealth", float.class);
            GET_MAX_HEALTH = VEHICULO.getMethod("getMaxHealth");
            MOTORIZADO = Class.forName("com.mrcrayfish.vehicle.entity.PoweredVehicleEntity");
            GET_FUEL = MOTORIZADO.getMethod("getCurrentFuel");
            SET_FUEL = MOTORIZADO.getMethod("setCurrentFuel", float.class);
        } catch (Throwable t) {
            VEHICULO = null;
        }
    }

    public static boolean es(@Nullable Entity e) {
        preparar();
        return e != null && VEHICULO != null && VEHICULO.isInstance(e);
    }

    /** "sports_car", "mini_bus"... o "" si no es de Vehicle Restored. */
    public static String tipo(Entity e) {
        ResourceLocation rl = ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
        return rl != null && rl.getNamespace().equals("vehicle_restored") ? rl.getPath() : "";
    }

    public static float vida(Entity e) {
        try {
            return GET_HEALTH == null ? 0 : (float) GET_HEALTH.invoke(e);
        } catch (Throwable t) {
            return 0;
        }
    }

    public static float vidaMax(Entity e) {
        try {
            return GET_MAX_HEALTH == null ? 0 : (float) GET_MAX_HEALTH.invoke(e);
        } catch (Throwable t) {
            return 0;
        }
    }

    /** Gasolina que trae (mB), o -1 si no usa. */
    public static float gasolina(Entity e) {
        preparar();
        if (MOTORIZADO == null || !MOTORIZADO.isInstance(e) || GET_FUEL == null) return -1;
        try {
            return (float) GET_FUEL.invoke(e);
        } catch (Throwable t) {
            return -1;
        }
    }

    public static void ponerGasolina(Entity e, float mb) {
        try {
            if (SET_FUEL != null && MOTORIZADO != null && MOTORIZADO.isInstance(e)) SET_FUEL.invoke(e, Math.max(0, mb));
        } catch (Throwable ignored) {
        }
    }

    /** Le baja vida; si se acaba, el auto se destruye como cuando lo golpeas. */
    public static void danar(Entity e, float cuanto) {
        if (SET_HEALTH == null || cuanto <= 0) return;
        float v = vida(e) - cuanto;
        try {
            if (v > 0.5F) SET_HEALTH.invoke(e, v);
            else {
                SET_HEALTH.invoke(e, 0.5F);
                e.hurt(e.damageSources().explosion(null, null), 1000F);
                if (e.isAlive() && vida(e) <= 0.5F) e.discard();
            }
        } catch (Throwable ignored) {
        }
    }

    private Autos() {}
}
