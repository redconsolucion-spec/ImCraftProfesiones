package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.data.Fragua;
import com.imcraft.profesiones.item.PiezaItem;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Yunque de la fragua:
 *  - Ensamble: una pieza fría + 1 o 2 palos (+ cuero, hilo o trapo para amarrar) = herramienta del metal de la pieza.
 *  - Armadura: placas del mismo metal (5 casco, 8 peto, 7 pantalón, 4 botas).
 *  - Incrustar: herramienta o armadura de hierro + diamantes = la de diamante (conserva la calidad).
 * La calidad (0-4) queda en el NBT "imcraft_calidad" y cambia daño, armadura y durabilidad.
 */
public class EnsambleRecipe extends CustomRecipe {

    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, ImcraftProfesiones.MODID);
    public static final RegistryObject<RecipeSerializer<EnsambleRecipe>> SERIALIZER =
            SERIALIZERS.register("ensamble", () -> new SimpleCraftingRecipeSerializer<>(EnsambleRecipe::new));

    public static final String CALIDAD = "imcraft_calidad";

    public EnsambleRecipe(ResourceLocation id, CraftingBookCategory cat) {
        super(id, cat);
    }

    private static Item item(String id) {
        Item it = ForgeRegistries.ITEMS.getValue(ResourceLocation.tryParse(id));
        return it == null || it == Items.AIR ? null : it;
    }

    /** Resultado o EMPTY. */
    private static ItemStack resolver(CraftingContainer inv) {
        ItemStack pieza = ItemStack.EMPTY;
        int palos = 0, placas = 0, diamantes = 0, otros = 0;
        String metalPlacas = null;
        int sumaCalidad = 0;
        ItemStack amarre = ItemStack.EMPTY, base = ItemStack.EMPTY;
        boolean caliente = false;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.isEmpty()) continue;
            if (st.getItem() instanceof PiezaItem pi) {
                if (pi.forma.equals("placa")) {
                    String m = PiezaItem.metal(st);
                    if (metalPlacas != null && !metalPlacas.equals(m)) return ItemStack.EMPTY;
                    metalPlacas = m;
                    placas++;
                    sumaCalidad += PiezaItem.calidad(st);
                } else {
                    if (!pieza.isEmpty()) return ItemStack.EMPTY;
                    pieza = st;
                }
                CompoundTag t = st.getTagElement(PiezaItem.TAG);
                if (t != null && t.getLong("caliente") > 0) caliente = true;
            } else if (st.is(Items.STICK)) {
                palos++;
            } else if (st.is(Items.LEATHER) || st.is(Items.STRING) || st.is(com.imcraft.profesiones.item.ModItems.TRAPO.get())) {
                if (!amarre.isEmpty()) return ItemStack.EMPTY;
                amarre = st;
            } else if (st.is(Items.DIAMOND)) {
                diamantes++;
            } else if (esDeHierro(st)) {
                if (!base.isEmpty()) return ItemStack.EMPTY;
                base = st;
            } else {
                otros++;
            }
        }
        if (otros > 0 || caliente) return ItemStack.EMPTY;

        // Incrustar diamantes
        if (!base.isEmpty()) {
            if (!pieza.isEmpty() || placas > 0 || palos > 0 || !amarre.isEmpty()) return ItemStack.EMPTY;
            ResourceLocation rl = ForgeRegistries.ITEMS.getKey(base.getItem());
            String tipo = rl.getPath().substring("iron_".length());
            Integer n = Fragua.DIAMANTES.get(tipo);
            Item dia = item("minecraft:diamond_" + tipo);
            if (n == null || dia == null || diamantes != n) return ItemStack.EMPTY;
            ItemStack out = new ItemStack(dia);
            int cal = base.getTag() != null && base.getTag().contains(CALIDAD) ? base.getTag().getInt(CALIDAD) : 2;
            aplicarCalidad(out, cal);
            if (base.isDamageableItem() && base.getMaxDamage() > 0) {
                double usado = base.getDamageValue() / (double) base.getMaxDamage();
                out.setDamageValue(Math.max(out.getDamageValue(), (int) (usado * out.getMaxDamage())));
            }
            return out;
        }
        if (diamantes > 0) return ItemStack.EMPTY;

        // Armadura de placas
        if (placas > 0) {
            if (!pieza.isEmpty() || palos > 0 || !amarre.isEmpty()) return ItemStack.EMPTY;
            String parte = Fragua.ARMADURA.get(placas);
            String pre = Fragua.PREFIJO.getOrDefault(metalPlacas, "");
            if (parte == null || pre.isEmpty()) return ItemStack.EMPTY;
            Item it = item(pre + parte);
            if (it == null && metalPlacas.equals("acero")) it = item("minecraft:iron_" + parte);
            if (it == null) return ItemStack.EMPTY;
            ItemStack out = new ItemStack(it);
            aplicarCalidad(out, Math.round(sumaCalidad / (float) placas));
            return out;
        }

        // Herramienta
        if (pieza.isEmpty() || palos < 1 || palos > 2) return ItemStack.EMPTY;
        PiezaItem pi = (PiezaItem) pieza.getItem();
        String herr = Fragua.HERRAMIENTA.get(pi.forma);
        String metal = PiezaItem.metal(pieza);
        String pre = Fragua.PREFIJO.getOrDefault(metal, "");
        if (herr == null || pre.isEmpty()) return ItemStack.EMPTY;
        Item it = item(pre + herr);
        if (it == null && metal.equals("acero")) it = item("minecraft:iron_" + herr);
        if (it == null) return ItemStack.EMPTY;
        int cal = PiezaItem.calidad(pieza);
        CompoundTag t = pieza.getTagElement(PiezaItem.TAG);
        if (t != null && t.getBoolean("templada")) cal += 0;
        else if (t != null && t.getBoolean("fragil")) cal -= 1;
        if (amarre.is(Items.LEATHER)) cal += 1;
        else if (amarre.isEmpty()) cal -= 1;
        ItemStack out = new ItemStack(it);
        aplicarCalidad(out, Math.max(0, Math.min(4, cal)));
        return out;
    }

    private static boolean esDeHierro(ItemStack st) {
        ResourceLocation rl = ForgeRegistries.ITEMS.getKey(st.getItem());
        if (rl == null || !rl.getNamespace().equals("minecraft") || !rl.getPath().startsWith("iron_")) return false;
        return Fragua.DIAMANTES.containsKey(rl.getPath().substring("iron_".length()));
    }

    /** Calidad: defectuosa sale medio gastada; buena y excelente con Irrompibilidad. */
    public static void aplicarCalidad(ItemStack out, int cal) {
        cal = Math.max(0, Math.min(4, cal));
        out.getOrCreateTag().putInt(CALIDAD, cal);
        if (out.isDamageableItem()) {
            if (cal == 0) out.setDamageValue(out.getMaxDamage() / 2);
            else if (cal == 1) out.setDamageValue(out.getMaxDamage() / 4);
        }
        if (cal == 3) out.enchant(Enchantments.UNBREAKING, 1);
        else if (cal == 4) out.enchant(Enchantments.UNBREAKING, 2);
    }

    @Override
    public boolean matches(CraftingContainer inv, Level level) {
        return !resolver(inv).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingContainer inv, RegistryAccess access) {
        return resolver(inv);
    }

    @Override
    public boolean canCraftInDimensions(int w, int h) {
        return w * h >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER.get();
    }

    static boolean esArmadura(ItemStack st) {
        return st.getItem() instanceof ArmorItem;
    }
}
