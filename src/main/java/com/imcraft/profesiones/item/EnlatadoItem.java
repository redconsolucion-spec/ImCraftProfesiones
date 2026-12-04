package com.imcraft.profesiones.item;

import com.imcraft.profesiones.server.Comida;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 5.8: frasco o lata con comida adentro (no se echa a perder mientras esté cerrado).
 * <p>
 * NBT {@code imcraft_lata}: {@code cont} = la comida (ItemStack guardado; su edad va congelada en {@code fz} de {@code imcraft_com}),
 * {@code e} = estado ({@link #BUENA}, {@link #ABOLLADA}, {@link #ABOMBADA}, {@link #OXIDADA}), {@code bo} = botulismo (oculto),
 * {@code rv} = cuándo se nota (abombada o tapa botada; 0 = nunca), {@code t} = cuándo se selló (0 = falta), {@code ud} = última revisión diaria.
 * Sin {@code cont} es una lata del botín: se llena al azar la primera vez que se revisa.
 */
public class EnlatadoItem extends Item {

    public static final String TAG = "imcraft_lata";
    public static final byte BUENA = 0, ABOLLADA = 1, ABOMBADA = 2, OXIDADA = 3;

    public final boolean lata;

    public EnlatadoItem(boolean lata, Properties props) {
        super(props);
        this.lata = lata;
    }

    public static CompoundTag datos(ItemStack st) {
        return st.getTagElement(TAG);
    }

    public static byte estado(ItemStack st) {
        CompoundTag t = datos(st);
        return t == null ? BUENA : t.getByte("e");
    }

    /** 5.11: grupos con etiqueta propia (orden = valor de la propiedad imcraftprof:grupo_lata); «dulce» usa la de pan. */
    public static final java.util.List<String> GRUPOS = java.util.List.of("carne", "pescado", "guiso", "fruta", "verdura", "pan", "otro");
    private static final java.util.Map<net.minecraft.world.item.Item, Integer> GRUPO_CACHE = new java.util.concurrent.ConcurrentHashMap<>();

    /** Índice del grupo de lo que trae (6 = otro, también si no trae nada). */
    public static int grupo(ItemStack st) {
        ItemStack c = contenido(st);
        if (c.isEmpty()) return GRUPOS.size() - 1;
        return GRUPO_CACHE.computeIfAbsent(c.getItem(), it -> {
            String g = com.imcraft.profesiones.server.Comida.grupoBasico(c);
            int i = GRUPOS.indexOf("dulce".equals(g) ? "pan" : g);
            return i < 0 ? GRUPOS.size() - 1 : i;
        });
    }

    /** La comida de adentro (vacía si es del botín y aún no se llena). */
    public static ItemStack contenido(ItemStack st) {
        CompoundTag t = datos(st);
        return t == null || !t.contains("cont") ? ItemStack.EMPTY : ItemStack.of(t.getCompound("cont"));
    }

    @Override
    public Component getName(ItemStack st) {
        ItemStack c = contenido(st);
        if (c.isEmpty()) return Component.translatable(getDescriptionId(st));
        return Component.translatable(getDescriptionId(st) + ".de", c.getHoverName());
    }

    @Override
    public void appendHoverText(ItemStack st, @Nullable Level level, List<Component> out, TooltipFlag flag) {
        ItemStack c = contenido(st);
        if (!c.isEmpty()) {
            out.add(Component.literal("Contiene: " + c.getCount() + " × ").append(c.getHoverName()).withStyle(ChatFormatting.GRAY));
            if (level != null) Comida.descripcion(c, out, level.getGameTime());
        }
        CompoundTag d = datos(st);
        if (d != null && d.getBoolean("sb")) out.add(Component.literal("Sellada sin baño María").withStyle(ChatFormatting.GOLD));
        switch (estado(st)) {
            case ABOLLADA -> out.add(Component.literal("Abollada").withStyle(ChatFormatting.GOLD));
            case OXIDADA -> out.add(Component.literal("Oxidada").withStyle(ChatFormatting.GOLD));
            case ABOMBADA -> out.add(Component.literal(lata ? "Abombada: algo creció adentro." : "Tapa botada: algo creció adentro.")
                    .withStyle(ChatFormatting.DARK_RED));
            default -> {}
        }
        out.add(Component.literal(lata ? "Se abre con abrelatas o cuchillo." : "Se abre a mano; el frasco se vuelve a usar.")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
