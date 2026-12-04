package com.imcraft.profesiones.block.aceite;

import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.server.Aceite;
import com.imcraft.profesiones.server.SkillData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Prensa de tornillo a mano (5.15.3a). Clic con semillas, grasa u otra fuente de aceite: la carga (rinde la mitad que la
 * eléctrica). Clic con la mano vacía: una vuelta a la manivela (cansa; 10 vueltas por litro). Clic con una botella vacía:
 * saca 1 L de aceite. Shift + mano vacía: cuánto tiene.
 */
public class PrensaBlock extends BaseEntityBlock {

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final VoxelShape FORMA = Block.box(1, 0, 1, 15, 16, 15);

    public PrensaBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState st, BlockGetter l, BlockPos pos, CollisionContext ctx) {
        return FORMA;
    }

    @Override
    public RenderShape getRenderShape(BlockState st) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState st) {
        return new PrensaBlockEntity(pos, st);
    }

    @Override
    public InteractionResult use(BlockState st, Level l, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        ItemStack mano = p.getItemInHand(hand);
        double n = Aceite.porLitro(mano);
        boolean botella = mano.is(Items.GLASS_BOTTLE);
        if (!mano.isEmpty() && n <= 0 && !botella) return InteractionResult.PASS;
        if (l.isClientSide) return InteractionResult.SUCCESS;
        if (!(l.getBlockEntity(pos) instanceof PrensaBlockEntity be) || !(p instanceof ServerPlayer sp)) return InteractionResult.CONSUME;
        String r;
        if (n > 0) {
            double porObjeto = KitConfig.settings().aceite_mano / n;
            int cabe = (int) Math.floor((PrensaBlockEntity.CAP_PASTA - be.pasta) / porObjeto + 1e-9);
            int k = Math.min(cabe, mano.getCount());
            if (k <= 0) r = "La prensa está llena: dale vueltas a la manivela.";
            else {
                if (!p.getAbilities().instabuild) mano.shrink(k);
                be.pasta += k * porObjeto;
                be.setChanged();
                l.playSound(null, pos, SoundEvents.COMPOSTER_FILL, SoundSource.BLOCKS, 0.8F, 0.8F);
                r = String.format(Locale.ROOT, "Cargaste %d: dará ≈%.1f L. Dale vueltas a la manivela.", k, k * porObjeto);
            }
        } else if (botella) {
            if (be.aceite < 1) r = String.format(Locale.ROOT, "Aún no junta 1 L (%.1f L).", be.aceite);
            else {
                be.aceite -= 1;
                be.setChanged();
                if (!p.getAbilities().instabuild) mano.shrink(1);
                ItemHandlerHelper.giveItemToPlayer(sp, new ItemStack(Aceite.item("aceite")));
                l.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.8F, 1F);
                r = String.format(Locale.ROOT, "Llenaste una botella de aceite (quedan %.1f L).", be.aceite);
            }
        } else if (p.isShiftKeyDown()) {
            r = String.format(Locale.ROOT, "Prensa: pasta para ≈%.1f L · aceite listo %.1f L (botella vacía para sacarlo).", be.pasta, be.aceite);
        } else {
            long t = l.getGameTime();
            if (t - be.ultimaVuelta < 8) return InteractionResult.CONSUME;
            if (be.pasta <= 1e-6) r = "No tiene nada que exprimir: cárgala con semillas o grasa.";
            else if (be.aceite >= PrensaBlockEntity.CAP_ACEITE) r = "La bandeja está llena: saca el aceite con botellas.";
            else if (sp.getFoodData().getFoodLevel() <= 4) r = "Estás muy cansado: come algo.";
            else {
                be.ultimaVuelta = t;
                double q = Math.min(0.1, be.pasta);
                be.pasta -= q;
                be.aceite = Math.min(PrensaBlockEntity.CAP_ACEITE, be.aceite + q);
                be.setChanged();
                sp.causeFoodExhaustion(0.4F);
                SkillData.addXp(sp, "atletismo", 0.3);
                l.blockEvent(pos, this, 1, 0);
                l.playSound(null, pos, SoundEvents.WOODEN_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.5F, 0.6F + l.random.nextFloat() * 0.2F);
                r = String.format(Locale.ROOT, "Exprimiendo… aceite %.1f L, pasta para %.1f L.", be.aceite, be.pasta);
            }
        }
        sp.displayClientMessage(Component.literal(r).withStyle(ChatFormatting.YELLOW), true);
        return InteractionResult.CONSUME;
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean triggerEvent(BlockState st, Level l, BlockPos pos, int id, int param) {
        BlockEntity be = l.getBlockEntity(pos);
        return be != null && be.triggerEvent(id, param);
    }
}
