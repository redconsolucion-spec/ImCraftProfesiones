package com.imcraft.profesiones.item;

import com.imcraft.profesiones.data.Book;
import com.imcraft.profesiones.data.Books;
import com.imcraft.profesiones.data.ClientCache;
import com.imcraft.profesiones.server.PlayerData;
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

/** Libro de habilidad: clic derecho durante 3 segundos para leerlo. No se gasta. */
public class SkillBookItem extends Item {

    public static final int READ_TICKS = 60;

    public final Book book;

    public SkillBookItem(Book book, Properties properties) {
        super(properties);
        this.book = book;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return READ_TICKS;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        String problem = PlayerData.bookProblem(player, book);
        if (problem != null) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.literal(problem).withStyle(ChatFormatting.YELLOW), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        level.playSound(player, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.0F);
        if (!level.isClientSide) {
            player.displayClientMessage(Component.literal("Leyendo " + book.displayName() + "...")
                    .withStyle(ChatFormatting.GRAY), true);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide && entity instanceof ServerPlayer player) {
            if (PlayerData.readBook(player, book)
                    && com.imcraft.profesiones.config.KitConfig.settings().libros_se_gastan
                    && !player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Experiencia de " + book.skill.name() + " x" + book.xpMultiplier()
                + " en niveles " + book.levelRange()).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal(book.skill.bonusText() + " (permanente)").withStyle(ChatFormatting.GREEN));
        if (book.volume > 1) {
            tooltip.add(Component.literal("Requiere " + book.skill.name() + " Vol. " + Books.roman(book.volume - 1))
                    .withStyle(ChatFormatting.GRAY));
        }
        if (ClientCache.books.contains(book.id)) {
            tooltip.add(Component.literal("✔ Ya lo leíste").withStyle(ChatFormatting.DARK_GREEN));
        } else {
            tooltip.add(Component.literal("Clic derecho para leer (3 s)").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
