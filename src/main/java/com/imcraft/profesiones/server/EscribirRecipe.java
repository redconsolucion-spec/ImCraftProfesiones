package com.imcraft.profesiones.server;

import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.data.Magazines;
import com.imcraft.profesiones.data.Skills;
import com.imcraft.profesiones.data.Temas;
import com.imcraft.profesiones.item.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * 5.19.3: escribir lo que sabes. Con nivel 6 (ajuste {@code escribir_nivel}) en la habilidad de un oficio:
 * <ul>
 *   <li>libro y pluma + una muestra (se devuelve) = librito DIY de la categoría de la muestra (cuesta 3 niveles de experiencia);</li>
 *   <li>libro y pluma + 2 papeles + una muestra (se devuelve) = revista del tema de la muestra (cuesta 5 niveles).</li>
 * </ul>
 * La muestra es algo de ese oficio (por ejemplo un gabinete para «Almacenes»). No falla; cobra al sacarlo.
 */
public class EscribirRecipe extends CustomRecipe {

    public EscribirRecipe(ResourceLocation id, CraftingBookCategory cat) {
        super(id, cat);
    }

    // ------------------------------------------------------------------ qué se escribe

    private record Plan(String tipo, String id, String habilidad, ItemStack salida, int muestra) {}

    @Nullable
    private static Plan plan(List<ItemStack> grid) {
        int libros = 0, papel = 0, muestra = -1;
        for (int i = 0; i < grid.size(); i++) {
            ItemStack s = grid.get(i);
            if (s.isEmpty()) continue;
            if (s.is(Items.WRITABLE_BOOK)) libros++;
            else if (s.is(Items.PAPER)) papel++;
            else if (muestra < 0) muestra = i;
            else return null;
        }
        if (libros != 1 || muestra < 0 || (papel != 0 && papel != 2)) return null;
        ItemStack m = grid.get(muestra);
        if (papel == 2) {
            String tema = Temas.de(m);
            RegistryObject<net.minecraft.world.item.Item> it = ModItems.MAGAZINES.get(tema);
            if (it == null || Magazines.get(tema) == null) return null;
            return new Plan("revista", tema, Temas.tema(tema).habilidad, new ItemStack(it.get()), muestra);
        }
        String cat = Temas.categoria(m);
        RegistryObject<net.minecraft.world.item.Item> it = cat.isEmpty() ? null : ModItems.DIY.get(cat);
        Temas.Categoria c = it == null ? null : Temas.cat(cat);
        if (c == null) return null;
        return new Plan("librito", cat, Temas.tema(c.tema).habilidad, new ItemStack(it.get()), muestra);
    }

    public static boolean es(List<ItemStack> grid) {
        return plan(grid) != null;
    }

    private static int costo(Plan pl) {
        KitConfig.Ajustes a = KitConfig.settings();
        return pl.tipo().equals("revista") ? a.escribir_revista_xp : a.escribir_librito_xp;
    }

    /** Qué falta para escribirlo (nivel del oficio y niveles de experiencia), o null. */
    @Nullable
    public static String falta(Player p, List<ItemStack> grid) {
        Plan pl = plan(grid);
        if (pl == null || p.getAbilities().instabuild) return null;
        int min = KitConfig.settings().escribir_nivel;
        if (pl.habilidad() == null || pl.habilidad().isEmpty()) return "esto no se aprende de un oficio.";
        int tiene = SkillData.level(p, pl.habilidad());
        if (tiene < min) {
            Skills.Skill s = Skills.get(pl.habilidad());
            return "para escribirlo necesitas " + (s != null ? s.name() : pl.habilidad()) + " " + min + " (tienes " + tiene + ").";
        }
        int c = costo(pl);
        if (p.experienceLevel < c) return "te faltan niveles de experiencia (" + c + ").";
        return null;
    }

    /** Al sacarlo: cobra los niveles. */
    public static void cobrar(ServerPlayer p, List<ItemStack> grid) {
        Plan pl = plan(grid);
        if (pl == null) return;
        if (!p.getAbilities().instabuild) p.giveExperienceLevels(-costo(pl));
        if (!pl.habilidad().isEmpty()) SkillData.addXp(p, pl.habilidad(), 5);
        p.displayClientMessage(Component.literal("Escribiste lo que sabes: " + pl.salida().getHoverName().getString() + ".")
                .withStyle(ChatFormatting.AQUA), true);
    }

    // ------------------------------------------------------------------ receta

    private static List<ItemStack> grid(CraftingContainer inv) {
        List<ItemStack> l = new ArrayList<>();
        for (int i = 0; i < inv.getContainerSize(); i++) l.add(inv.getItem(i));
        return l;
    }

    @Override
    public boolean matches(CraftingContainer inv, Level level) {
        return plan(grid(inv)) != null;
    }

    @Override
    public ItemStack assemble(CraftingContainer inv, RegistryAccess ra) {
        Plan pl = plan(grid(inv));
        return pl == null ? ItemStack.EMPTY : pl.salida().copy();
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer inv) {
        NonNullList<ItemStack> out = NonNullList.withSize(inv.getContainerSize(), ItemStack.EMPTY);
        Plan pl = plan(grid(inv));
        if (pl != null) out.set(pl.muestra(), inv.getItem(pl.muestra()).copyWithCount(1));   // la muestra se devuelve
        return out;
    }

    @Override
    public boolean canCraftInDimensions(int w, int h) {
        return w * h >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return EnsambleRecipe.ESCRIBIR.get();
    }
}
