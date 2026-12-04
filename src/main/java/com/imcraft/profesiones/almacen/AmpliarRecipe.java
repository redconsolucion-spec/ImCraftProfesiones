package com.imcraft.profesiones.almacen;

import com.imcraft.profesiones.server.EnsambleRecipe;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Ampliar sin vaciar (5.14.1): un contenedor + el juego de ampliación del tamaño siguiente (nada más en la cuadrícula) =
 * el contenedor siguiente con TODO lo de adentro (se copia la etiqueta). Se hace en la mesa del tamaño nuevo y pide sus
 * niveles (lo revisa RecipeLock por el resultado). No falla: no es fabricar algo nuevo (Conocimiento lo salta).
 */
public class AmpliarRecipe extends CustomRecipe {

    public static final RegistryObject<RecipeSerializer<AmpliarRecipe>> SERIALIZER =
            EnsambleRecipe.SERIALIZERS.register("ampliar_almacen", () -> new SimpleCraftingRecipeSerializer<>(AmpliarRecipe::new));

    public AmpliarRecipe(ResourceLocation id, CraftingBookCategory cat) {
        super(id, cat);
    }

    /** El contenedor de la cuadrícula si es una ampliación válida; si no, null. */
    @Nullable
    public static ItemStack contenedor(List<ItemStack> grid) {
        ItemStack cont = ItemStack.EMPTY, juego = ItemStack.EMPTY;
        for (ItemStack st : grid) {
            if (st.isEmpty()) continue;
            if (st.getItem() instanceof AlmacenItem) {
                if (!cont.isEmpty()) return null;
                cont = st;
            } else {
                if (!juego.isEmpty()) return null;
                juego = st;
            }
        }
        if (cont.isEmpty() || juego.isEmpty()) return null;
        AlmacenRegistro.Tamano sig = ((AlmacenItem) cont.getItem()).tamano.siguiente();
        if (sig == null || !juego.is(AlmacenRegistro.JUEGOS.get(sig).get())) return null;
        return cont;
    }

    public static boolean es(List<ItemStack> grid) {
        return contenedor(grid) != null;
    }

    private static List<ItemStack> lista(CraftingContainer inv) {
        return inv.getItems();
    }

    @Override
    public boolean matches(CraftingContainer inv, Level lvl) {
        return contenedor(lista(inv)) != null;
    }

    @Override
    public ItemStack assemble(CraftingContainer inv, RegistryAccess ra) {
        ItemStack cont = contenedor(lista(inv));
        if (cont == null) return ItemStack.EMPTY;
        AlmacenRegistro.Tamano sig = ((AlmacenItem) cont.getItem()).tamano.siguiente();
        ItemStack out = new ItemStack(AlmacenRegistro.ITEMS.get(sig).get());
        if (cont.getTag() != null) out.setTag(cont.getTag().copy());
        CompoundTag a = AlmacenItem.datos(out);
        if (a != null) AlmacenBlockEntity.comoNuevo(a);   // 5.14.3: cuerpo nuevo = estado 100
        return out;
    }

    @Override
    public boolean canCraftInDimensions(int w, int h) {
        return w * h >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER.get();
    }
}
