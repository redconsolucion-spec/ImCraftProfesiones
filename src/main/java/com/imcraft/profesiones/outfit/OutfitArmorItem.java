package com.imcraft.profesiones.outfit;

import com.imcraft.profesiones.data.Outfit;
import com.imcraft.profesiones.item.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;
import java.util.function.Consumer;

/**
 * Una pieza de ropa de un conjunto.
 * Clic derecho: ponérsela. Shift + clic derecho (2 s): rasgarla y obtener trapos o retales de su material (5.13.0).
 */
public class OutfitArmorItem extends ArmorItem implements GeoItem {

    public static final int RIP_TICKS = 40;
    /** Trapos que da cada pieza nueva: cabeza, torso, piernas, pies. */
    private static final int[] RAGS = {1, 3, 2, 1};

    public final Outfit outfit;
    public final int piece;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public OutfitArmorItem(Outfit outfit, int piece, Properties properties) {
        super(new OutfitMaterial(outfit), OutfitMaterial.type(piece), properties);
        this.outfit = outfit;
        this.piece = piece;
    }

    // ------------------------------------------------------------ modelo 3D (GeckoLib)

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private com.imcraft.profesiones.client.outfit.OutfitArmorRenderer renderer;

            @Override
            public @NotNull HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack,
                                                                    EquipmentSlot slot, HumanoidModel<?> original) {
                if (!com.imcraft.profesiones.client.outfit.OutfitModels.has3d(outfit.id)) return original;
                if (renderer == null) {
                    renderer = new com.imcraft.profesiones.client.outfit.OutfitArmorRenderer(outfit.id);
                }
                renderer.prepForRender(entity, stack, slot, original);
                return renderer;
            }
        });
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // La ropa no tiene animaciones propias: sigue los movimientos del cuerpo.
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    // ------------------------------------------------------------ rasgar

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.literal("Rasgando " + getDescription().getString() + "...")
                        .withStyle(ChatFormatting.GRAY), true);
            }
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(player.getItemInHand(hand));
        }
        return super.use(level, player, hand);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return RIP_TICKS;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide && entity instanceof Player player) {
            // 5.13.0: con tijeras o cuchillo salen retales de su material; a mano, solo trapos
            String mat = com.imcraft.profesiones.server.Retales.material(stack);
            ItemStack herr = com.imcraft.profesiones.server.Retales.herramienta(player);
            ItemStack sale = com.imcraft.profesiones.server.Retales.resultado(stack, !herr.isEmpty());
            if (sale.isEmpty()) sale = new ItemStack(ModItems.TRAPO.get(), Math.max(1, Math.round(RAGS[piece] * OutfitHelper.condition(stack))));
            boolean retal = !sale.is(ModItems.TRAPO.get());
            stack.shrink(1);
            if (retal) herr.hurtAndBreak(1, player, x -> {});
            int n = sale.getCount();
            String nombre = sale.getHoverName().getString();
            ItemHandlerHelper.giveItemToPlayer(player, sale);
            if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
                com.imcraft.profesiones.server.SkillData.addXp(sp, "costura", 4);
            }
            level.playSound(null, player.blockPosition(), retal ? SoundEvents.SHEEP_SHEAR : SoundEvents.WOOL_BREAK, SoundSource.PLAYERS, 1.0F, 0.8F);
            String msg = "Obtuviste " + n + " × " + nombre;
            if (!retal && mat != null && !mat.equals("tela"))
                msg += " (con tijeras o cuchillo habrías sacado retales de " + com.imcraft.profesiones.server.Retales.NOMBRE.get(mat) + ")";
            player.displayClientMessage(Component.literal(msg).withStyle(ChatFormatting.GRAY), true);
        }
        return stack;
    }

    // ------------------------------------------------------------ texto

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Conjunto: " + outfit.name).withStyle(ChatFormatting.GOLD));
        if (!outfit.bonusText.isEmpty()) {
            tooltip.add(Component.literal("Con las 4 piezas: " + outfit.bonusText).withStyle(ChatFormatting.GREEN));
        }
        int pct = Math.round(OutfitHelper.condition(stack) * 100);
        if (OutfitHelper.isTorn(stack)) {
            tooltip.add(Component.literal("Estado: " + pct + "% — RASGADA (no da bono, repárala)").withStyle(ChatFormatting.RED));
        } else {
            tooltip.add(Component.literal("Estado: " + pct + "%").withStyle(pct < 50 ? ChatFormatting.YELLOW : ChatFormatting.GRAY));
        }
        String mat = com.imcraft.profesiones.server.Retales.material(stack);
        if (mat == null || mat.equals("tela")) {
            tooltip.add(Component.literal("Shift + clic derecho: rasgar para obtener trapos").withStyle(ChatFormatting.DARK_GRAY));
        } else {
            tooltip.add(Component.literal("Shift + clic derecho: rasgar (con tijeras o cuchillo: retales de "
                    + com.imcraft.profesiones.server.Retales.NOMBRE.get(mat) + "; a mano: trapos)").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
