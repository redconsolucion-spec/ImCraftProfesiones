package com.imcraft.profesiones.almacen;

import com.imcraft.profesiones.config.KitConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 5.18: terminal de mano. Shift + clic en una terminal de red la liga; clic derecho abre esa red a distancia (misma
 * dimensión, hasta {@code terminal_mano_distancia} bloques, con la terminal cargada). Cada vez que se abre gasta un uso;
 * una pila da {@code terminal_mano_usos_pila} usos (la toma sola del inventario).
 */
public class TerminalManoItem extends Item {

    public static final String TAG = "imcraft_tmano";

    public TerminalManoItem(Properties p) {
        super(p);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Player p = ctx.getPlayer();
        if (p == null || !p.isShiftKeyDown() || !(ctx.getLevel().getBlockState(ctx.getClickedPos()).getBlock() instanceof TerminalRedBlock))
            return InteractionResult.PASS;
        if (ctx.getLevel().isClientSide) return InteractionResult.SUCCESS;
        CompoundTag t = ctx.getItemInHand().getOrCreateTagElement(TAG);
        BlockPos pos = ctx.getClickedPos();
        t.putLong("pos", pos.asLong());
        t.putString("dim", ctx.getLevel().dimension().location().toString());
        ctx.getLevel().playSound(null, pos, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 0.6F, 1.6F);
        p.displayClientMessage(Component.literal("Terminal de mano ligada a esta red.").withStyle(ChatFormatting.GREEN), true);
        return InteractionResult.CONSUME;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand hand) {
        ItemStack st = p.getItemInHand(hand);
        if (p.isShiftKeyDown()) return InteractionResultHolder.pass(st);
        if (l.isClientSide) return InteractionResultHolder.success(st);
        CompoundTag t = st.getTagElement(TAG);
        if (t == null || !t.contains("pos")) {
            msg(p, "Primero lígala: Shift + clic en una terminal de red.", ChatFormatting.GRAY);
            return InteractionResultHolder.consume(st);
        }
        BlockPos pos = BlockPos.of(t.getLong("pos"));
        int d = KitConfig.settings().terminal_mano_distancia;
        if (!l.dimension().location().toString().equals(t.getString("dim")) || p.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > (double) d * d
                || !l.isLoaded(pos)) {
            msg(p, "Sin señal: estás muy lejos de la terminal de red (" + d + " bloques).", ChatFormatting.RED);
            return InteractionResultHolder.consume(st);
        }
        if (!(l.getBlockState(pos).getBlock() instanceof TerminalRedBlock)) {
            msg(p, "La terminal de red ya no está.", ChatFormatting.RED);
            return InteractionResultHolder.consume(st);
        }
        int usos = t.getInt("usos");
        if (usos <= 0 && !p.getAbilities().instabuild) {
            boolean pila = false;
            for (ItemStack x : p.getInventory().items)
                if (x.is(com.imcraft.profesiones.mochila.MochilaRegistro.PILAS.get())) {
                    x.shrink(1);
                    pila = true;
                    break;
                }
            if (!pila) {
                msg(p, "La terminal de mano no tiene pilas.", ChatFormatting.GRAY);
                return InteractionResultHolder.consume(st);
            }
            usos = KitConfig.settings().terminal_mano_usos_pila;
        }
        if (!p.getAbilities().instabuild) t.putInt("usos", usos - 1);
        RedMenu.abrir((ServerPlayer) p, pos, true);
        l.playSound(null, p.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.4F, 1.8F);
        return InteractionResultHolder.consume(st);
    }

    @Override
    public void appendHoverText(ItemStack st, @Nullable Level l, List<Component> out, TooltipFlag f) {
        CompoundTag t = st.getTagElement(TAG);
        if (t != null && t.contains("pos")) {
            BlockPos p = BlockPos.of(t.getLong("pos"));
            out.add(Component.literal("Ligada a la terminal de red en " + p.getX() + " " + p.getY() + " " + p.getZ()).withStyle(ChatFormatting.GRAY));
            out.add(Component.literal("Usos de la pila: " + t.getInt("usos")).withStyle(ChatFormatting.DARK_GRAY));
        } else out.add(Component.literal("Shift + clic en una terminal de red para ligarla.").withStyle(ChatFormatting.GRAY));
        out.add(Component.literal("Clic derecho: abrir la red (gasta pilas).").withStyle(ChatFormatting.DARK_GRAY));
    }

    private static void msg(Player p, String s, ChatFormatting c) {
        p.displayClientMessage(Component.literal(s).withStyle(c), true);
    }
}
