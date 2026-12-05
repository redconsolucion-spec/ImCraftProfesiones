package com.imcraft.profesiones.server;

import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.data.Temas;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 5.19.3: esmero al fabricar. Mayúsculas + clic en el resultado de una mesa gasta niveles de experiencia vanilla según la
 * dificultad del tema (1/2/3, ajuste {@code esmero_niveles}): no falla y la calidad sube un escalón. Solo se cobra si hay algo
 * que ganar (puede fallar o tiene calidad). Sin niveles suficientes se fabrica normal.
 *
 * <p>Con Mayúsculas + clic Minecraft llama {@code onCraftedBy} dos veces (el objeto real y una copia) y el evento de fabricar
 * llega con la copia, cuando el real ya está en el inventario: por eso la decisión se toma una sola vez por pieza
 * ({@code DECIDIDO}) y {@link Conocimiento} quita del inventario lo que salió mal ({@link #rapido}).
 */
public final class Esmero {

    /** Jugadores en medio de un Mayúsculas + clic en el resultado de una cuadrícula de fabricar. */
    private static final Set<UUID> CLIC = new HashSet<>();
    /** Ya se decidió esta pieza (hasta que llegue el evento de fabricar). */
    private static final Set<UUID> DECIDIDO = new HashSet<>();
    /** Esta pieza va con esmero. */
    private static final Set<UUID> ACTIVO = new HashSet<>();
    /** Ya se avisó en este clic que no alcanzan los niveles. */
    private static final Set<UUID> AVISADO = new HashSet<>();

    public static void clic(Player p, boolean empieza) {
        if (empieza) {
            CLIC.add(p.getUUID());
        } else {
            CLIC.remove(p.getUUID());
            AVISADO.remove(p.getUUID());
            DECIDIDO.remove(p.getUUID());
            ACTIVO.remove(p.getUUID());
        }
    }

    /** ¿Esta fabricación viene de Mayúsculas + clic (el objeto ya se movió al inventario)? */
    public static boolean rapido(Player p) {
        return CLIC.contains(p.getUUID());
    }

    /** Al fabricar, antes de la calidad (ItemFabricadoMixin). */
    public static void alFabricar(ItemStack st, ServerPlayer p) {
        UUID id = p.getUUID();
        if (!CLIC.contains(id) || !DECIDIDO.add(id)) return;
        ACTIVO.remove(id);
        KitConfig.Ajustes a = KitConfig.settings();
        if (!a.esmero_activo || !(p.containerMenu instanceof CraftingMenu cm)) return;
        List<ItemStack> grid = new ArrayList<>();
        for (int i = 1; i <= 9 && i < cm.slots.size(); i++) grid.add(cm.getSlot(i).getItem());
        if (!Conocimiento.esFabricar(grid, st)) return;
        boolean calidad = Rareza.aplica(st);
        if (Conocimiento.falla(p, st) <= 0 && !calidad) return;   // nada que ganar
        Temas.Tema t = Temas.tema(Temas.de(st));
        int dif = Math.max(1, Math.min(3, t.dificultad));
        int costo = a.esmero_niveles != null && a.esmero_niveles.size() >= dif ? a.esmero_niveles.get(dif - 1) : dif;
        if (!p.getAbilities().instabuild && p.experienceLevel < costo) {
            if (AVISADO.add(id))
                p.displayClientMessage(Component.literal("Para hacerlo con esmero te faltan niveles de experiencia (" + costo + ").")
                        .withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (!p.getAbilities().instabuild) p.giveExperienceLevels(-costo);
        ACTIVO.add(id);
        if (calidad) {
            int cal = CalidadEvents.calidad(st);
            if (cal < 0) cal = 2;
            st.getOrCreateTag().putInt(EnsambleRecipe.CALIDAD, Math.min(4, cal + 1));
        }
    }

    /** Lo pide Conocimiento al llegar el evento de fabricar: ¿esta pieza fue con esmero? Cierra la decisión de la pieza. */
    public static boolean consumir(Player p) {
        DECIDIDO.remove(p.getUUID());
        return ACTIVO.remove(p.getUUID());
    }

    public static void forget(Player p) {
        clic(p, false);
    }

    private Esmero() {}
}
