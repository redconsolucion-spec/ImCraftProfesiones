package com.imcraft.profesiones.item;

import com.imcraft.profesiones.block.energia.AnemometroBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Anemómetro de mano (5.15.1): clic derecho y mide el viento donde estás parado (actual, si sube o baja, y qué daría un molino). */
public class AnemometroItem extends Item {

    public AnemometroItem(Properties p) {
        super(p);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level lvl, Player pl, InteractionHand hand) {
        if (lvl instanceof ServerLevel sl && pl instanceof ServerPlayer p) {
            sl.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.PLAYERS, 0.3F, 2F);
            AnemometroBlock.leer(sl, p, p.blockPosition());
            p.getCooldowns().addCooldown(this, 20);
        }
        return InteractionResultHolder.sidedSuccess(pl.getItemInHand(hand), lvl.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack st, @Nullable Level lvl, List<Component> tip, TooltipFlag f) {
        tip.add(Component.literal("Clic derecho: mide el viento aquí y dice si va a subir o a bajar.").withStyle(ChatFormatting.GRAY));
    }
}
