package com.imcraft.profesiones.item;

import com.imcraft.profesiones.block.mesa.MesaBlock;
import com.imcraft.profesiones.block.mesa.MesaBlockEntity;
import com.imcraft.profesiones.data.Mesas;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Objetos para limpiar o reparar mesas: clic derecho sobre la mesa y mantener (barra de tiempo, hace ruido).
 * El trapo limpia poco cualquier mesa; los demás limpian bien las mesas que les tocan.
 */
public class LimpiezaItem extends Item {

    public enum Modo { LIMPIAR, REPARAR }

    public final Modo modo;
    private final boolean consumible;

    public LimpiezaItem(Modo modo, boolean consumible, Properties props) {
        super(props);
        this.modo = modo;
        this.consumible = consumible;
    }

    private String id() {
        ResourceLocation rl = ForgeRegistries.ITEMS.getKey(this);
        return rl == null ? "" : rl.toString();
    }

    /** Nombre del objeto (para mensajes). */
    public static String nombre(String itemId) {
        Item it = ForgeRegistries.ITEMS.getValue(ResourceLocation.tryParse(itemId));
        return it == null ? itemId : new ItemStack(it).getHoverName().getString();
    }

    private boolean esTrapo() {
        return id().equals("imcraftprof:trapo");
    }

    /** Cuánto limpia esta mesa (0 = no sirve). */
    private float cuanto(Mesas.Mesa m) {
        if (m.limpiadores().contains(id())) return esTrapo() ? 20 : 40;
        return esTrapo() ? 12 : 0;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockState st = level.getBlockState(ctx.getClickedPos());
        Player player = ctx.getPlayer();
        if (!(st.getBlock() instanceof MesaBlock mb) || player == null) return InteractionResult.PASS;
        Mesas.Mesa m = mb.mesa;
        if (!level.isClientSide) {
            MesaBlockEntity be = MesaBlock.datos(level, ctx.getClickedPos());
            if (be == null) return InteractionResult.FAIL;
            String problema = null;
            if (modo == Modo.LIMPIAR) {
                if (cuanto(m) <= 0) problema = "Esto no sirve para limpiar " + m.nombre().toLowerCase() + ". Usa "
                        + String.join(" o ", m.limpiadores().stream().map(LimpiezaItem::nombre).toList()) + ".";
                else if (be.suciedad < 1) problema = m.nombre() + " ya está limpia.";
            } else {
                if (!m.repuesto().equals(id())) problema = m.nombre() + " se repara con " + nombre(m.repuesto()) + ".";
                else if (be.desgaste < 1 && !be.hayMejoraRota()) problema = m.nombre() + " no tiene desgaste ni mejoras rotas.";
            }
            if (problema != null) {
                player.displayClientMessage(Component.literal(problema).withStyle(ChatFormatting.YELLOW), true);
                return InteractionResult.FAIL;
            }
            player.displayClientMessage(Component.literal(modo == Modo.LIMPIAR ? "Limpiando..." : "Reparando...")
                    .withStyle(ChatFormatting.GRAY), true);
        }
        ItemStack stack = ctx.getItemInHand();
        stack.getOrCreateTag().put("imcraft_mesa", NbtUtils.writeBlockPos(MesaBlock.principal(st, ctx.getClickedPos())));
        player.startUsingItem(ctx.getHand());
        return InteractionResult.CONSUME;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return modo == Modo.LIMPIAR ? 60 : 100;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BRUSH;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int left) {
        if (level.isClientSide || left % 10 != 0) return;
        level.playSound(null, entity.blockPosition(), modo == Modo.LIMPIAR ? SoundEvents.BRUSH_GENERIC : SoundEvents.ANVIL_USE,
                SoundSource.PLAYERS, modo == Modo.LIMPIAR ? 0.8F : 0.4F, 1.0F);
        if (left % 40 == 0 && entity instanceof ServerPlayer sp) com.imcraft.profesiones.server.Sintomas.atraer(sp, 12);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        CompoundTag tag = stack.getTag();
        if (level.isClientSide || !(entity instanceof ServerPlayer player) || tag == null || !tag.contains("imcraft_mesa")) return stack;
        BlockPos pos = NbtUtils.readBlockPos(tag.getCompound("imcraft_mesa"));
        tag.remove("imcraft_mesa");
        if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 49) return stack;
        BlockState st = level.getBlockState(pos);
        MesaBlockEntity be = MesaBlock.datos(level, pos);
        if (!(st.getBlock() instanceof MesaBlock mb) || be == null) return stack;
        Mesas.Mesa m = mb.mesa;
        if (modo == Modo.LIMPIAR) {
            be.cambiar(-cuanto(m), 0);
            player.displayClientMessage(Component.literal(m.nombre() + ": suciedad " + Math.round(be.suciedad) + " %")
                    .withStyle(ChatFormatting.GREEN), true);
        } else if (be.desgaste < 1 && be.arreglarMejora()) {
            // 5.11: con la mesa sana, el repuesto arregla una mejora rota
            player.displayClientMessage(Component.literal(m.nombre() + ": arreglaste una mejora rota").withStyle(ChatFormatting.GREEN), true);
        } else {
            be.cambiar(0, -60);
            player.displayClientMessage(Component.literal(m.nombre() + ": desgaste " + Math.round(be.desgaste) + " %")
                    .withStyle(ChatFormatting.GREEN), true);
        }
        if (!player.getAbilities().instabuild) {
            if (consumible) stack.shrink(1);
            else stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(p.getUsedItemHand()));
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        String id = id();
        StringBuilder mesas = new StringBuilder();
        for (Mesas.Mesa m : Mesas.MESAS) {
            boolean sirve = modo == Modo.LIMPIAR ? m.limpiadores().contains(id) : m.repuesto().equals(id);
            if (sirve) mesas.append(mesas.length() > 0 ? ", " : "").append(m.nombre());
        }
        if (modo == Modo.LIMPIAR) {
            tooltip.add(Component.literal(esTrapo() ? "Limpia un poco cualquier mesa" : "Limpia: " + mesas).withStyle(ChatFormatting.GRAY));
            if (esTrapo() && mesas.length() > 0) tooltip.add(Component.literal("Limpia bien: " + mesas).withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.literal("Repara el desgaste de: " + mesas).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.literal("Clic derecho sobre la mesa y mantener").withStyle(ChatFormatting.DARK_GRAY));
    }
}
