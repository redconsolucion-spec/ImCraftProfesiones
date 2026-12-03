package com.imcraft.profesiones.item;

import com.imcraft.profesiones.server.Abonado;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 5.10: composta (abono lento) con calidad en el NBT ({@code imcraft_composta}: 0 pobre, 1 normal, 2 buena, 3 excelente).
 * En tierra de cultivo (o en el cultivo encima) la deja abonada unos días: lo que crece ahí va más rápido ({@link Abonado}).
 * En plantas: pobre a veces no hace nada; normal como polvo de hueso; buena dos veces; excelente en 3×3.
 */
public class CompostaItem extends Item {

    public static final String TAG = "imcraft_composta";
    public static final String[] CALIDAD = {"pobre", "normal", "buena", "excelente"};
    private static final ChatFormatting[] COLOR = {ChatFormatting.GRAY, ChatFormatting.WHITE, ChatFormatting.GREEN, ChatFormatting.GOLD};

    public CompostaItem(Properties props) {
        super(props);
    }

    public static int calidad(ItemStack st) {
        return st.getTag() == null ? 1 : Math.max(0, Math.min(3, st.getTag().getInt(TAG)));
    }

    public static ItemStack crear(int calidad, int n) {
        ItemStack st = new ItemStack(ModItems.COMPOSTA.get(), n);
        st.getOrCreateTag().putInt(TAG, Math.max(0, Math.min(3, calidad)));
        return st;
    }

    @Override
    public Component getName(ItemStack st) {
        return Component.translatable(getDescriptionId(st)).append(" (" + CALIDAD[calidad(st)] + ")");
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level lvl = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        BlockState st = lvl.getBlockState(pos);
        ItemStack mano = ctx.getItemInHand();
        int cal = calidad(mano);
        BlockPos tierra = st.getBlock() instanceof FarmBlock ? pos : lvl.getBlockState(pos.below()).getBlock() instanceof FarmBlock ? pos.below() : null;
        boolean planta = st.getBlock() instanceof BonemealableBlock;
        if (tierra == null && !planta) return InteractionResult.PASS;
        if (lvl.isClientSide) return InteractionResult.SUCCESS;
        ServerLevel sl = (ServerLevel) lvl;
        Player p = ctx.getPlayer();
        if (tierra != null) {
            int dias = Abonado.abonar(sl, tierra, cal);
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, tierra.getX() + 0.5, tierra.getY() + 1.05, tierra.getZ() + 0.5, 6, 0.3, 0.05, 0.3, 0);
            if (p != null) p.displayClientMessage(Component.literal("Tierra abonada por " + dias + " días.").withStyle(ChatFormatting.GREEN), true);
        }
        if (planta) {
            int veces = cal == 0 ? (sl.random.nextBoolean() ? 1 : 0) : cal == 2 ? 2 : 1;
            int radio = cal == 3 ? 1 : 0;
            for (BlockPos q : BlockPos.betweenClosed(pos.offset(-radio, 0, -radio), pos.offset(radio, 0, radio)))
                for (int i = 0; i < veces; i++) crecer(sl, q.immutable());
        }
        if (p == null || !p.getAbilities().instabuild) mano.shrink(1);
        return InteractionResult.CONSUME;
    }

    private static void crecer(ServerLevel sl, BlockPos q) {
        BlockState s = sl.getBlockState(q);
        if (s.getBlock() instanceof BonemealableBlock b && b.isValidBonemealTarget(sl, q, s, false) && b.isBonemealSuccess(sl, sl.random, q, s)) {
            b.performBonemeal(sl, sl.random, q, s);
            sl.levelEvent(1505, q, 0); // partículas del polvo de hueso
        }
    }

    @Override
    public void appendHoverText(ItemStack st, @Nullable Level level, List<Component> out, TooltipFlag flag) {
        int c = calidad(st);
        out.add(Component.literal("Calidad: " + CALIDAD[c]).withStyle(COLOR[c]));
        out.add(Component.literal("Abono lento: en la tierra de cultivo dura días; lo que crece ahí va más rápido.").withStyle(ChatFormatting.GRAY));
        if (c == 3) out.add(Component.literal("En plantas abona en 3×3.").withStyle(ChatFormatting.GRAY));
    }
}
