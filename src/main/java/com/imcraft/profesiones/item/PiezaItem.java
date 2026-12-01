package com.imcraft.profesiones.item;

import com.imcraft.profesiones.data.Fragua;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Pieza vaciada en la fragua (hoja, cabeza de hacha, placa...). Sale al rojo vivo: se templa metiéndola en agua
 * (clic derecho al agua o a un caldero con agua). Si se enfría sola queda frágil. Luego se ensambla en el yunque.
 * NBT: metal, calidad (0-4), caliente (tick del mundo hasta el que sigue caliente), templada, fragil.
 */
public class PiezaItem extends Item {

    public final String forma;
    public static final String TAG = "imcraft_pieza";

    public PiezaItem(String forma, Properties props) {
        super(props.stacksTo(com.imcraft.profesiones.data.Fragua.HERRAMIENTA.containsKey(forma) ? 1 : 16));
        this.forma = forma;
    }

    public static CompoundTag datos(ItemStack st) {
        return st.getOrCreateTagElement(TAG);
    }

    public static String metal(ItemStack st) {
        CompoundTag t = st.getTagElement(TAG);
        return t != null && t.contains("metal") ? t.getString("metal") : "hierro";
    }

    public static int calidad(ItemStack st) {
        CompoundTag t = st.getTagElement(TAG);
        return t != null && t.contains("calidad") ? t.getInt("calidad") : 2;
    }

    public static boolean caliente(ItemStack st, Level level) {
        CompoundTag t = st.getTagElement(TAG);
        return t != null && t.getLong("caliente") > level.getGameTime();
    }

    public static ItemStack crear(PiezaItem item, String metal, int calidad, long calienteHasta) {
        return crear(item, metal, calidad, calienteHasta, 1);
    }

    public static ItemStack crear(PiezaItem item, String metal, int calidad, long calienteHasta, int cantidad) {
        ItemStack st = new ItemStack(item, cantidad);
        CompoundTag t = datos(st);
        t.putString("metal", metal);
        t.putInt("calidad", calidad);
        t.putLong("caliente", calienteHasta);
        return st;
    }

    @Override
    public void inventoryTick(ItemStack st, Level level, Entity e, int slot, boolean selected) {
        if (level.isClientSide || !(e instanceof ServerPlayer p)) return;
        CompoundTag t = st.getTagElement(TAG);
        if (t == null || t.getLong("caliente") == 0) return;
        long now = level.getGameTime();
        if (t.getLong("caliente") > now) {
            // En la mano sin guantes de cuero quema
            if (selected && now % 40 == 0 && !com.imcraft.profesiones.server.Riesgos.trae(p, List.of("imcraftprof:guantes_cuero"))) {
                p.hurt(p.damageSources().hotFloor(), 1.0F);
                p.displayClientMessage(Component.literal("¡Quema! Agárrala con guantes de cuero.").withStyle(ChatFormatting.RED), true);
            }
        } else {
            t.putLong("caliente", 0);
            if (!t.getBoolean("templada")) {
                t.putBoolean("fragil", true);
                p.displayClientMessage(Component.literal("La pieza se enfrió sin templar: quedó frágil.").withStyle(ChatFormatting.GOLD), true);
            }
        }
    }

    private static boolean templar(ItemStack st, Level level, Player p, BlockPos pos) {
        if (!caliente(st, level)) {
            if (!level.isClientSide) p.displayClientMessage(Component.literal("Ya está fría; se templa recién vaciada.").withStyle(ChatFormatting.YELLOW), true);
            return false;
        }
        if (!level.isClientSide) {
            CompoundTag t = datos(st);
            t.putBoolean("templada", true);
            t.putLong("caliente", 0);
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 1.0F, 1.0F);
            if (level instanceof ServerLevel sl) sl.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 12, 0.3, 0.2, 0.3, 0.02);
            p.displayClientMessage(Component.literal("¡Templada! Ahora ensámblala en el yunque.").withStyle(ChatFormatting.GREEN), true);
        }
        return true;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        BlockState st = ctx.getLevel().getBlockState(ctx.getClickedPos());
        if (ctx.getPlayer() != null && st.getBlock() instanceof LayeredCauldronBlock && st.hasProperty(LayeredCauldronBlock.LEVEL)
                && st.is(net.minecraft.world.level.block.Blocks.WATER_CAULDRON)) {
            if (templar(ctx.getItemInHand(), ctx.getLevel(), ctx.getPlayer(), ctx.getClickedPos())) {
                if (!ctx.getLevel().isClientSide) LayeredCauldronBlock.lowerFillLevel(st, ctx.getLevel(), ctx.getClickedPos());
                return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide);
            }
            return InteractionResult.FAIL;
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack st = p.getItemInHand(hand);
        BlockHitResult hit = getPlayerPOVHitResult(level, p, ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() == HitResult.Type.BLOCK && level.getFluidState(hit.getBlockPos()).is(FluidTags.WATER)) {
            return templar(st, level, p, hit.getBlockPos()) ? InteractionResultHolder.sidedSuccess(st, level.isClientSide)
                    : InteractionResultHolder.fail(st);
        }
        return InteractionResultHolder.pass(st);
    }

    @Override
    public Component getName(ItemStack st) {
        Fragua.Metal m = Fragua.METALES.get(metal(st));
        String n = Fragua.NOMBRE_FORMA.getOrDefault(forma, forma);
        return Component.literal(Character.toUpperCase(n.charAt(0)) + n.substring(1) + " de " + (m != null ? m.nombre().toLowerCase() : "metal"));
    }

    @Override
    public void appendHoverText(ItemStack st, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        int c = calidad(st);
        tooltip.add(Component.literal("Calidad: " + Fragua.CALIDAD[Math.max(0, Math.min(4, c))])
                .withStyle(s -> s.withColor(Fragua.COLOR_CALIDAD[Math.max(0, Math.min(4, c))])));
        CompoundTag t = st.getTagElement(TAG);
        if (level != null && caliente(st, level)) tooltip.add(Component.literal("¡Al rojo vivo! Témplala en agua").withStyle(ChatFormatting.RED));
        else if (t != null && t.getBoolean("templada")) tooltip.add(Component.literal("Templada").withStyle(ChatFormatting.AQUA));
        else if (t != null && t.getBoolean("fragil")) tooltip.add(Component.literal("Frágil: se enfrió sin templar").withStyle(ChatFormatting.GOLD));
        String uso = switch (forma) {
            case "placa" -> "Yunque: armaduras, cubeta, caldero, puerta, trampilla, tolva, yunque, linterna";
            case "varilla" -> "Yunque: 6 = 16 barrotes; 6 + palo = 16 rieles. Para refuerzos de autos";
            case "tubo", "pua" -> "Para refuerzos de autos y el chasis";
            default -> "Ensámblala en el yunque con 1 o 2 palos (y cuero, hilo o trapo para amarrar)";
        };
        tooltip.add(Component.literal(uso).withStyle(ChatFormatting.DARK_GRAY));
    }
}
