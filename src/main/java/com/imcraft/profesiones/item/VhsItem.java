package com.imcraft.profesiones.item;

import com.imcraft.profesiones.data.Temas;
import com.imcraft.profesiones.server.Videos;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Casete VHS con un video de un tema: se pone en una tele con corriente; lo aprenden todos los que lo vean. */
public class VhsItem extends Item {

    public final String tema;

    public VhsItem(String tema, Properties props) {
        super(props.stacksTo(1));
        this.tema = tema;
    }

    @Override
    public Component getName(ItemStack st) {
        return Component.literal("Video VHS: " + Temas.tema(tema).nombre);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (!Videos.esTele(ctx.getLevel().getBlockState(ctx.getClickedPos()))) return InteractionResult.PASS;
        if (ctx.getPlayer() instanceof ServerPlayer p) Videos.poner(p, ctx.getClickedPos(), tema);
        return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack st, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Clic derecho a una tele con corriente (red o generador)").withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("Lo aprenden todos los que estén viendo; dura 30 s").withStyle(ChatFormatting.DARK_GRAY));
    }
}
