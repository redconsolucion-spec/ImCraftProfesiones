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
    /** 5.19.3: escribir libritos y revistas de tu oficio. */
    public static final RegistryObject<RecipeSerializer<EscribirRecipe>> ESCRIBIR =
            SERIALIZERS.register("escribir", () -> new SimpleCraftingRecipeSerializer<>(EscribirRecipe::new));
    public static final RegistryObject<RecipeSerializer<TalladoRecipe>> TALLADO =
            SERIALIZERS.register("tallado", () -> new SimpleCraftingRecipeSerializer<>(TalladoRecipe::new));
    public static final RegistryObject<RecipeSerializer<CabezaRecipe>> CABEZA =
            SERIALIZERS.register("cabeza", () -> new SimpleCraftingRecipeSerializer<>(CabezaRecipe::new));
    public static final RegistryObject<RecipeSerializer<TiroRecipe>> TIRO =
            SERIALIZERS.register("tiro", () -> new SimpleCraftingRecipeSerializer<>(TiroRecipe::new));
    public static final RegistryObject<RecipeSerializer<ArmaduraRecipe>> ARMADURA =
            SERIALIZERS.register("armadura", () -> new SimpleCraftingRecipeSerializer<>(ArmaduraRecipe::new));
    public static final RegistryObject<RecipeSerializer<UtilRecipe>> UTIL =
            SERIALIZERS.register("util", () -> new SimpleCraftingRecipeSerializer<>(UtilRecipe::new));
    public static final RegistryObject<RecipeSerializer<TriturarRecipe>> TRITURAR =
            SERIALIZERS.register("triturar", () -> new SimpleCraftingRecipeSerializer<>(TriturarRecipe::new));
    public static final RegistryObject<RecipeSerializer<SalarRecipe>> SALAR =
            SERIALIZERS.register("salar", () -> new SimpleCraftingRecipeSerializer<>(SalarRecipe::new));
    public static final RegistryObject<RecipeSerializer<TallerRecipe>> TALLER =
            SERIALIZERS.register("taller", () -> new SimpleCraftingRecipeSerializer<>(TallerRecipe::new));
    public static final RegistryObject<RecipeSerializer<EnlatarRecipe>> ENLATAR =
            SERIALIZERS.register("enlatar", () -> new SimpleCraftingRecipeSerializer<>(EnlatarRecipe::new));
    public static final RegistryObject<RecipeSerializer<MolerRecipe>> MOLER =
            SERIALIZERS.register("moler", () -> new SimpleCraftingRecipeSerializer<>(MolerRecipe::new));
    public static final RegistryObject<RecipeSerializer<AbrirLataRecipe>> ABRIR_LATA =
            SERIALIZERS.register("abrir_lata", () -> new SimpleCraftingRecipeSerializer<>(AbrirLataRecipe::new));
    public static final RegistryObject<RecipeSerializer<RetalRecipe>> RETAL =
            SERIALIZERS.register("retal", () -> new SimpleCraftingRecipeSerializer<>(RetalRecipe::new));
    public static final RegistryObject<RecipeSerializer<com.imcraft.profesiones.mochila.MochilaRecipe>> MOCHILA =
            SERIALIZERS.register("mochila", () -> new SimpleCraftingRecipeSerializer<>(com.imcraft.profesiones.mochila.MochilaRecipe::new));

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
        int palos = 0, placas = 0, diamantes = 0, otros = 0, extrasForma = 0, clavos = 0, puas = 0, pedernal = 0;
        String metalPlacas = null;
        int sumaCalidad = 0;
        ItemStack amarre = ItemStack.EMPTY, base = ItemStack.EMPTY, mango = ItemStack.EMPTY, herrCambio = ItemStack.EMPTY,
                cabeza = ItemStack.EMPTY;
        boolean caliente = false;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.isEmpty()) continue;
            if (st.getItem() instanceof PiezaItem pi && pi.forma.equals("pua")) {
                // 4.24: púas para el garrote
                puas++;
                CompoundTag t = st.getTagElement(PiezaItem.TAG);
                if (t != null && t.getLong("caliente") > 0) caliente = true;
            } else if (st.getItem() instanceof PiezaItem pi) {
                if (!Fragua.esHoja(pi.forma)) {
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
            } else if (st.getItem() instanceof com.imcraft.profesiones.item.CabezaItem) {
                if (!cabeza.isEmpty()) return ItemStack.EMPTY;
                cabeza = st;
            } else if (st.getItem() instanceof com.imcraft.profesiones.item.MangoItem) {
                if (!mango.isEmpty()) return ItemStack.EMPTY;
                mango = st;
            } else if (st.is(Items.STICK)) {
                palos++;
            } else if (st.is(com.imcraft.profesiones.item.ModItems.CLAVOS.get())) {
                clavos++;
            } else if (st.is(Items.FLINT)) {
                pedernal++;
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
            } else if (esHerramientaMetal(st)) {
                if (!herrCambio.isEmpty()) return ItemStack.EMPTY;
                herrCambio = st;
            } else {
                otros++;
            }
        }
        if (otros > 0 || caliente) return ItemStack.EMPTY;

        // 4.23: cabeza de madera o piedra + 1-2 palos o 1 mango tallado/forrado (+ amarre) = herramienta de madera o piedra
        if (!cabeza.isEmpty()) {
            if (!pieza.isEmpty() || placas > 0 || diamantes > 0 || extrasForma > 0 || !base.isEmpty() || !herrCambio.isEmpty())
                return ItemStack.EMPTY;
            return conCabeza(cabeza, palos, mango, amarre);
        }

        // 4.24: garrote, lanza de pedernal y lanza con cuchillo amarrado (mango largo)
        com.imcraft.profesiones.item.MangoItem ml = mango.getItem() instanceof com.imcraft.profesiones.item.MangoItem m ? m : null;
        boolean largo = ml != null && ml.tipo.equals("largo");
        boolean resto = placas > 0 || diamantes > 0 || extrasForma > 0 || !base.isEmpty() || !pieza.isEmpty();
        if (clavos > 0 || puas > 0) {
            if (!largo || resto || palos > 0 || pedernal > 0 || !amarre.isEmpty() || !herrCambio.isEmpty() || clavos + puas > 1)
                return ItemStack.EMPTY;
            return garrote(mango, clavos > 0 ? "clavos" : "puas");
        }
        if (pedernal > 0) {
            if (pedernal > 1 || resto || !herrCambio.isEmpty() || amarre.isEmpty() || (largo ? palos > 0 : (ml != null || palos != 3)))
                return ItemStack.EMPTY;
            return lanzaPedernal(mango, palos, amarre);
        }
        if (largo && pieza.isEmpty() && herrCambio.getItem() instanceof com.imcraft.profesiones.item.ArmaItem ac && ac.tipo.equals("cuchillo")) {
            if (resto || palos > 0 || amarre.isEmpty()) return ItemStack.EMPTY;
            return lanzaCuchillo(herrCambio, mango, amarre);
        }
        if (largo && pieza.isEmpty() && herrCambio.isEmpty() && base.isEmpty()) {
            if (resto || palos > 0 || !amarre.isEmpty()) return ItemStack.EMPTY;
            return garrote(mango, "");
        }

        // Cambiar mango: herramienta de metal + mango tallado (+ amarre)
        if (!mango.isEmpty() && pieza.isEmpty()) {
            ItemStack herr = !base.isEmpty() ? base : herrCambio;
            if (herr.isEmpty() || !esHerramientaMetal(herr) || (!base.isEmpty() && !herrCambio.isEmpty()) || placas > 0 || palos > 0 || diamantes > 0 || extrasForma > 0)
                return ItemStack.EMPTY;
            return cambiarMango(herr, mango, amarre);
        }
        if (!herrCambio.isEmpty()) return ItemStack.EMPTY;

        // Incrustar diamantes
        if (!base.isEmpty()) {
            if (!pieza.isEmpty() || placas > 0 || palos > 0 || !amarre.isEmpty() || extrasForma > 0) return ItemStack.EMPTY;
            ResourceLocation rl = ForgeRegistries.ITEMS.getKey(base.getItem());
            String tipo = rl.getPath().substring("iron_".length());
            Integer n = Fragua.DIAMANTES.get(tipo);
            Item dia = item("minecraft:diamond_" + tipo);
            if (n == null || dia == null || diamantes != n) return ItemStack.EMPTY;
            ItemStack out = new ItemStack(dia);
            if (base.getTag() != null && base.getTag().contains(CALIDAD)) {
                // conserva todo: calidad, componentes, rareza, encantamientos y nombre
                out.setTag(base.getTag().copy());
                out.setDamageValue(0);
            } else {
                aplicarCalidad(out, 2);
            }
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

        // Herramienta: pieza + 1-2 palos o 1 mango tallado/forrado
        if (pieza.isEmpty()) return ItemStack.EMPTY;
        com.imcraft.profesiones.item.MangoItem mi = ml;
        PiezaItem pi = (PiezaItem) pieza.getItem();
        // 4.24: mazo y lanza van con mango largo (o 3 palos); lo demás con mango corto o forrado (o 1-2 palos)
        boolean asta = pi.forma.equals("mazo") || pi.forma.equals("punta");
        if (mi != null ? (palos > 0 || mi.tipo.equals("largo") != asta) : (asta ? palos != 3 : (palos < 1 || palos > 2)))
            return ItemStack.EMPTY;
        String metal = PiezaItem.metal(pieza);
        Item it;
        if (Fragua.ARMA.containsKey(pi.forma)) {
            if (!com.imcraft.profesiones.item.ArmaItem.METALES.contains(metal)) return ItemStack.EMPTY;
            it = item(ImcraftProfesiones.MODID + ":" + Fragua.ARMA.get(pi.forma) + "_" + metal);
        } else {
            String herr = Fragua.HERRAMIENTA.get(pi.forma);
            String pre = Fragua.PREFIJO.getOrDefault(metal, "");
            if (herr == null || pre.isEmpty()) return ItemStack.EMPTY;
            it = item(pre + herr);
            if (it == null && metal.equals("acero")) it = item("minecraft:iron_" + herr);
        }
        if (it == null) return ItemStack.EMPTY;
        int cal = PiezaItem.calidad(pieza);
        CompoundTag t = pieza.getTagElement(PiezaItem.TAG);
        String temple = "normal";
        if (t != null && t.getBoolean("templada")) temple = "templada";
        else if (t != null && t.getBoolean("fragil")) { temple = "fragil"; cal -= 1; }
        int calHoja = cal;
        if (amarre.is(Items.LEATHER)) cal += 1;
        else if (amarre.isEmpty() && mi == null) cal -= 1;
        ItemStack out = new ItemStack(it);
        aplicarCalidad(out, Math.max(0, Math.min(4, cal)));
        if (mi == null) Componentes.escribir(out, metal, calHoja, temple, palos, Componentes.amarreDe(amarre));
        else Componentes.escribir(out, metal, calHoja, temple, asta ? "largo" : mi.tipoComp(), com.imcraft.profesiones.item.MangoItem.madera(mango),
                Math.max(0, com.imcraft.profesiones.item.MangoItem.calidad(mango)), 0, Componentes.amarreDe(amarre));
        return out;
    }

    // ---------- 4.24: armas de asta ----------

    private static ItemStack arma(String id) {
        Item it = item(ImcraftProfesiones.MODID + ":" + id);
        return it == null ? ItemStack.EMPTY : new ItemStack(it);
    }

    /** Garrote: un mango largo, solo o con clavos o púas. La calidad es la del mango. */
    private static ItemStack garrote(ItemStack mango, String refuerzo) {
        ItemStack out = arma("garrote");
        if (out.isEmpty()) return out;
        String madera = com.imcraft.profesiones.item.MangoItem.madera(mango);
        int cal = Math.max(0, com.imcraft.profesiones.item.MangoItem.calidad(mango));
        if (com.imcraft.profesiones.item.MangoItem.calidad(mango) < 0) cal = 2;
        aplicarCalidad(out, cal);
        Componentes.escribir(out, "madera", cal, "normal", "largo", madera, cal, 0, null);
        CompoundTag h = out.getTagElement(Componentes.TAG).getCompound("hoja");
        h.putString("madera", madera);
        if (!refuerzo.isEmpty()) h.putString("refuerzo", refuerzo);
        return out;
    }

    /** Lanza de pedernal: mango largo (o 3 palos) + pedernal + amarre. */
    private static ItemStack lanzaPedernal(ItemStack mango, int palos, ItemStack amarre) {
        ItemStack out = arma("lanza_pedernal");
        if (out.isEmpty()) return out;
        int cal = 2 + (amarre.is(Items.LEATHER) ? 1 : 0);
        aplicarCalidad(out, cal);
        if (mango.isEmpty()) Componentes.escribir(out, "pedernal", 2, "normal", palos, Componentes.amarreDe(amarre));
        else Componentes.escribir(out, "pedernal", 2, "normal", "largo", com.imcraft.profesiones.item.MangoItem.madera(mango),
                Math.max(0, com.imcraft.profesiones.item.MangoItem.calidad(mango)), 0, Componentes.amarreDe(amarre));
        return out;
    }

    /** Lanza con un cuchillo amarrado de punta: la hoja del cuchillo (metal, calidad y temple) con mango largo. */
    private static ItemStack lanzaCuchillo(ItemStack cuchillo, ItemStack mango, ItemStack amarre) {
        com.imcraft.profesiones.item.ArmaItem ac = (com.imcraft.profesiones.item.ArmaItem) cuchillo.getItem();
        ItemStack out = arma("lanza_" + ac.mat);
        if (out.isEmpty()) return out;
        CompoundTag c = Componentes.datos(cuchillo);
        CompoundTag hv = c != null ? c.getCompound("hoja") : new CompoundTag();
        int calHoja = hv.contains("cal") ? hv.getInt("cal") : 2;
        String temple = hv.getString("temple").isEmpty() ? "normal" : hv.getString("temple");
        aplicarCalidad(out, calHoja + (amarre.is(Items.LEATHER) ? 1 : 0));
        Componentes.escribir(out, ac.mat, calHoja, temple, "largo", com.imcraft.profesiones.item.MangoItem.madera(mango),
                Math.max(0, com.imcraft.profesiones.item.MangoItem.calidad(mango)), 0, Componentes.amarreDe(amarre));
        out.getTagElement(Componentes.TAG).getCompound("hoja").putString("forma", "cuchillo");
        return out;
    }

    private static ItemStack conCabeza(ItemStack cabeza, int palos, ItemStack mango, ItemStack amarre) {
        com.imcraft.profesiones.item.CabezaItem ci = (com.imcraft.profesiones.item.CabezaItem) cabeza.getItem();
        com.imcraft.profesiones.item.MangoItem mi = mango.getItem() instanceof com.imcraft.profesiones.item.MangoItem m ? m : null;
        if (mi != null ? (palos > 0 || mi.tipo.equals("largo")) : (palos < 1 || palos > 2)) return ItemStack.EMPTY;
        Item it = item(ci.resultado());
        if (it == null) return ItemStack.EMPTY;
        int calHoja = Math.max(0, com.imcraft.profesiones.item.CabezaItem.calidad(cabeza));
        if (com.imcraft.profesiones.item.CabezaItem.calidad(cabeza) < 0) calHoja = 2;
        int cal = calHoja;
        if (amarre.is(Items.LEATHER)) cal += 1;
        else if (amarre.isEmpty() && mi == null) cal -= 1;
        ItemStack out = new ItemStack(it);
        aplicarCalidad(out, Math.max(0, Math.min(4, cal)));
        if (mi == null) Componentes.escribir(out, ci.mat, calHoja, "normal", palos, Componentes.amarreDe(amarre));
        else Componentes.escribir(out, ci.mat, calHoja, "normal", mi.tipoComp(), com.imcraft.profesiones.item.MangoItem.madera(mango),
                Math.max(0, com.imcraft.profesiones.item.MangoItem.calidad(mango)), 0, Componentes.amarreDe(amarre));
        if (ci.mat.equals("madera"))
            out.getTagElement(Componentes.TAG).getCompound("hoja").putString("madera", com.imcraft.profesiones.item.CabezaItem.madera(cabeza));
        return out;
    }

    /** ¿Esta mesa es un cambio de mango (herramienta + mango)? No cuenta como fabricar: no hay intento ni accidente. */
    public static boolean esCambioMango(net.minecraft.world.Container inv) {
        boolean m = false, h = false, largo = false, cuchillo = false;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.getItem() instanceof com.imcraft.profesiones.item.MangoItem mi) {
                m = true;
                largo = mi.tipo.equals("largo");
            } else if (!st.isEmpty() && esHerramientaMetal(st)) {
                h = true;
                cuchillo = st.getItem() instanceof com.imcraft.profesiones.item.ArmaItem a && a.tipo.equals("cuchillo");
            }
        }
        // mango largo + cuchillo amarrado = lanza nueva (sí es fabricar)
        return m && h && !(largo && cuchillo);
    }

    private static final java.util.List<String> TIPOS = java.util.List.of("sword", "axe", "pickaxe", "shovel", "hoe");

    /** Herramienta o espada de metal (hierro, oro, acero, diamante, netherita) o cualquiera que ya tenga componentes. */
    static boolean esHerramientaMetal(ItemStack st) {
        if (st.getTagElement(Componentes.TAG) != null) return true;
        ResourceLocation rl = ForgeRegistries.ITEMS.getKey(st.getItem());
        if (rl == null) return false;
        String p = rl.getPath();
        int i = p.lastIndexOf('_');
        if (i < 0 || !TIPOS.contains(p.substring(i + 1))) return false;
        String pre = rl.getNamespace() + ":" + p.substring(0, i + 1);
        return pre.equals("minecraft:diamond_") || Fragua.PREFIJO.containsValue(pre);
    }

    /** Metal de la hoja según el objeto (el diamante va sobre hierro). */
    private static String metalDe(ItemStack st) {
        ResourceLocation rl = ForgeRegistries.ITEMS.getKey(st.getItem());
        String s = rl == null ? "" : rl.toString();
        for (var e : Fragua.PREFIJO.entrySet()) if (!e.getValue().isEmpty() && s.startsWith(e.getValue())) return e.getKey();
        return "hierro";
    }

    /** Misma hoja con mango nuevo (el viejo se pierde). Conserva desgaste, encantamientos y nombre. */
    private static ItemStack cambiarMango(ItemStack herr, ItemStack mango, ItemStack amarre) {
        com.imcraft.profesiones.item.MangoItem mi = (com.imcraft.profesiones.item.MangoItem) mango.getItem();
        // 4.24: las armas de asta llevan mango largo; el garrote y la lanza de madera son su propio mango
        boolean asta = herr.getItem() instanceof com.imcraft.profesiones.item.ArmaItem a && a.asta();
        if (herr.getItem() instanceof com.imcraft.profesiones.item.ArmaItem a && (a.tipo.equals("garrote") || a.mat.equals("madera")))
            return ItemStack.EMPTY;
        if (mi.tipo.equals("largo") != asta) return ItemStack.EMPTY;
        ItemStack out = herr.copyWithCount(1);
        net.minecraft.nbt.CompoundTag c = out.getTagElement(Componentes.TAG);
        String metal, temple;
        int calHoja;
        if (c != null) {
            metal = c.getCompound("hoja").getString("mat");
            calHoja = c.getCompound("hoja").getInt("cal");
            temple = c.getCompound("hoja").getString("temple");
        } else {
            metal = metalDe(herr);
            calHoja = out.getTag() != null && out.getTag().contains(CALIDAD) ? out.getTag().getInt(CALIDAD) : 2;
            temple = "normal";
        }
        net.minecraft.nbt.CompoundTag hojaVieja = c != null ? c.getCompound("hoja").copy() : null;
        Componentes.escribir(out, metal, calHoja, temple, asta ? "largo" : mi.tipoComp(), com.imcraft.profesiones.item.MangoItem.madera(mango),
                Math.max(0, com.imcraft.profesiones.item.MangoItem.calidad(mango)), 0, Componentes.amarreDe(amarre));
        // conserva toda la hoja (madera de la cabeza, punta de cuchillo...)
        if (hojaVieja != null) out.getTagElement(Componentes.TAG).put("hoja", hojaVieja);
        int cal = calHoja + (amarre.is(Items.LEATHER) ? 1 : 0);
        out.getOrCreateTag().putInt(CALIDAD, Math.max(0, Math.min(4, cal)));
        out.getOrCreateTag().putBoolean(Rareza.TIRADA, true);
        Rareza.actualizarNombre(out);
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
            if (f.armadura()) Armaduras.nueva(out); // 5.1: sale sin forro ni correas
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
