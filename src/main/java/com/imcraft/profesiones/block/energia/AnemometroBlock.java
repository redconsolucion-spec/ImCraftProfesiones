package com.imcraft.profesiones.block.energia;

import com.imcraft.profesiones.block.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Anemómetro de poste (5.15.1): poste con tres cazoletas que giran según el viento. Clic: viento actual, si sube o baja
 * y cuánto daría un molino en este lugar. El comparador da 0-15 según el viento.
 */
public class AnemometroBlock extends BaseEntityBlock {

    private static final VoxelShape FORMA = Block.box(5, 0, 5, 11, 16, 11);

    public AnemometroBlock(Properties p) {
        super(p);
    }

    @Override
    public VoxelShape getShape(BlockState st, BlockGetter lvl, BlockPos pos, CollisionContext ctx) {
        return FORMA;
    }

    @Override
    public RenderShape getRenderShape(BlockState st) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState st) {
        return new AnemometroBlockEntity(pos, st);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level lvl, BlockState st, BlockEntityType<T> type) {
        return lvl.isClientSide ? null : createTickerHelper(type, ModBlocks.ANEMOMETRO_BE.get(), AnemometroBlockEntity::tick);
    }

    @Override
    public InteractionResult use(BlockState st, Level lvl, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        if (lvl.isClientSide) return InteractionResult.SUCCESS;
        if (lvl instanceof ServerLevel sl && p instanceof ServerPlayer sp) {
            lvl.playSound(null, pos, SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.BLOCKS, 0.3F, 1.8F);
            leer(sl, sp, pos);
        }
        return InteractionResult.CONSUME;
    }

    /** Lectura completa (la usa también el anemómetro de mano). */
    public static void leer(ServerLevel sl, ServerPlayer p, BlockPos pos) {
        p.sendSystemMessage(Component.literal("— Anemómetro —").withStyle(ChatFormatting.GOLD));
        if (!sl.canSeeSky(pos.above())) {
            p.sendSystemMessage(Component.literal("Bajo techo casi no llega el viento: sal al aire libre para medirlo.").withStyle(ChatFormatting.GRAY));
            return;
        }
        p.sendSystemMessage(Component.literal(Viento.texto(sl, pos)).withStyle(sl.isThundering() ? ChatFormatting.RED : ChatFormatting.AQUA));
        double lugar = EnergiaBlockEntity.lugarEn(sl, pos);
        double v = sl.isThundering() ? 0 : Viento.ahora(sl, pos) * (sl.isRaining() ? 1.2 : 1);
        p.sendSystemMessage(Component.literal(String.format(Locale.ROOT,
                "Aquí un molino tendría el lugar ×%.2f (bioma ×%.1f): daría ≈%.1f u/s el casero y ≈%.1f u/s el mejorado.",
                lugar, EnergiaBlockEntity.biomaEn(sl, pos), Math.min(4, 3 * v * lugar), Math.min(12, 9 * Math.max(0.3, v) * lugar)))
                .withStyle(ChatFormatting.GRAY));
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean hasAnalogOutputSignal(BlockState st) {
        return true;
    }

    @Override
    @SuppressWarnings("deprecation")
    public int getAnalogOutputSignal(BlockState st, Level lvl, BlockPos pos) {
        return lvl.getBlockEntity(pos) instanceof AnemometroBlockEntity be ? be.senal() : 0;
    }
}
