package com.imcraft.profesiones.server;

import com.imcraft.profesiones.item.ArmaItem;
import com.imcraft.profesiones.item.MangoItem;
import com.imcraft.profesiones.item.ModItems;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Taller (5.2, PROPUESTA §3 y §1F opcional). Sin forma:
 *  - Desarmar: objeto + desarmador, en el taller mecánico. Regresa el metal según lo gastado (75 % del que llevaba, en pepitas o
 *    restos para refundir) y, si estaban bien, el mango tallado, el forro y las correas (esos los da {@link #extras} al fabricar).
 *  - Afilar: herramienta o arma con hoja de metal o piedra + piedra de afilar, en cualquier lado: daño +0.5 y minado +10 % por 100 usos.
 *  - Enmangar: atizador, desarmador o cizalla + mango corto, forrado o de hueso, en cualquier lado: se gastan menos.
 * El desarmador y la piedra de afilar se quedan en la mesa con 1 de desgaste. Nada de esto cuenta como fabricar.
 */
public class TallerRecipe extends CustomRecipe {

    public TallerRecipe(ResourceLocation id, CraftingBookCategory cat) {
        super(id, cat);
    }

    /** Herramientas propias que se pueden enmangar. */
    public static final List<String> ENMANGABLES = List.of("imcraftprof:atizador", "imcraftprof:desarmador", "imcraftprof:cizalla");

    /** Metal que lleva cada forma de hoja (100 = 1 lingote). */
    private static final Map<String, Integer> METAL_HOJA = Map.ofEntries(Map.entry("sword", 200), Map.entry("axe", 300),
            Map.entry("pickaxe", 300), Map.entry("shovel", 100), Map.entry("hoe", 200), Map.entry("machete", 200),
            Map.entry("cuchillo", 100), Map.entry("mazo", 400), Map.entry("lanza", 100));

    private record Lectura(String tipo, ItemStack objeto, ItemStack herramienta) {}

    private static boolean esId(ItemStack st, String id) {
        ResourceLocation rl = ForgeRegistries.ITEMS.getKey(st.getItem());
        return rl != null && rl.toString().equals(id);
    }

    private static boolean enmangable(ItemStack st) {
        for (String id : ENMANGABLES) if (esId(st, id)) return true;
        return false;
    }

    /** Qué hay en la mesa: "desarmar", "afilar", "enmangar" o null. */
    private static Lectura leer(List<ItemStack> items) {
        List<ItemStack> l = new ArrayList<>();
        for (ItemStack st : items) if (!st.isEmpty()) l.add(st);
        if (l.size() != 2) return null;
        ItemStack a = l.get(0), b = l.get(1);
        for (int i = 0; i < 2; i++) {
            ItemStack h = i == 0 ? a : b, o = i == 0 ? b : a;
            if (h.is(ModItems.PIEDRA_AFILAR.get()) && afilable(o)) return new Lectura("afilar", o, h);
            if (o.getItem() instanceof MangoItem mi && !mi.tipo.equals("largo") && enmangable(h) && Tiro.datos(h) == null)
                return new Lectura("enmangar", h, o);
        }
        for (int i = 0; i < 2; i++) {
            ItemStack h = i == 0 ? a : b, o = i == 0 ? b : a;
            if (esId(h, "imcraftprof:desarmador") && !desarme(o).isEmpty()) return new Lectura("desarmar", o, h);
        }
        return null;
    }

    public static String tipo(List<ItemStack> items) {
        Lectura l = leer(items);
        return l == null ? null : l.tipo();
    }

    private static boolean afilable(ItemStack st) {
        CompoundTag c = Componentes.datos(st);
        if (c == null) return false;
        String mat = c.getCompound("hoja").getString("mat");
        return !mat.isEmpty() && !mat.equals("madera") && c.getInt("filo") < Componentes.FILO_USOS;
    }

    // ---------- desarmar ----------

    private static String metalArmadura(ArmorItem a) {
        if (a.getMaterial() == ArmorMaterials.IRON) return "hierro";
        if (a.getMaterial() == ArmorMaterials.GOLD) return "oro";
        if (a.getMaterial() == ArmorMaterials.NETHERITE) return "netherita";
        if (a.getMaterial().getName().contains("steel")) return "acero";
        return null;
    }

    private static int placas(ArmorItem a) {
        return switch (a.getEquipmentSlot()) {
            case HEAD -> 5;
            case CHEST -> 8;
            case LEGS -> 7;
            default -> 4;
        };
    }

    private static Item item(String id) {
        Item it = ForgeRegistries.ITEMS.getValue(ResourceLocation.tryParse(id));
        return it == null || it == Items.AIR ? null : it;
    }

    /** Lo que sale de refundir: pepitas (11) o restos de netherita (25). */
    private static ItemStack restos(String metal, double cantidad) {
        Item it;
        int unidad = 11;
        switch (metal) {
            case "hierro" -> it = Items.IRON_NUGGET;
            case "oro" -> it = Items.GOLD_NUGGET;
            case "acero" -> {
                it = item("mcore:steel_nugget");
                if (it == null) it = Items.IRON_NUGGET;
            }
            case "cobre" -> it = ModItems.ALAMBRE_COBRE != null ? ModItems.ALAMBRE_COBRE.get() : null;
            case "netherita" -> {
                it = Items.NETHERITE_SCRAP;
                unidad = 25;
            }
            default -> it = null;
        }
        int n = (int) Math.floor(cantidad / unidad);
        return it == null || n <= 0 ? ItemStack.EMPTY : new ItemStack(it, Math.min(64, n));
    }

    private static ItemStack mangoDe(CompoundTag c) {
        CompoundTag m = c.getCompound("mango");
        if (m.getInt("cal") < 2) return ItemStack.EMPTY;
        String madera = m.getString("madera");
        Item it = switch (m.getString("tipo")) {
            case "tallado" -> ModItems.MANGO_CORTO.get();
            case "forrado" -> ModItems.MANGO_FORRADO.get();
            case "largo" -> ModItems.MANGO_LARGO.get();
            case "hueso" -> ModItems.MANGO_HUESO.get();
            default -> null;
        };
        if (it == null) return ItemStack.EMPTY;
        ItemStack out = new ItemStack(it);
        MangoItem.poner(out, madera.isEmpty() ? "roble" : madera, m.getInt("cal"));
        return out;
    }

    /** Todo lo que se recupera al desarmar (el primero sale en la mesa; los demás al inventario). Vacío = no se desarma. */
    public static List<ItemStack> desarme(ItemStack st) {
        List<ItemStack> out = new ArrayList<>();
        if (st.isEmpty() || Alma.ligada(st) || Temperamentos.temple(st) != null) return out;
        double vida = st.isDamageableItem() ? 1 - st.getDamageValue() / (double) Math.max(1, st.getMaxDamage()) : 1;
        double f = 0.75 * vida;
        CompoundTag c = Componentes.datos(st);
        CompoundTag t = Tiro.datos(st);
        if (c != null) {
            String mat = c.getCompound("hoja").getString("mat");
            if (com.imcraft.profesiones.data.Fragua.METALES.containsKey(mat)) {
                String forma;
                if (st.getItem() instanceof ArmaItem a) forma = a.tipo;
                else {
                    ResourceLocation rl = ForgeRegistries.ITEMS.getKey(st.getItem());
                    String p = rl == null ? "" : rl.getPath();
                    forma = p.contains("_") ? p.substring(p.lastIndexOf('_') + 1) : p;
                }
                ItemStack r = restos(mat, METAL_HOJA.getOrDefault(forma, 100) * f);
                if (!r.isEmpty()) out.add(r);
            }
            if (!(st.getItem() instanceof ArmaItem a && (a.tipo.equals("garrote") || a.mat.equals("madera")))) {
                ItemStack m = mangoDe(c);
                if (!m.isEmpty()) out.add(m);
            }
        } else if (st.getItem() instanceof ArmorItem a && Armaduras.aplica(st)) {
            String metal = metalArmadura(a);
            if (metal == null) return out;
            ItemStack r = restos(metal, placas(a) * 100 * f);
            if (!r.isEmpty()) out.add(r);
            CompoundTag ar = Armaduras.datos(st);
            if (ar != null) {
                switch (ar.getString("forro")) {
                    case "acolchado" -> out.add(new ItemStack(ModItems.ACOLCHADO.get()));
                    case "lana" -> out.add(new ItemStack(Items.WHITE_WOOL));
                    case "cuero" -> out.add(new ItemStack(Items.LEATHER));
                    default -> {}
                }
                if (!Armaduras.floja(ar)) switch (ar.getString("correa")) {
                    case "cuero" -> out.add(new ItemStack(Items.LEATHER));
                    case "hilo" -> out.add(new ItemStack(Items.STRING));
                    case "trapo" -> out.add(new ItemStack(ModItems.TRAPO.get()));
                    default -> {}
                }
            }
        } else if (t != null) {
            String metal = t.getString("tipo").equals("escudo") ? t.getString("refuerzo") : t.getString("metal");
            int cant = switch (t.getString("tipo")) {
                case "ballesta", "tijeras" -> 200;
                case "escudo" -> metal.isEmpty() ? 0 : 100;
                case "cana", "encendedor" -> 50;
                default -> 0;
            };
            if (cant > 0) {
                ItemStack r = restos(metal, cant * f);
                if (!r.isEmpty()) out.add(r);
            }
            if (t.getString("tipo").equals("enmangado")) {
                CompoundTag m = new CompoundTag();
                CompoundTag mg = new CompoundTag();
                mg.putString("tipo", t.getString("mango"));
                mg.putString("madera", t.getString("madera"));
                mg.putInt("cal", t.getInt("cal"));
                m.put("mango", mg);
                ItemStack mm = mangoDe(m);
                if (!mm.isEmpty()) out.add(mm);
            }
        }
        return out;
    }

    /** Lo que se da al inventario al desarmar (todo menos lo que sale en la mesa). Lo llama {@link Conocimiento}. */
    public static List<ItemStack> extras(List<ItemStack> grid) {
        Lectura l = leer(grid);
        if (l == null || !l.tipo().equals("desarmar")) return List.of();
        List<ItemStack> d = desarme(l.objeto());
        return d.size() > 1 ? d.subList(1, d.size()) : List.of();
    }

    // ---------- receta ----------

    private static ItemStack resolver(CraftingContainer inv) {
        Lectura l = leer(inv.getItems());
        if (l == null) return ItemStack.EMPTY;
        switch (l.tipo()) {
            case "afilar" -> {
                ItemStack out = l.objeto().copyWithCount(1);
                out.getOrCreateTagElement(Componentes.TAG).putInt("filo", Componentes.FILO_USOS);
                return out;
            }
            case "enmangar" -> {
                ItemStack out = l.objeto().copyWithCount(1);
                MangoItem mi = (MangoItem) l.herramienta().getItem();
                CompoundTag t = out.getOrCreateTagElement(Tiro.TAG);
                t.putString("tipo", "enmangado");
                t.putString("mango", mi.tipoComp());
                t.putString("madera", MangoItem.madera(l.herramienta()));
                t.putInt("cal", Math.max(0, MangoItem.calidad(l.herramienta())));
                return out;
            }
            default -> {
                List<ItemStack> d = desarme(l.objeto());
                return d.isEmpty() ? ItemStack.EMPTY : d.get(0).copy();
            }
        }
    }

    @Override
    public boolean matches(CraftingContainer inv, Level level) {
        return !resolver(inv).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingContainer inv, RegistryAccess access) {
        return resolver(inv);
    }

    /** El desarmador y la piedra de afilar regresan con 1 de desgaste. */
    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer inv) {
        NonNullList<ItemStack> r = NonNullList.withSize(inv.getContainerSize(), ItemStack.EMPTY);
        Lectura l = leer(inv.getItems());
        for (int i = 0; i < r.size(); i++) {
            ItemStack st = inv.getItem(i);
            boolean gasta = l != null && !l.tipo().equals("enmangar") && st == l.herramienta();
            if (gasta) {
                ItemStack h = st.copyWithCount(1);
                h.setDamageValue(h.getDamageValue() + 1);
                r.set(i, h.getDamageValue() >= h.getMaxDamage() ? ItemStack.EMPTY : h);
            } else if (st.hasCraftingRemainingItem()) {
                r.set(i, st.getCraftingRemainingItem());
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
        return EnsambleRecipe.TALLER.get();
    }
}
