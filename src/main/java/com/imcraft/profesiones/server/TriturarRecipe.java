package com.imcraft.profesiones.server;

import com.imcraft.profesiones.block.ModBlocks;
import com.imcraft.profesiones.item.ModItems;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

/** 5.5: triturar roca salina con un pico (o el martillo de Vehicle Restored): pobre 1, media 2, rica 4 de roca molida. */
public class TriturarRecipe extends CustomRecipe {

    public TriturarRecipe(ResourceLocation id, CraftingBookCategory cat) {
        super(id, cat);
    }

    private static boolean esHerramienta(ItemStack st) {
        if (st.getItem() instanceof PickaxeItem) return true;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(st.getItem());
        return id != null && id.toString().equals("vehicle_restored:hammer");
    }

    /** 5.10: un hueso a golpes da 1 de polvo de hueso (en el molino da 3). */
    private static boolean hueso(ItemStack st) {
        return st.is(net.minecraft.world.item.Items.BONE);
    }

    private static int rinde(ItemStack st) {
        if (hueso(st)) return 1;
        if (st.is(ModBlocks.ROCA_SALINA_RICA.get().asItem())) return 4;
        if (st.is(ModBlocks.ROCA_SALINA_MEDIA.get().asItem())) return 2;
        if (st.is(ModBlocks.ROCA_SALINA_POBRE.get().asItem())) return 1;
        return 0;
    }

    @Override
    public boolean matches(CraftingContainer inv, Level level) {
        int rocas = 0, herr = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.isEmpty()) continue;
            if (rinde(st) > 0) rocas++;
            else if (esHerramienta(st)) herr++;
            else return false;
        }
        return rocas == 1 && herr == 1;
    }

    @Override
    public ItemStack assemble(CraftingContainer inv, RegistryAccess access) {
        for (int i = 0; i < inv.getContainerSize(); i++) {
            int n = rinde(inv.getItem(i));
            if (n > 0 && hueso(inv.getItem(i))) return new ItemStack(net.minecraft.world.item.Items.BONE_MEAL, 1);
            if (n > 0) return new ItemStack(ModItems.ROCA_SALINA_MOLIDA.get(), n);
        }
        return ItemStack.EMPTY;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer inv) {
        NonNullList<ItemStack> r = NonNullList.withSize(inv.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < r.size(); i++) {
            ItemStack st = inv.getItem(i);
            if (esHerramienta(st)) {
                ItemStack h = st.copyWithCount(1);
                if (h.isDamageableItem()) {
                    h.setDamageValue(h.getDamageValue() + 2);
                    if (h.getDamageValue() >= h.getMaxDamage()) h = ItemStack.EMPTY;
                }
                r.set(i, h);
            }
        }
        return r;
    }

    @Override
    public boolean canCraftInDimensions(int w, int h) {
        return w * h >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return EnsambleRecipe.TRITURAR.get();
    }
}
