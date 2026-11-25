package com.imcraft.profesiones.item;

import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.data.Skills;
import com.imcraft.profesiones.server.PlayerData;
import com.imcraft.profesiones.server.SkillData;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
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

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Diario de supervivencia (como Skill Recovery Journal de PZ).
 * Clic derecho (3 s): anotar tu progreso. Shift + clic derecho (3 s): leerlo y recuperarlo tras morir.
 * Solo su dueño lo puede usar.
 */
public class JournalItem extends Item {

    public static final int USE_TICKS = 60;

    public JournalItem(Properties properties) {
        super(properties);
    }

    private static CompoundTag data(ItemStack stack) {
        return stack.getOrCreateTagElement("imcraft_diario");
    }

    @Nullable
    private static String ownerProblem(ItemStack stack, Player player) {
        CompoundTag d = stack.getTagElement("imcraft_diario");
        if (d == null || !d.hasUUID("Owner")) return null;
        if (d.getUUID("Owner").equals(player.getUUID())) return null;
        return "Este diario es de " + d.getString("OwnerName") + ".";
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        String problem = ownerProblem(stack, player);
        if (problem != null) {
            if (!level.isClientSide) player.displayClientMessage(Component.literal(problem).withStyle(ChatFormatting.YELLOW), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide) {
            player.displayClientMessage(Component.literal(player.isShiftKeyDown() ? "Leyendo tu diario..." : "Escribiendo en tu diario...")
                    .withStyle(ChatFormatting.GRAY), true);
        }
        level.playSound(player, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.0F);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return USE_TICKS;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (level.isClientSide || !(entity instanceof ServerPlayer player) || ownerProblem(stack, player) != null) {
            return stack;
        }
        if (player.isShiftKeyDown()) read(stack, player);
        else write(stack, player);
        return stack;
    }

    /** Anota en el diario lo mejor entre lo ya anotado y lo actual. */
    private static void write(ItemStack stack, ServerPlayer player) {
        CompoundTag d = data(stack);
        d.putUUID("Owner", player.getUUID());
        d.putString("OwnerName", player.getGameProfile().getName());
        CompoundTag skills = d.getCompound("Skills");
        int improved = 0;
        for (var e : SkillData.xpMap(player).entrySet()) {
            if (e.getValue() > skills.getDouble(e.getKey())) {
                skills.putDouble(e.getKey(), e.getValue());
                improved++;
            }
        }
        d.put("Skills", skills);
        ListTag books = d.getList("Books", Tag.TAG_STRING);
        for (String b : PlayerData.books(player)) {
            if (!books.contains(StringTag.valueOf(b))) books.add(StringTag.valueOf(b));
        }
        d.put("Books", books);
        ListTag mags = d.getList("Revistas", Tag.TAG_STRING);
        for (String m : PlayerData.magazines(player)) {
            if (!mags.contains(StringTag.valueOf(m))) mags.add(StringTag.valueOf(m));
        }
        d.put("Revistas", mags);
        player.level().playSound(null, player.blockPosition(), SoundEvents.VILLAGER_WORK_CARTOGRAPHER, SoundSource.PLAYERS, 0.8F, 1.0F);
        player.displayClientMessage(Component.literal(improved > 0
                ? "Anotaste tu progreso en el diario."
                : "Tu diario ya estaba al día.").withStyle(ChatFormatting.GREEN), true);
    }

    /** Recupera lo anotado (según "diario_porcentaje" del config). */
    private static void read(ItemStack stack, ServerPlayer player) {
        CompoundTag d = stack.getTagElement("imcraft_diario");
        if (d == null) {
            player.displayClientMessage(Component.literal("El diario está en blanco. Escribe primero (clic derecho).")
                    .withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        if (!PlayerData.hasChosen(player)) {
            player.displayClientMessage(Component.literal("Primero elige tu profesión.").withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        double pct = Math.max(0, Math.min(1, KitConfig.settings().diario_porcentaje));
        Map<String, Double> xp = new HashMap<>(SkillData.xpMap(player));
        CompoundTag skills = d.getCompound("Skills");
        int recovered = 0;
        for (String key : skills.getAllKeys()) {
            double target = skills.getDouble(key) * pct;
            if (target > xp.getOrDefault(key, 0.0)) {
                xp.put(key, target);
                recovered++;
            }
        }
        SkillData.setAll(player, xp);
        int books = PlayerData.learnBooks(player, d.getList("Books", Tag.TAG_STRING));
        ListTag mags = d.getList("Revistas", Tag.TAG_STRING);
        java.util.List<String> magIds = new java.util.ArrayList<>();
        for (int i = 0; i < mags.size(); i++) magIds.add(mags.getString(i));
        books += PlayerData.learnMagazines(player, magIds);
        PlayerData.applyAttributes(player);
        PlayerData.sync(player);
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.2F);
        player.displayClientMessage(Component.literal(recovered + books > 0
                ? "Recuperaste tu progreso: " + recovered + " habilidades y " + books + " libros/revistas."
                : "No hay nada nuevo que recuperar.").withStyle(ChatFormatting.GREEN), true);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag d = stack.getTagElement("imcraft_diario");
        if (d == null || !d.hasUUID("Owner")) {
            tooltip.add(Component.literal("En blanco").withStyle(ChatFormatting.DARK_GRAY));
        } else {
            tooltip.add(Component.literal("Diario de " + d.getString("OwnerName")).withStyle(ChatFormatting.GOLD));
            CompoundTag skills = d.getCompound("Skills");
            for (var skill : Skills.SKILLS) {
                if (skills.contains(skill.id())) {
                    int lvl = Skills.level(skills.getDouble(skill.id()));
                    if (lvl > 0) tooltip.add(Component.literal("  " + skill.name() + ": nivel " + lvl).withStyle(ChatFormatting.GRAY));
                }
            }
            tooltip.add(Component.literal("  Libros anotados: " + d.getList("Books", Tag.TAG_STRING).size()).withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.literal("  Revistas anotadas: " + d.getList("Revistas", Tag.TAG_STRING).size()).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.literal("Clic derecho: anotar tu progreso").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.literal("Shift + clic derecho: leerlo y recuperarlo").withStyle(ChatFormatting.DARK_GRAY));
    }
}
