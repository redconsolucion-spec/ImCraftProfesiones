package com.imcraft.profesiones.item;

import com.imcraft.profesiones.server.Sal;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** 5.5: brújula de sal. Clic derecho: hacia dónde está el yacimiento de sal más cercano y qué tan hondo. */
public class BrujulaSalItem extends Item {

    public BrujulaSalItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack st = p.getItemInHand(hand);
        if (level instanceof ServerLevel sl) {
            p.displayClientMessage(Sal.leerBrujula(sl, p), false);
            p.getCooldowns().addCooldown(this, 60);
            st.hurtAndBreak(1, p, x -> x.broadcastBreakEvent(hand));
        }
        return InteractionResultHolder.sidedSuccess(st, level.isClientSide);
    }
}
