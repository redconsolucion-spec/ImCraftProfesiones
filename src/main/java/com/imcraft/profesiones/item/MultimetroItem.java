package com.imcraft.profesiones.item;

import com.imcraft.profesiones.block.energia.EnergiaBlockEntity;
import com.imcraft.profesiones.block.energia.EnergiaTipo;
import com.imcraft.profesiones.server.RedElectrica;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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
import java.util.Locale;

/**
 * Multímetro (5.15.0): clic en un bloque (o al aire) y dice cuánto producen y gastan los aparatos de la zona (12 bloques),
 * los generadores y las baterías. Sobre una fuente casera o un aparato, también lo de ese.
 */
public class MultimetroItem extends Item {

    public MultimetroItem(Properties p) {
        super(p);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (ctx.getLevel() instanceof ServerLevel sl && ctx.getPlayer() instanceof ServerPlayer p) medir(sl, p, ctx.getClickedPos(), true);
        return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level lvl, Player pl, InteractionHand hand) {
        if (lvl instanceof ServerLevel sl && pl instanceof ServerPlayer p) medir(sl, p, p.blockPosition(), false);
        return InteractionResultHolder.sidedSuccess(pl.getItemInHand(hand), lvl.isClientSide);
    }

    private static void medir(ServerLevel l, ServerPlayer p, BlockPos pos, boolean bloque) {
        l.playSound(null, pos, SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 0.4F, 2F);
        p.sendSystemMessage(Component.literal("— Multímetro —").withStyle(ChatFormatting.GOLD));
        if (bloque && l.getBlockState(pos).getBlock() instanceof com.imcraft.profesiones.block.generador.GeneradorBlock
                && l.getBlockEntity(com.imcraft.profesiones.block.generador.GeneradorBlock.principal(pos, l.getBlockState(pos)))
                instanceof com.imcraft.profesiones.block.generador.GeneradorBlockEntity g) {   // 5.15.2
            for (String s : g.estado()) p.sendSystemMessage(Component.literal(s).withStyle(ChatFormatting.AQUA));
        } else if (bloque && l.getBlockEntity(pos) instanceof EnergiaBlockEntity b) {
            p.sendSystemMessage(Component.literal(b.estadoTexto()).withStyle(ChatFormatting.AQUA));
            if (b.tipo() == EnergiaTipo.MOLINO_VIENTO)
                p.sendSystemMessage(Component.literal(String.format(Locale.ROOT, "Lugar: bioma ×%.1f, %d obstáculos cerca (×%.2f en total)%s",
                        b.bioma(l), b.obstaculos(l), b.lugar(l), l.isRaining() ? ", lluvia ×1.2" : "")).withStyle(ChatFormatting.GRAY));
        } else if (bloque) {
            var c = RedElectrica.consumos(l).get(pos.asLong());
            if (c != null) p.sendSystemMessage(Component.literal(String.format(Locale.ROOT, "%s: gasta %.2f u/s · %s", c.nombre, c.us,
                    c.ok ? "con luz" : "SIN LUZ")).withStyle(c.ok ? ChatFormatting.AQUA : ChatFormatting.RED));
        }
        for (String s : RedElectrica.resumen(l, pos)) p.sendSystemMessage(Component.literal(s).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void appendHoverText(ItemStack st, @Nullable Level lvl, List<Component> l, TooltipFlag f) {
        l.add(Component.literal("Clic en un bloque o al aire: producción, consumo y baterías de la zona (12 bloques).")
                .withStyle(ChatFormatting.GRAY));
    }
}
