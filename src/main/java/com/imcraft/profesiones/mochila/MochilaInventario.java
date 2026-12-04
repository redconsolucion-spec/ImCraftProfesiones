package com.imcraft.profesiones.mochila;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.data.Mochilas;
import com.imcraft.profesiones.data.Mochilas.Esp;
import com.imcraft.profesiones.item.ArmaItem;
import com.imcraft.profesiones.item.HerramientaDesarmeItem;
import com.imcraft.profesiones.item.MedicinaItem;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.item.BlockItem;
import net.minecraftforge.common.Tags;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.UUID;

/**
 * Lo de adentro de una mochila, como inventario estándar de Forge (PROPUESTA_MOCHILAS «Con el almacenamiento»).
 * Vive en el NBT de la mochila ({@code imcraft_moch.inv}); se carga al crearlo y se guarda en cada cambio.
 * Sirve para la ventana, para la mochila en el piso y para lo que venga de fuera (succionador, tolvas): los espacios
 * especiales respetan su filtro y nunca entra una mochila en otra. Sin mochila detrás (cliente) solo guarda en memoria.
 */
public class MochilaInventario implements IItemHandlerModifiable {

    public static final String TAG = "imcraft_moch";

    @Nullable private final ItemStack mochila;
    private final Mochilas.Espacio[] layout;
    private final NonNullList<ItemStack> items;
    @Nullable private final Runnable alCambiar;
    /** Quién saca (para el candado): null = desconocido. */
    @Nullable private UUID quien;

    public MochilaInventario(@Nullable ItemStack mochila, Mochilas.Espacio[] layout, @Nullable Runnable alCambiar) {
        this.mochila = mochila;
        this.layout = layout;
        this.alCambiar = alCambiar;
        this.items = NonNullList.withSize(layout.length, ItemStack.EMPTY);
        if (mochila != null) {
            CompoundTag inv = inv(mochila);
            for (int i = 0; i < layout.length; i++) {
                String k = layout[i].clave();
                if (inv.contains(k)) items.set(i, ItemStack.of(inv.getCompound(k)));
                else if (k.startsWith("b.") && inv.contains(k.substring(2))) items.set(i, ItemStack.of(inv.getCompound(k.substring(2)))); // 5.13.1-5.13.3
            }
        }
    }

    private static CompoundTag inv(ItemStack mochila) {
        CompoundTag t = mochila.getTagElement(TAG);
        return t == null ? new CompoundTag() : t.getCompound("inv");
    }

    /** Inventario de una mochila de verdad (ItemStack), con todos sus espacios. */
    public static MochilaInventario de(ItemStack mochila, @Nullable Runnable alCambiar) {
        return new MochilaInventario(mochila, MochilaItem.layout(mochila), alCambiar);
    }

    /** Lo que hay en un grupo de espacios ("molle2", "papeles"...). */
    public static boolean grupoVacio(ItemStack mochila, String grupo) {
        for (String k : inv(mochila).getAllKeys()) if (k.startsWith(grupo + ".")) return false;
        return true;
    }

    public MochilaInventario quien(@Nullable UUID quien) {
        this.quien = quien;
        return this;
    }

    public Esp tipo(int slot) {
        return layout[slot].tipo();
    }

    public Mochilas.Espacio[] layout() {
        return layout;
    }

    /** Guarda en el NBT de la mochila (solo sus espacios: los ocultos que no ve se quedan como estaban). */
    public void guardar() {
        if (mochila != null) {
            CompoundTag inv = inv(mochila).copy();
            for (String k : new java.util.ArrayList<>(inv.getAllKeys())) if (!k.contains(".")) inv.remove(k); // claves viejas
            for (int i = 0; i < items.size(); i++) {
                String k = layout[i].clave();
                if (items.get(i).isEmpty()) inv.remove(k);
                else inv.put(k, items.get(i).save(new CompoundTag()));
            }
            mochila.getOrCreateTagElement(TAG).put("inv", inv);
        }
        if (alCambiar != null) alCambiar.run();
    }

    // ------------------------------------------------------------------ IItemHandler

    @Override
    public int getSlots() {
        return items.size();
    }

    @Override
    public @NotNull ItemStack getStackInSlot(int slot) {
        return slot >= 0 && slot < items.size() ? items.get(slot) : ItemStack.EMPTY;
    }

    @Override
    public void setStackInSlot(int slot, @NotNull ItemStack stack) {
        if (slot < 0 || slot >= items.size()) return;
        items.set(slot, stack);
        guardar();
    }

    @Override
    public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || slot < 0 || slot >= items.size() || !isItemValid(slot, stack)) return stack;
        ItemStack hay = items.get(slot);
        int limite = Math.min(getSlotLimit(slot), stack.getMaxStackSize());
        if (!hay.isEmpty()) {
            if (!ItemHandlerHelper.canItemStacksStack(stack, hay)) return stack;
            limite -= hay.getCount();
        }
        if (limite <= 0) return stack;
        boolean todo = stack.getCount() <= limite;
        if (!simulate) {
            if (hay.isEmpty()) items.set(slot, todo ? stack.copy() : ItemHandlerHelper.copyStackWithSize(stack, limite));
            else hay.grow(todo ? stack.getCount() : limite);
            guardar();
        }
        return todo ? ItemStack.EMPTY : ItemHandlerHelper.copyStackWithSize(stack, stack.getCount() - limite);
    }

    @Override
    public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (amount <= 0 || slot < 0 || slot >= items.size()) return ItemStack.EMPTY;
        if (mochila != null && !MochilaItem.puedeSacar(mochila, quien)) return ItemStack.EMPTY;
        ItemStack hay = items.get(slot);
        if (hay.isEmpty()) return ItemStack.EMPTY;
        int n = Math.min(amount, hay.getCount());
        if (simulate) return ItemHandlerHelper.copyStackWithSize(hay, n);
        ItemStack sale = hay.split(n);
        if (hay.isEmpty()) items.set(slot, ItemStack.EMPTY);
        guardar();
        return sale;
    }

    @Override
    public int getSlotLimit(int slot) {
        return 64;
    }

    @Override
    public boolean isItemValid(int slot, @NotNull ItemStack stack) {
        if (slot < 0 || slot >= layout.length) return false;
        return cabe(layout[slot].tipo(), stack);
    }

    // ------------------------------------------------------------------ filtros

    private static TagKey<Item> etiqueta(String tipo) {
        return ItemTags.create(new ResourceLocation(ImcraftProfesiones.MODID, "mochila/" + tipo));
    }

    private static String id(ItemStack st) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(st.getItem());
        return id == null ? "" : id.toString().toLowerCase(Locale.ROOT);
    }

    private static boolean tiene(String txt, java.util.List<String> palabras) {
        for (String p : palabras) if (txt.contains(p)) return true;
        return false;
    }

    /** ¿Este objeto cabe en un espacio de este tipo? */
    public static boolean cabe(Esp tipo, ItemStack st) {
        if (st.isEmpty()) return true;
        if (st.getItem() instanceof MochilaItem || st.getItem() instanceof BultoItem) return false;
        if (st.getItem() instanceof BlockItem bi && bi.getBlock() instanceof ShulkerBoxBlock) return false;
        return switch (tipo) {
            case NORMAL -> true;
            case HERRAMIENTA -> esHerramienta(st);
            case MEDICINA -> esMedicina(st);
            case ARMA_CORTA -> st.is(etiqueta("arma_corta")) || esPistola(st) || esMunicion(st)
                    || (st.getItem() instanceof ArmaItem a && a.tipo.equals("cuchillo"));
            case MUNICION -> esMunicion(st);
            case PAPEL -> esPapel(st);
            case TERMICA, RAPIDO, OCULTO -> true;
            case ARMA_LARGA -> esArmaLarga(st);
            case MOSQUETON -> esHerramienta(st);
            case CANTIMPLORA -> esBebida(st);
        };
    }

    public static boolean esHerramienta(ItemStack st) {
        Item it = st.getItem();
        if (st.is(etiqueta("herramienta")) || st.is(Tags.Items.TOOLS)) return true;
        if (it instanceof TieredItem || it instanceof ShearsItem || it instanceof FlintAndSteelItem || it instanceof FishingRodItem
                || it instanceof HerramientaDesarmeItem) return true;
        return tiene(id(st), java.util.List.of("wrench", "hammer", "screwdriver", "desarmador", "cizalla", "soplete", "saw", "sierra",
                "pliers", "pinzas", "llave", "martillo", "abrelatas", "piedra_afilar", "aguja", "needle", "tool"));
    }

    public static boolean esMedicina(ItemStack st) {
        if (st.is(etiqueta("medicina")) || st.getItem() instanceof MedicinaItem) return true;
        String id = id(st);
        return id.startsWith("firstaid:") || tiene(id, java.util.List.of("bandage", "venda", "medkit", "botiquin", "pill", "morphine",
                "splint", "ferula", "antibiot", "analgesic", "plaster", "curita", "syringe", "jeringa", "medicine", "medicina"));
    }

    public static boolean esMunicion(ItemStack st) {
        if (st.is(etiqueta("municion")) || st.getItem() instanceof ArrowItem) return true;
        return tiene(id(st), Mochilas.PALABRAS_MUNICION);
    }

    public static boolean esPapel(ItemStack st) {
        if (st.is(etiqueta("papel"))) return true;
        Item it = st.getItem();
        if (it instanceof net.minecraft.world.item.BookItem || it instanceof net.minecraft.world.item.WritableBookItem
                || it instanceof net.minecraft.world.item.WrittenBookItem || it instanceof net.minecraft.world.item.MapItem
                || it instanceof net.minecraft.world.item.EmptyMapItem || it instanceof com.imcraft.profesiones.item.LibritoItem
                || it instanceof com.imcraft.profesiones.item.MagazineItem || it instanceof com.imcraft.profesiones.item.SkillBookItem) return true;
        return tiene(id(st), java.util.List.of("paper", "papel", "book", "libro", "revista", "magazine", "map", "mapa", "diy_", "nota", "note"));
    }

    public static boolean esArmaLarga(ItemStack st) {
        Item it = st.getItem();
        if (st.is(etiqueta("arma_larga"))) return true;
        if (id(st).equals("tacz:modern_kinetic_gun")) return !esPistola(st);
        if (it instanceof net.minecraft.world.item.BowItem || it instanceof net.minecraft.world.item.CrossbowItem
                || it instanceof net.minecraft.world.item.TridentItem) return true;
        if (it instanceof ArmaItem a) return a.tipo.equals("lanza") || a.tipo.equals("machete") || a.tipo.equals("mazo") || a.tipo.equals("garrote");
        return it instanceof net.minecraft.world.item.SwordItem || tiene(id(st), java.util.List.of("rifle", "shotgun", "escopeta", "bat", "bate"));
    }

    public static boolean esBebida(ItemStack st) {
        Item it = st.getItem();
        if (st.is(etiqueta("bebida")) || it instanceof net.minecraft.world.item.PotionItem
                || it instanceof net.minecraft.world.item.HoneyBottleItem || it instanceof net.minecraft.world.item.MilkBucketItem) return true;
        return tiene(id(st), java.util.List.of("canteen", "cantimplora", "water", "agua", "bottle", "botella", "juice", "jugo", "drink"));
    }

    /** Pistola de TaCZ (por su GunId) o de otro mod (por el id). */
    public static boolean esPistola(ItemStack st) {
        String id = id(st);
        if (id.equals("tacz:modern_kinetic_gun")) {
            CompoundTag t = st.getTag();
            return t != null && tiene(t.getString("GunId").toLowerCase(Locale.ROOT), Mochilas.PALABRAS_PISTOLA);
        }
        return tiene(id, Mochilas.PALABRAS_PISTOLA);
    }
}
