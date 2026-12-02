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
 *  - Ensamble: una pieza fría + 1 o 2 palos (+ cuero, hilo, trapo o alambre de cobre para amarrar) = herramienta del metal de la pieza.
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
        int palos = 0, placas = 0, diamantes = 0, otros = 0, extrasForma = 0;
        String metalPlacas = null;
        int sumaCalidad = 0;
        ItemStack amarre = ItemStack.EMPTY, base = ItemStack.EMPTY;
        boolean caliente = false;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.isEmpty()) continue;
            if (st.getItem() instanceof PiezaItem pi) {
                if (!Fragua.HERRAMIENTA.containsKey(pi.forma)) {
                    // placas, varillas, tubos y púas: van por forma
                    metalPlacas = PiezaItem.metal(st);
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
            } else if (Componentes.amarreDe(st) != null) {
                if (!amarre.isEmpty()) return ItemStack.EMPTY;
                amarre = st;
            } else if (st.is(Items.DIAMOND)) {
                diamantes++;
            } else if (st.is(Items.IRON_BLOCK) || st.is(Items.CHEST) || st.is(Items.TORCH) || st.is(Items.IRON_NUGGET)) {
                // partes de recetas por forma (yunque, tolva, linterna)
                extrasForma++;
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
            if (!pieza.isEmpty() || placas > 0 || palos > 0 || !amarre.isEmpty() || extrasForma > 0) return ItemStack.EMPTY;
            ResourceLocation rl = ForgeRegistries.ITEMS.getKey(base.getItem());
            String tipo = rl.getPath().substring("iron_".length());
            Integer n = Fragua.DIAMANTES.get(tipo);
            Item dia = item("minecraft:diamond_" + tipo);
            if (n == null || dia == null || diamantes != n) return ItemStack.EMPTY;
            ItemStack out = new ItemStack(dia);
            int cal = base.getTag() != null && base.getTag().contains(CALIDAD) ? base.getTag().getInt(CALIDAD) : 2;
            aplicarCalidad(out, cal);
            CompoundTag comp = base.getTagElement(Componentes.TAG);
            if (comp != null) out.getOrCreateTag().put(Componentes.TAG, comp.copy());
            if (base.isDamageableItem() && base.getMaxDamage() > 0) {
                double usado = base.getDamageValue() / (double) base.getMaxDamage();
                out.setDamageValue(Math.max(out.getDamageValue(), (int) (usado * out.getMaxDamage())));
            }
            return out;
        }
        if (diamantes > 0) return ItemStack.EMPTY;

        // Placas, varillas y bloques: por forma (como en la mesa)
        if (placas > 0 || hayVarillaOBloque(inv)) {
            if (!pieza.isEmpty()) return ItemStack.EMPTY;
            return porForma(inv);
        }
        if (extrasForma > 0) return ItemStack.EMPTY;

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
        String temple = "normal";
        if (t != null && t.getBoolean("templada")) temple = "templada";
        else if (t != null && t.getBoolean("fragil")) { temple = "fragil"; cal -= 1; }
        int calHoja = cal;
        if (amarre.is(Items.LEATHER)) cal += 1;
        else if (amarre.isEmpty()) cal -= 1;
        ItemStack out = new ItemStack(it);
        aplicarCalidad(out, Math.max(0, Math.min(4, cal)));
        Componentes.escribir(out, metal, calHoja, temple, palos, Componentes.amarreDe(amarre));
        return out;
    }

    private static boolean esVarilla(ItemStack st) {
        return st.getItem() instanceof PiezaItem pi && pi.forma.equals("varilla");
    }

    private static boolean hayVarillaOBloque(CraftingContainer inv) {
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (esVarilla(st) || st.is(Items.IRON_BLOCK)) return true;
        }
        return false;
    }

    /** Recetas del yunque por forma: P placa, V varilla, C cofre, S palo, T antorcha, B bloque de hierro, N pepita. */
    private record Forma(String[] patron, String resultado, int cantidad, boolean armadura) {}

    private static final java.util.List<Forma> FORMAS = java.util.List.of(
            new Forma(new String[]{"PPP", "P P"}, "helmet", 1, true),
            new Forma(new String[]{"P P", "PPP", "PPP"}, "chestplate", 1, true),
            new Forma(new String[]{"PPP", "P P", "P P"}, "leggings", 1, true),
            new Forma(new String[]{"P P", "P P"}, "boots", 1, true),
            new Forma(new String[]{"P P", " P "}, "minecraft:bucket", 1, false),
            new Forma(new String[]{"P P", "P P", "PPP"}, "minecraft:cauldron", 1, false),
            new Forma(new String[]{"PP", "PP", "PP"}, "minecraft:iron_door", 1, false),
            new Forma(new String[]{"PP", "PP"}, "minecraft:iron_trapdoor", 1, false),
            new Forma(new String[]{"P P", "PCP", " P "}, "minecraft:hopper", 1, false),
            new Forma(new String[]{"BBB", " P ", "PPP"}, "minecraft:anvil", 1, false),
            new Forma(new String[]{"N N", "NTN", " P "}, "minecraft:lantern", 1, false),
            new Forma(new String[]{"VVV", "VVV"}, "minecraft:iron_bars", 16, false),
            new Forma(new String[]{"V V", "VSV", "V V"}, "minecraft:rail", 16, false));

    private static boolean es(char c, ItemStack st) {
        return switch (c) {
            case ' ' -> st.isEmpty();
            case 'P' -> st.getItem() instanceof PiezaItem pi && pi.forma.equals("placa");
            case 'V' -> esVarilla(st);
            case 'C' -> st.is(Items.CHEST);
            case 'S' -> st.is(Items.STICK);
            case 'T' -> st.is(Items.TORCH);
            case 'B' -> st.is(Items.IRON_BLOCK);
            case 'N' -> st.is(Items.IRON_NUGGET);
            default -> false;
        };
    }

    /** ¿El contenido de la mesa tiene esta forma (en cualquier lugar, también al espejo)? */
    private static boolean coincide(CraftingContainer inv, String[] pat) {
        int w = inv.getWidth(), h = inv.getHeight(), pw = pat[0].length(), ph = pat.length;
        for (int espejo = 0; espejo < 2; espejo++) {
            for (int ox = 0; ox + pw <= w; ox++) {
                for (int oy = 0; oy + ph <= h; oy++) {
                    boolean ok = true;
                    for (int y = 0; y < h && ok; y++) {
                        for (int x = 0; x < w && ok; x++) {
                            ItemStack st = inv.getItem(x + y * w);
                            int px = x - ox, py = y - oy;
                            char c = ' ';
                            if (px >= 0 && px < pw && py >= 0 && py < ph) c = pat[py].charAt(espejo == 1 ? pw - 1 - px : px);
                            ok = es(c, st);
                        }
                    }
                    if (ok) return true;
                }
            }
        }
        return false;
    }

    private static ItemStack porForma(CraftingContainer inv) {
        // Todas las placas y varillas del mismo metal, y piezas frías
        String metal = null;
        int suma = 0, n = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (!(st.getItem() instanceof PiezaItem)) continue;
            String m = PiezaItem.metal(st);
            if (metal != null && !metal.equals(m)) return ItemStack.EMPTY;
            metal = m;
            suma += PiezaItem.calidad(st);
            n++;
        }
        for (Forma f : FORMAS) {
            if (!coincide(inv, f.patron())) continue;
            String id;
            if (f.armadura()) {
                String pre = Fragua.PREFIJO.getOrDefault(metal == null ? "hierro" : metal, "");
                if (pre.isEmpty()) return ItemStack.EMPTY;
                id = pre + f.resultado();
                if (item(id) == null && "acero".equals(metal)) id = "minecraft:iron_" + f.resultado();
            } else {
                // Lo de vanilla se hace con hierro o acero
                if (metal != null && !metal.equals("hierro") && !metal.equals("acero")) return ItemStack.EMPTY;
                id = f.resultado();
            }
            Item it = item(id);
            if (it == null) return ItemStack.EMPTY;
            ItemStack out = new ItemStack(it, f.cantidad());
            if (f.armadura() && n > 0) aplicarCalidad(out, Math.round(suma / (float) n));
            return out;
        }
        return ItemStack.EMPTY;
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
