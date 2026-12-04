package com.imcraft.profesiones.mochila;

import com.imcraft.profesiones.data.Mochilas;
import com.imcraft.profesiones.data.Mochilas.Esp;
import com.imcraft.profesiones.data.Mochilas.Mochila;
import com.imcraft.profesiones.server.CalidadEvents;
import com.imcraft.profesiones.server.EnsambleRecipe;
import com.imcraft.profesiones.server.SkillData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 5.13.1: una mochila. Clic derecho: abrirla. Shift + clic derecho al aire: ponértela (espacio de espalda de Curios).
 * Shift + clic derecho en un bloque: dejarla en el piso. Puesta, se abre con la tecla (B). Lo de adentro vive en su NBT
 * ({@link MochilaInventario}) y también se ofrece como capacidad ITEM_HANDLER para el almacenamiento.
 */
public class MochilaItem extends Item implements ICurioItem {

    public static final String CURIO = "back";

    public final Mochila def;

    public MochilaItem(Mochila def, Properties props) {
        super(props.stacksTo(1).durability(def.durabilidad()));
        this.def = def;
    }

    // ------------------------------------------------------------------ datos

    @Nullable
    public static Mochila def(ItemStack st) {
        return st.getItem() instanceof MochilaItem m ? m.def : null;
    }

    /** Los espacios: normales ("b.i"), especiales ("x.i") y los de las mejoras, en el orden de {@link Mochilas#MEJORAS}. */
    public static Mochilas.Espacio[] layout(ItemStack st) {
        return layout(st, true);
    }

    /** {@code ocultos} = false: sin los del doble fondo (quien revisa una mochila tirada que no es suya). */
    public static Mochilas.Espacio[] layout(ItemStack st, boolean ocultos) {
        Mochila d = def(st);
        if (d == null) return new Mochilas.Espacio[0];
        List<Mochilas.Espacio> l = new ArrayList<>();
        for (int i = 0; i < d.espacios(); i++) l.add(new Mochilas.Espacio(Esp.NORMAL, "b." + i));
        for (int i = 0; i < d.extra(); i++) l.add(new Mochilas.Espacio(d.tipoExtra(), "x." + i));
        List<String> mej = mejoras(st);
        for (Mochilas.Mejora m : Mochilas.MEJORAS.values()) {
            if (m.tipo() == null || (m.tipo() == Esp.OCULTO && !ocultos)) continue;
            int veces = 0;
            for (String x : mej) if (x.equals(m.clave())) veces++;
            for (int v = 1; v <= veces; v++) {
                String g = m.max() > 1 ? m.clave() + v : m.clave();
                for (int i = 0; i < m.n(); i++) l.add(new Mochilas.Espacio(m.tipo(), g + "." + i));
            }
        }
        return l.toArray(new Mochilas.Espacio[0]);
    }

    public static CompoundTag datos(ItemStack st) {
        return st.getOrCreateTagElement(MochilaInventario.TAG);
    }

    /** Candado (5.13.4): solo el dueño y su red (que pasa el UUID del dueño) sacan cosas. Sin candado, cualquiera. */
    public static boolean puedeSacar(ItemStack st, @Nullable UUID quien) {
        CompoundTag t = st.getTagElement(MochilaInventario.TAG);
        if (t == null || !t.hasUUID("dueno") || !mejoras(st).contains("candado")) return true;
        return quien != null && quien.equals(t.getUUID("dueno"));
    }

    @Nullable
    public static UUID dueno(ItemStack st) {
        CompoundTag t = st.getTagElement(MochilaInventario.TAG);
        return t != null && t.hasUUID("dueno") ? t.getUUID("dueno") : null;
    }

    public static boolean rota(ItemStack st) {
        return st.isDamageableItem() && st.getDamageValue() >= st.getMaxDamage() - 1;
    }

    /** Se gasta sin desaparecer: al llegar al tope queda rota (no se abre) hasta que la parchen. */
    public static void gastar(ItemStack st, int n, @Nullable Player p) {
        if (!st.isDamageableItem() || n <= 0) return;
        if (tieneMejora(st, "fondo") && (p == null || p.getRandom().nextBoolean())) return; // 5.13.4: se gasta la mitad
        boolean antes = rota(st);
        st.setDamageValue(Math.min(st.getMaxDamage() - 1, st.getDamageValue() + n));
        if (!antes && rota(st) && p != null) {
            p.displayClientMessage(Component.literal("¡Se rompió tu " + st.getHoverName().getString()
                    + "! Se le van a caer cosas: párchala o envuélvela en una bolsa o sábana.").withStyle(ChatFormatting.RED), false);
            p.level().playSound(null, p.blockPosition(), SoundEvents.WOOL_BREAK, SoundSource.PLAYERS, 1f, 0.6f);
        }
    }

    public static int ocupados(ItemStack st) {
        CompoundTag t = st.getTagElement(MochilaInventario.TAG);
        return t == null ? 0 : t.getCompound("inv").size();
    }

    public static int agua(ItemStack st) {
        CompoundTag t = st.getTagElement(MochilaInventario.TAG);
        return t == null ? 0 : t.getInt("agua");
    }

    public static boolean aguaPura(ItemStack st) {
        CompoundTag t = st.getTagElement(MochilaInventario.TAG);
        return t != null && t.getBoolean("pura");
    }

    /** Agrega tragos al depósito; si entra agua sucia, todo queda sucio. */
    public static int llenar(ItemStack st, int tragos, boolean pura) {
        CompoundTag t = datos(st);
        int hay = t.getInt("agua");
        int entra = Math.min(tragos, Mochilas.TRAGOS - hay);
        if (entra <= 0) return 0;
        t.putBoolean("pura", (hay == 0 || t.getBoolean("pura")) && pura);
        t.putInt("agua", hay + entra);
        return entra;
    }

    // ------------------------------------------------------------------ mejoras (5.13.2)

    public static List<String> mejoras(ItemStack st) {
        List<String> l = new ArrayList<>();
        CompoundTag t = st.getTagElement(MochilaInventario.TAG);
        if (t == null) return l;
        net.minecraft.nbt.ListTag lt = t.getList("mej", net.minecraft.nbt.Tag.TAG_STRING);
        for (int i = 0; i < lt.size(); i++) l.add(lt.getString(i));
        return l;
    }

    public static void ponerMejoras(ItemStack st, List<String> l) {
        net.minecraft.nbt.ListTag lt = new net.minecraft.nbt.ListTag();
        for (String x : l) lt.add(net.minecraft.nbt.StringTag.valueOf(x));
        datos(st).put("mej", lt);
    }

    public static boolean tieneMejora(ItemStack st, String clave) {
        Mochila d = def(st);
        if (d != null && d.armazon() && clave.equals("armazon")) return true;
        return mejoras(st).contains(clave);
    }

    /** ¿Se le puede coser esta mejora? null = sí; si no, por qué. */
    @Nullable
    public static String noAdmite(ItemStack st, Mochilas.Mejora m) {
        Mochila d = def(st);
        if (d == null) return "no es mochila";
        if (d.mejoras() == 0) return "la bolsa de trapos no admite mejoras";
        int veces = 0;
        for (String x : mejoras(st)) if (x.equals(m.clave())) veces++;
        if (veces >= m.max() || (m.clave().equals("armazon") && d.armazon())) return "ya la tiene";
        if (m.grandes() && d.mejoras() < 3) return "solo va en mochilas grandes";
        if (!m.solo().isEmpty() && !m.solo().contains(d.id())) return "no va en esta mochila";
        if (!m.choca().isEmpty() && tieneMejora(st, m.choca()))
            return "choca con " + Mochilas.MEJORAS.get(m.choca()).nombre().toLowerCase() + " (van del mismo lado)";
        if (m.espacio()) {
            int usados = 0;
            for (String x : mejoras(st)) {
                Mochilas.Mejora mm = Mochilas.MEJORAS.get(x);
                if (mm != null && mm.espacio()) usados++;
            }
            if (usados >= d.mejoras()) return "ya no tiene espacios de mejora";
        }
        return null;
    }

    /** Lo que pesa la mochila puesta se multiplica por esto (las de peso se combinan multiplicando). */
    public static double factorPeso(ItemStack st) {
        double f = 1;
        for (Mochilas.Mejora m : Mochilas.MEJORAS.values()) if (m.menos() > 0 && tieneMejora(st, m.clave())) f *= 1 - m.menos();
        return f;
    }

    // ------------------------------------------------------------------ calidad y durabilidad

    @Override
    public int getMaxDamage(ItemStack st) {
        int c = CalidadEvents.calidad(st);
        double f = c < 0 ? 1.0 : Mochilas.DURA_CALIDAD[Math.max(0, Math.min(4, c))];
        return Math.max(10, (int) Math.round(def.durabilidad() * f));
    }

    @Override
    public boolean isValidRepairItem(ItemStack st, ItemStack material) {
        return false; // se parcha en la cuadrícula (MochilaRecipe)
    }

    @Override
    public boolean isEnchantable(ItemStack st) {
        return false;
    }

    @Override
    public void onCraftedBy(ItemStack st, Level level, Player p) {
        if (level.isClientSide || st.getTag() != null && (st.getTag().contains(EnsambleRecipe.CALIDAD) || st.getTag().contains(MochilaInventario.TAG))) return;
        int lv = SkillData.level(p, "costura");
        int cal = lv < 2 ? 1 : lv < 5 ? 2 : lv < 8 ? 3 : 4;
        st.getOrCreateTag().putInt(EnsambleRecipe.CALIDAD, cal);
    }

    // ------------------------------------------------------------------ usar

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack st = p.getItemInHand(hand);
        // La de hidratación se llena en el agua (sucia)
        if (def.id().equals("hidratacion") && !p.isShiftKeyDown()) {
            BlockHitResult hit = getPlayerPOVHitResult(level, p, ClipContext.Fluid.SOURCE_ONLY);
            if (hit.getType() == HitResult.Type.BLOCK && level.getFluidState(hit.getBlockPos()).is(FluidTags.WATER)) {
                if (!level.isClientSide) {
                    int n = llenar(st, Mochilas.TRAGOS, false);
                    p.displayClientMessage(Component.literal(n > 0 ? "Llenaste el depósito (agua sin purificar)." : "El depósito ya está lleno.")
                            .withStyle(ChatFormatting.GRAY), true);
                    if (n > 0) level.playSound(null, p.blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 1f, 1f);
                }
                return InteractionResultHolder.sidedSuccess(st, level.isClientSide);
            }
        }
        if (level.isClientSide) return InteractionResultHolder.success(st);
        ServerPlayer sp = (ServerPlayer) p;
        if (p.isShiftKeyDown()) {
            if (ponerse(sp, st)) {
                p.setItemInHand(hand, ItemStack.EMPTY);
                level.playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 1f, 1f);
            } else {
                p.displayClientMessage(Component.literal("Ya traes una mochila puesta.").withStyle(ChatFormatting.GRAY), true);
            }
            return InteractionResultHolder.consume(st);
        }
        MochilaMenu.abrir(sp, hand == InteractionHand.MAIN_HAND ? MochilaMenu.MANO : MochilaMenu.OTRA_MANO, null);
        return InteractionResultHolder.consume(st);
    }

    /** Shift + clic derecho en un bloque: dejarla en el piso. */
    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Player p = ctx.getPlayer();
        if (p == null || !p.isShiftKeyDown()) return InteractionResult.PASS;
        Level level = ctx.getLevel();
        BlockPlaceContext bpc = new BlockPlaceContext(ctx);
        if (!bpc.canPlace()) return InteractionResult.FAIL;
        BlockPos pos = bpc.getClickedPos();
        BlockState bs = MochilaRegistro.BLOQUE.get().defaultBlockState()
                .setValue(MochilaBlock.FACING, p.getDirection().getOpposite());
        if (ctx.getClickedFace() != Direction.UP && !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP))
            return InteractionResult.FAIL;
        if (!level.isClientSide) {
            level.setBlock(pos, bs, 3);
            if (level.getBlockEntity(pos) instanceof MochilaBlockEntity be) {
                ItemStack st = ctx.getItemInHand();
                be.poner(st.copy());
                st.shrink(1);
            }
            level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 1f, 0.9f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Ponerla en la espalda si está libre. */
    public static boolean ponerse(ServerPlayer p, ItemStack st) {
        return CuriosApi.getCuriosInventory(p).resolve().flatMap(h -> h.getStacksHandler(CURIO)).map(sh -> {
            var stacks = sh.getStacks();
            for (int i = 0; i < stacks.getSlots(); i++) {
                if (stacks.getStackInSlot(i).isEmpty()) {
                    stacks.setStackInSlot(i, st.copy());
                    return true;
                }
            }
            return false;
        }).orElse(false);
    }

    /** La mochila que traes en la espalda (la misma pila, no una copia), o vacía. */
    public static ItemStack puesta(Player p) {
        return CuriosApi.getCuriosInventory(p).resolve().flatMap(h -> h.getStacksHandler(CURIO)).map(sh -> {
            var stacks = sh.getStacks();
            for (int i = 0; i < stacks.getSlots(); i++)
                if (stacks.getStackInSlot(i).getItem() instanceof MochilaItem) return stacks.getStackInSlot(i);
            return ItemStack.EMPTY;
        }).orElse(ItemStack.EMPTY);
    }

    // ------------------------------------------------------------------ Curios

    @Override
    public boolean canEquip(SlotContext ctx, ItemStack st) {
        return CURIO.equals(ctx.identifier());
    }

    @Override
    public boolean canEquipFromUse(SlotContext ctx, ItemStack st) {
        return false; // el clic derecho abre; Shift + clic derecho la pone (ver use)
    }

    // ------------------------------------------------------------------ capacidad (almacenamiento, tolvas)

    @Override
    public @Nullable ICapabilityProvider initCapabilities(ItemStack st, @Nullable CompoundTag nbt) {
        return new ICapabilityProvider() {
            @Override
            public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
                if (cap != ForgeCapabilities.ITEM_HANDLER) return LazyOptional.empty();
                return LazyOptional.of(() -> MochilaInventario.de(st, null)).cast();
            }
        };
    }

    // ------------------------------------------------------------------ texto

    @Override
    public void appendHoverText(ItemStack st, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        String esp = def.espacios() + (def.extra() > 0 ? " + " + def.extra() + " (" + def.tipoExtra().texto.toLowerCase() + ")" : "");
        tip.add(Component.literal("Espacios: " + esp + " · ocupados " + ocupados(st)).withStyle(ChatFormatting.GRAY));
        if (def.mejoras() > 0) tip.add(Component.literal("Espacios de mejora: " + def.mejoras()).withStyle(ChatFormatting.DARK_GRAY));
        if (def.armazon()) tip.add(Component.literal("Armazón de aluminio de fábrica").withStyle(ChatFormatting.DARK_GRAY));
        for (String x : mejoras(st)) {
            Mochilas.Mejora m = Mochilas.MEJORAS.get(x);
            if (m != null) tip.add(Component.literal("+ " + m.nombre()).withStyle(ChatFormatting.DARK_AQUA));
        }
        double f = factorPeso(st);
        if (f < 0.999) tip.add(Component.literal("Puesta pesa " + Math.round((1 - f) * 100) + " % menos").withStyle(ChatFormatting.DARK_AQUA));
        if (!def.nota().isEmpty()) tip.add(Component.literal(def.nota()).withStyle(ChatFormatting.DARK_GRAY));
        if (def.id().equals("hidratacion")) {
            int a = agua(st);
            tip.add(Component.literal("Depósito: " + a + "/" + Mochilas.TRAGOS + " tragos" + (a > 0 ? (aguaPura(st) ? " (purificada)" : " (sin purificar)") : ""))
                    .withStyle(ChatFormatting.AQUA));
        }
        if (rota(st)) tip.add(Component.literal("ROTA: se le caen cosas. Párchala con " + nombreParche() + " + hilo, o envuélvela en una bolsa o sábana")
                .withStyle(ChatFormatting.RED));
        tip.add(Component.literal("Clic derecho: abrir · Shift + clic derecho: ponértela o dejarla en el piso").withStyle(ChatFormatting.DARK_GRAY));
    }

    public String nombreParche() {
        return switch (def.parche()) {
            case "trapo" -> "trapos";
            case "madera" -> "palos";
            case "militar" -> "retales militares";
            default -> "retales de " + def.parche();
        };
    }
}
