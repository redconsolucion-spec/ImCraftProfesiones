package com.imcraft.profesiones.item;

import com.imcraft.profesiones.server.Peso;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** 5.4: báscula de baño. Clic derecho: tu peso exacto. */
public class BasculaItem extends Item {

    public BasculaItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack st = p.getItemInHand(hand);
        if (!level.isClientSide) {
            p.displayClientMessage(Component.literal(Peso.activo() ? Peso.leer(p) : "La báscula marca cero.").withStyle(ChatFormatting.AQUA), false);
            p.getCooldowns().addCooldown(this, 40);
        }
        return InteractionResultHolder.sidedSuccess(st, level.isClientSide);
    }
}
