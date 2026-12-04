package com.imcraft.profesiones.item;

import com.imcraft.profesiones.server.Aceite;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Garrafa vacía (5.15.3a): clic derecho con 10 botellas de biodiésel en el inventario la llena (te devuelve las botellas). */
public class GarrafaItem extends Item {

    public GarrafaItem(Properties p) {
        super(p);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level l, Player pl, InteractionHand hand) {
        ItemStack st = pl.getItemInHand(hand);
        if (l.isClientSide || !(pl instanceof ServerPlayer p)) return InteractionResultHolder.sidedSuccess(st, l.isClientSide);
        Item bio = Aceite.item("biodiesel"), llena = Aceite.item("garrafa_biodiesel");
        if (bio == null || llena == null) return InteractionResultHolder.pass(st);
        var inv = p.getInventory();
        int hay = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(bio)) hay += inv.getItem(i).getCount();
        if (hay < 10) {
            p.displayClientMessage(Component.literal("Para llenarla necesitas 10 botellas de biodiésel (tienes " + hay + ").")
                    .withStyle(ChatFormatting.GRAY), true);
            return InteractionResultHolder.fail(st);
        }
        int falta = 10;
        for (int i = 0; i < inv.getContainerSize() && falta > 0; i++) {
            ItemStack x = inv.getItem(i);
            if (!x.is(bio)) continue;
            int q = Math.min(falta, x.getCount());
            x.shrink(q);
            falta -= q;
        }
        st.shrink(1);
        ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(Items.GLASS_BOTTLE, 10));
        ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(llena));
        l.playSound(null, p.blockPosition(), SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 0.8F, 1.1F);
        p.displayClientMessage(Component.literal("Llenaste la garrafa con 10 L de biodiésel.").withStyle(ChatFormatting.GREEN), true);
        return InteractionResultHolder.consume(st);
    }

    @Override
    public void appendHoverText(ItemStack st, @Nullable Level l, List<Component> tip, TooltipFlag f) {
        tip.add(Component.literal("Clic derecho con 10 botellas de biodiésel en el inventario: llenarla.").withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("Shift + clic en el generador: sacar 10 L de diésel.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
