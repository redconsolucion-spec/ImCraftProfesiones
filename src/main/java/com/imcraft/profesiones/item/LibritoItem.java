package com.imcraft.profesiones.item;

import com.imcraft.profesiones.data.Temas;
import com.imcraft.profesiones.server.Conocimiento;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Librito «Hágalo usted mismo»: teoría básica de un tema (en la práctica todavía sale mal seguido). */
public class LibritoItem extends Item {

    public final String tema;

    public LibritoItem(String tema, Properties props) {
        super(props.stacksTo(1));
        this.tema = tema;
    }

    @Override
    public Component getName(ItemStack st) {
        return Component.literal("Hágalo usted mismo: " + Temas.tema(tema).nombre);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack st = p.getItemInHand(hand);
        if (Conocimiento.teoria(p, tema) >= 1) {
            if (!level.isClientSide) p.displayClientMessage(Component.literal("Ya sabes lo que dice este librito.").withStyle(ChatFormatting.YELLOW), true);
            return InteractionResultHolder.fail(st);
        }
        level.playSound(p, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1F, 1.1F);
        p.startUsingItem(hand);
        return InteractionResultHolder.consume(st);
    }

    @Override
    public int getUseDuration(ItemStack st) {
        return 100;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack st) {
        return UseAnim.NONE;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack st, Level level, LivingEntity e) {
        if (!level.isClientSide && e instanceof ServerPlayer p && Conocimiento.aprenderTeoria(p, tema, 1)) {
            level.playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.4F, 1.6F);
            p.sendSystemMessage(Component.literal("Leíste lo básico de " + Temas.tema(tema).nombre
                    + ". En la práctica todavía te va a salir mal seguido.").withStyle(ChatFormatting.GREEN));
        }
        return st;
    }

    @Override
    public void appendHoverText(ItemStack st, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal("Teoría básica: fallas menos y aprendes más rápido").withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("Clic derecho sostenido para leer").withStyle(ChatFormatting.DARK_GRAY));
    }
}
