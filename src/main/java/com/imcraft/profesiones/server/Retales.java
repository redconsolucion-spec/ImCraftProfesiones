package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.item.ModItems;
import com.imcraft.profesiones.outfit.OutfitArmorItem;
import com.imcraft.profesiones.outfit.OutfitHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 5.13.0: retales según el material de la ropa al rasgarla (PROPUESTA_MOCHILAS).
 * Tela = el trapo de siempre (a mano). Mezclilla, lona, militar, nylon y cuero piden tijeras o cuchillo; sin ellas, la
 * prenda se deshace a mano y solo da trapos. Ropa propia: tabla por conjunto y pieza. Ropa de otros mods: etiqueta
 * {@code imcraftprof:retal/<material>} y, si no la tiene, por palabras de su id o de su material de armadura.
 */
public final class Retales {

    /** Materiales en el orden en que se buscan las palabras clave (el primero que coincide gana). */
    public static final List<String> MATERIALES = List.of("militar", "mezclilla", "cuero", "nylon", "lona", "tela");
    public static final Map<String, String> NOMBRE = Map.of("tela", "tela", "mezclilla", "mezclilla", "lona", "lona",
            "militar", "tela militar", "nylon", "nylon", "cuero", "cuero");

    private static final Map<String, List<String>> PALABRAS = new LinkedHashMap<>();
    /** Lo que NO es ropa aunque sea armadura (metal, placas, cascos duros...). */
    private static final List<String> NO_ROPA = List.of("iron", "gold", "diamond", "netherite", "chain", "steel", "plate",
            "turtle", "copper", "bronze", "titanium", "kevlar", "ceramic", "metal", "hierro", "oro", "acero", "power", "exo");

    static {
        PALABRAS.put("militar", List.of("camo", "camuflaje", "military", "militar", "army", "tactical", "tactico", "soldier", "ghillie", "bdu", "combat"));
        PALABRAS.put("mezclilla", List.of("jean", "denim", "mezclilla"));
        PALABRAS.put("cuero", List.of("leather", "cuero", "biker", "cowboy", "vaquer"));
        PALABRAS.put("nylon", List.of("nylon", "raincoat", "impermeable", "windbreaker", "puffer", "parka", "track", "sport", "deportiv", "hazmat", "anorak"));
        PALABRAS.put("lona", List.of("canvas", "lona", "firefighter", "bombero", "overall", "overol", "work", "apron", "mandil"));
        PALABRAS.put("tela", List.of("shirt", "hoodie", "sweater", "sueter", "hat", "cap", "beanie", "cloth", "cotton", "wool", "dress",
                "pants", "skirt", "scarf", "suit", "tshirt", "jacket", "coat", "vest", "shorts", "sock", "shoe", "sneaker",
                "ropa", "camisa", "gorra", "playera", "pantalon", "vestido", "sudadera", "bata", "outfit", "costume", "uniform"));
    }

    /** Material de cada pieza de los conjuntos propios (cabeza, torso, piernas, pies). */
    private static final Map<String, String[]> PROPIA = new LinkedHashMap<>();

    static {
        PROPIA.put("civil", new String[]{"tela", "tela", "mezclilla", "nylon"});
        PROPIA.put("casual", new String[]{"tela", "tela", "mezclilla", "nylon"});
        PROPIA.put("oficinista", new String[]{"tela", "tela", "tela", "cuero"});
        PROPIA.put("deportivo", new String[]{"tela", "nylon", "nylon", "nylon"});
        PROPIA.put("motociclista", new String[]{"nylon", "cuero", "mezclilla", "cuero"});
        PROPIA.put("invierno", new String[]{"tela", "nylon", "tela", "nylon"});
        PROPIA.put("hawaiano", new String[]{"tela", "tela", "tela", "cuero"});
        PROPIA.put("bombero", new String[]{"lona", "lona", "lona", "cuero"});
        PROPIA.put("policia", new String[]{"tela", "tela", "tela", "cuero"});
        PROPIA.put("lenador", new String[]{"tela", "tela", "mezclilla", "cuero"});
        PROPIA.put("chef", new String[]{"tela", "tela", "tela", "cuero"});
        PROPIA.put("granjero", new String[]{"tela", "tela", "mezclilla", "tela"});
        PROPIA.put("obrero", new String[]{"tela", "nylon", "lona", "cuero"});
        PROPIA.put("mecanico", new String[]{"tela", "lona", "lona", "cuero"});
        PROPIA.put("medico", new String[]{"tela", "tela", "tela", "tela"});
        PROPIA.put("guardia", new String[]{"tela", "tela", "tela", "cuero"});
    }

    /** Trapos (o retales) que da cada pieza nueva: cabeza, torso, piernas, pies. */
    private static final int[] CANTIDAD = {1, 3, 2, 1};

    public static TagKey<Item> etiqueta(String mat) {
        return ItemTags.create(new ResourceLocation(ImcraftProfesiones.MODID, "retal/" + mat));
    }

    /** Material de la prenda, o null si no es ropa que se pueda rasgar. */
    public static String material(ItemStack st) {
        if (st.isEmpty()) return null;
        for (String m : MATERIALES) if (st.is(etiqueta(m))) return m;
        Item it = st.getItem();
        if (it instanceof OutfitArmorItem o) {
            String[] t = PROPIA.get(o.outfit.id);
            return t != null ? t[o.piece] : "tela";
        }
        if (!(it instanceof ArmorItem a)) return null;
        if (a.getMaterial() == ArmorMaterials.LEATHER) return "cuero";
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(it);
        if (id == null || id.getNamespace().equals("minecraft") || id.getNamespace().equals(ImcraftProfesiones.MODID)) return null;
        String txt = (id.getPath() + " " + a.getMaterial().getName()).toLowerCase(Locale.ROOT);
        for (String no : NO_ROPA) if (txt.contains(no)) return null;
        for (String m : MATERIALES) for (String p : PALABRAS.get(m)) if (txt.contains(p)) return m;
        return null;
    }

    /** Pieza: 0 cabeza, 1 torso, 2 piernas, 3 pies. */
    private static int pieza(ItemStack st) {
        if (st.getItem() instanceof OutfitArmorItem o) return o.piece;
        if (st.getItem() instanceof ArmorItem a) return switch (a.getType()) {
            case HELMET -> 0;
            case CHESTPLATE -> 1;
            case LEGGINGS -> 2;
            case BOOTS -> 3;
        };
        return 1;
    }

    /** Estado de 0 a 1 (las rasgadas dan menos). */
    private static float estado(ItemStack st) {
        if (st.getItem() instanceof OutfitArmorItem) return OutfitHelper.condition(st);
        if (!st.isDamageableItem() || st.getMaxDamage() <= 0) return 1f;
        return 1f - (float) st.getDamageValue() / st.getMaxDamage();
    }

    public static int cantidad(ItemStack st) {
        return Math.max(1, Math.round(CANTIDAD[pieza(st)] * estado(st)));
    }

    public static boolean esHerramienta(ItemStack st) {
        return !st.isEmpty() && (st.is(Items.SHEARS) || Enlatar.esCuchillo(st));
    }

    /** Lo que sale de rasgar la prenda: retales de su material con herramienta, trapos sin ella. */
    public static ItemStack resultado(ItemStack prenda, boolean conHerramienta) {
        String m = material(prenda);
        if (m == null) return ItemStack.EMPTY;
        int n = cantidad(prenda);
        if (m.equals("tela") || !conHerramienta) return new ItemStack(ModItems.TRAPO.get(), n);
        return new ItemStack(ModItems.RETALES.get(m).get(), n);
    }

    /** Tijeras o cuchillo en la otra mano (o, si no, en cualquier lugar del inventario). */
    public static ItemStack herramienta(Player p) {
        if (esHerramienta(p.getOffhandItem())) return p.getOffhandItem();
        if (esHerramienta(p.getMainHandItem())) return p.getMainHandItem();
        for (ItemStack st : p.getInventory().items) if (esHerramienta(st)) return st;
        return ItemStack.EMPTY;
    }

    /** ¿En la cuadrícula se está cortando ropa? (no es fabricar: en cualquier lado, sin fallas). */
    public static boolean esCortar(List<ItemStack> grid) {
        int prendas = 0, herr = 0;
        for (ItemStack st : grid) {
            if (st.isEmpty()) continue;
            if (esHerramienta(st)) herr++;
            else if (material(st) != null) prendas++;
            else return false;
        }
        return prendas == 1 && herr <= 1;
    }

    private Retales() {}
}
