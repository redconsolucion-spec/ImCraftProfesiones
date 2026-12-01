package com.imcraft.profesiones.server;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.imcraft.profesiones.item.PiezaItem;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Receta sin forma con CANTIDADES reales: "24 clavos + 6 tablones + 4 palos". Cada ingrediente suma lo que haya en
 * cualquier casilla; todo lo que pongas tiene que ser de la receta. Al fabricar se gasta exactamente la cantidad.
 * Ingrediente: {"item": id} o {"tag": id} o {"pieza": "placa", "metal": "acero"(opcional)}, y "count".
 */
public class CantidadesRecipe implements CraftingRecipe {

    public record Ing(@Nullable Item item, @Nullable TagKey<Item> tag, @Nullable String pieza, @Nullable String metal, int count) {
        boolean prueba(ItemStack st) {
            if (st.isEmpty()) return false;
            if (pieza != null) {
                if (!(st.getItem() instanceof PiezaItem pi) || !pi.forma.equals(pieza)) return false;
                return metal == null || metal.equals(PiezaItem.metal(st));
            }
            if (item != null) return st.is(item);
            return tag != null && st.is(tag);
        }
    }

    public static final RegistryObject<RecipeSerializer<CantidadesRecipe>> SERIALIZER =
            EnsambleRecipe.SERIALIZERS.register("con_cantidades", Serializer::new);

    private final ResourceLocation id;
    final List<Ing> ings;
    final ItemStack result;

    public CantidadesRecipe(ResourceLocation id, List<Ing> ings, ItemStack result) {
        this.id = id;
        this.ings = ings;
        this.result = result;
    }

    public List<Ing> ingredientes() {
        return ings;
    }

    /** Cuánto sacar de cada casilla, o null si no alcanza o sobra algo ajeno. Cada casilla ocupada da al menos 1. */
    @Nullable
    private int[] plan(CraftingContainer inv) {
        int n = inv.getContainerSize();
        int[] de = new int[n];
        int[] quita = new int[n];
        for (int i = 0; i < n; i++) {
            ItemStack st = inv.getItem(i);
            de[i] = -1;
            if (st.isEmpty()) continue;
            for (int k = 0; k < ings.size(); k++) if (ings.get(k).prueba(st)) { de[i] = k; break; }
            if (de[i] < 0) return null;
        }
        for (int k = 0; k < ings.size(); k++) {
            int falta = ings.get(k).count;
            // primero 1 de cada casilla de este ingrediente (el juego siempre quita 1)
            for (int i = 0; i < n; i++) if (de[i] == k) { quita[i] = 1; falta--; }
            if (falta < 0) return null; // demasiadas casillas para tan poco
            for (int i = 0; i < n && falta > 0; i++) {
                if (de[i] != k) continue;
                int mas = Math.min(falta, inv.getItem(i).getCount() - quita[i]);
                quita[i] += mas;
                falta -= mas;
            }
            if (falta > 0) return null;
        }
        return quita;
    }

    @Override
    public boolean matches(CraftingContainer inv, Level level) {
        return plan(inv) != null;
    }

    @Override
    public ItemStack assemble(CraftingContainer inv, RegistryAccess reg) {
        return result.copy();
    }

    /** El juego quita 1 de cada casilla después; aquí quitamos el resto. */
    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer inv) {
        NonNullList<ItemStack> out = NonNullList.withSize(inv.getContainerSize(), ItemStack.EMPTY);
        int[] q = plan(inv);
        if (q != null) for (int i = 0; i < q.length; i++) if (q[i] > 1) inv.getItem(i).shrink(q[i] - 1);
        return out;
    }

    @Override
    public boolean canCraftInDimensions(int w, int h) {
        return true;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess reg) {
        return result;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER.get();
    }

    @Override
    public CraftingBookCategory category() {
        return CraftingBookCategory.MISC;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    public static class Serializer implements RecipeSerializer<CantidadesRecipe> {
        @Override
        public CantidadesRecipe fromJson(ResourceLocation id, JsonObject json) {
            List<Ing> ings = new ArrayList<>();
            JsonArray arr = GsonHelper.getAsJsonArray(json, "ingredientes");
            for (JsonElement e : arr) {
                JsonObject o = e.getAsJsonObject();
                int c = GsonHelper.getAsInt(o, "count", 1);
                if (o.has("pieza")) ings.add(new Ing(null, null, o.get("pieza").getAsString(),
                        o.has("metal") ? o.get("metal").getAsString() : null, c));
                else if (o.has("tag")) ings.add(new Ing(null, TagKey.create(Registries.ITEM, new ResourceLocation(o.get("tag").getAsString())),
                        null, null, c));
                else ings.add(new Ing(ForgeRegistries.ITEMS.getValue(new ResourceLocation(o.get("item").getAsString())), null, null, null, c));
            }
            JsonObject r = GsonHelper.getAsJsonObject(json, "result");
            Item it = ForgeRegistries.ITEMS.getValue(new ResourceLocation(GsonHelper.getAsString(r, "item")));
            return new CantidadesRecipe(id, ings, new ItemStack(it, GsonHelper.getAsInt(r, "count", 1)));
        }

        @Override
        public CantidadesRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            int n = buf.readVarInt();
            List<Ing> ings = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                int tipo = buf.readByte();
                int c = buf.readVarInt();
                switch (tipo) {
                    case 0 -> ings.add(new Ing(ForgeRegistries.ITEMS.getValue(buf.readResourceLocation()), null, null, null, c));
                    case 1 -> ings.add(new Ing(null, TagKey.create(Registries.ITEM, buf.readResourceLocation()), null, null, c));
                    default -> {
                        String pz = buf.readUtf();
                        String m = buf.readUtf();
                        ings.add(new Ing(null, null, pz, m.isEmpty() ? null : m, c));
                    }
                }
            }
            return new CantidadesRecipe(id, ings, buf.readItem());
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, CantidadesRecipe r) {
            buf.writeVarInt(r.ings.size());
            for (Ing g : r.ings) {
                if (g.item() != null) {
                    buf.writeByte(0);
                    buf.writeVarInt(g.count());
                    buf.writeResourceLocation(ForgeRegistries.ITEMS.getKey(g.item()));
                } else if (g.tag() != null) {
                    buf.writeByte(1);
                    buf.writeVarInt(g.count());
                    buf.writeResourceLocation(g.tag().location());
                } else {
                    buf.writeByte(2);
                    buf.writeVarInt(g.count());
                    buf.writeUtf(g.pieza());
                    buf.writeUtf(g.metal() == null ? "" : g.metal());
                }
            }
            buf.writeItem(r.result);
        }
    }
}
