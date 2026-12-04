package com.imcraft.profesiones.block.energia;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

/**
 * Mejoras visibles de las fuentes de energía (5.15.1). Se ponen con clic (intento de electrónica o mecánica), se quitan
 * con Shift + llave (te la devuelve) y se guardan como bits en {@link EnergiaBlockEntity#mejoras}. Se suman al kit.
 */
public enum MejoraEnergia {
    SEGUIDOR("seguidor_solar", EnergiaTipo.PANEL_SOLAR, "Seguidor solar", "electronica", "+25 % (sigue al sol)"),
    ASPAS("aspas_fibra", EnergiaTipo.MOLINO_VIENTO, "Aspas de fibra", "mecanica", "+20 % y más tope"),
    FRENO("freno_tormenta", EnergiaTipo.MOLINO_VIENTO, "Freno de tormenta", "mecanica", "frena solo en tormenta, no se rompe y sigue dando un poco"),
    VOLANTE("volante_inercia", EnergiaTipo.GENERADOR_PEDAL, "Volante de inercia", "mecanica", "+20 % pedaleando y 10 s más al dejar de pedalear"),
    REGULADOR("regulador_carga", EnergiaTipo.BANCO_BATERIAS, "Regulador de carga", "electronica", "sin autodescarga, se gasta la mitad y guarda 10 % de reserva");

    public final String item, nombre, habilidad, efecto;
    public final EnergiaTipo tipo;

    MejoraEnergia(String item, EnergiaTipo tipo, String nombre, String habilidad, String efecto) {
        this.item = item;
        this.tipo = tipo;
        this.nombre = nombre;
        this.habilidad = habilidad;
        this.efecto = efecto;
    }

    public int bit() {
        return 1 << ordinal();
    }

    @Nullable
    public static MejoraEnergia de(ItemStack st) {
        if (st.isEmpty()) return null;
        ResourceLocation rl = ForgeRegistries.ITEMS.getKey(st.getItem());
        if (rl == null || !rl.getNamespace().equals("imcraftprof")) return null;
        for (MejoraEnergia m : values()) if (m.item.equals(rl.getPath())) return m;
        return null;
    }
}
