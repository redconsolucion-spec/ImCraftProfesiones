package com.imcraft.profesiones.block.aceite;

import com.imcraft.profesiones.block.ModBlocks;
import com.imcraft.profesiones.server.Aceite;
import com.imcraft.profesiones.server.Conocimiento;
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
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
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
 * Prensa eléctrica, reactor y decantador (5.15.3b). Se ponen pegados: prensa → reactor → decantador (el molino de
 * piedras también puede darle aceite al reactor). Shift + mano vacía: estado; refacciones: reparar.
 */
public class PlantaBlock extends BaseEntityBlock {

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public final PlantaTipo tipo;

    public PlantaBlock(PlantaTipo tipo, Properties p) {
        super(p);
        this.tipo = tipo;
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
        return Block.box(1, 0, 1, 15, 16, 15);
    }

    @Override
    public RenderShape getRenderShape(BlockState st) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState st) {
        return new PlantaBlockEntity(pos, st);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState st, BlockEntityType<T> type) {
        return l.isClientSide ? null : createTickerHelper(type, ModBlocks.PLANTA_BE.get(), PlantaBlockEntity::tick);
    }

    @Override
    public InteractionResult use(BlockState st, Level l, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        if (l.isClientSide) return InteractionResult.SUCCESS;
        if (!(l.getBlockEntity(pos) instanceof PlantaBlockEntity be) || !(p instanceof ServerPlayer sp)) return InteractionResult.CONSUME;
        ItemStack mano = p.getItemInHand(hand);
        String id = PlantaBlockEntity.id(mano);
        String r = null;
        if (mano.isEmpty() && p.isShiftKeyDown()) r = be.estado();
        else if (id.equals("imcraftprof:refacciones")) {
            if (be.vida >= 100) r = "No le hace falta.";
            else {
                if (!p.getAbilities().instabuild) mano.shrink(1);
                if (Conocimiento.intento(sp, "mecanica", -1)) r = "La reparación no quedó: se echó a perder la refacción.";
                else {
                    be.vida = Math.min(100, be.vida + 25);
                    be.sync();
                    l.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.5F, 1.4F);
                    r = "Reparado: " + be.vida + " %.";
                }
            }
        } else if (tipo == PlantaTipo.REACTOR && (id.equals("imcraftprof:agitador_reactor") || id.equals("imcraftprof:tanque_grande_reactor"))) {
            boolean agit = id.equals("imcraftprof:agitador_reactor");
            if (agit ? be.agitador : be.tanqueGrande) r = "Ya lo tiene.";
            else if (Conocimiento.intento(sp, agit ? "electronica" : "mecanica", -1)) r = "No quedó bien puesto. Inténtalo otra vez.";
            else {
                if (!p.getAbilities().instabuild) mano.shrink(1);
                if (agit) be.agitador = true;
                else be.tanqueGrande = true;
                be.sync();
                l.playSound(null, pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 1F, 1F);
                r = agit ? "Le pusiste el agitador: el lote tarda la mitad." : "Le pusiste el tanque grande: lotes de 128 L.";
            }
        } else if (tipo == PlantaTipo.DECANTADOR && (id.equals("imcraftprof:garrafa") || mano.is(Items.GLASS_BOTTLE) || mano.isEmpty())) {
            r = decantador(sp, be, mano);
        } else if (tipo == PlantaTipo.REACTOR && mano.isEmpty()) {
            if (be.fase != 0) r = be.estado();
            else {
                String falta = be.faltaParaLote();
                if (falta != null) r = falta;
                else {
                    be.arrancarLote();
                    be.sync();
                    r = String.format(Locale.ROOT, "Arrancó el lote de %.0f L (necesita luz).", be.aceite);
                }
            }
        } else if (mano.isEmpty()) r = be.estado();
        else {
            int k = be.acepta(mano);
            if (k <= 0) return InteractionResult.PASS;
            ItemStack copia = mano.copy();
            if (!p.getAbilities().instabuild) mano.shrink(k);
            int vacias = be.meter(copia, k);
            if (vacias > 0) ItemHandlerHelper.giveItemToPlayer(sp, new ItemStack(Items.GLASS_BOTTLE, vacias));
            be.sync();
            l.playSound(null, pos, tipo == PlantaTipo.PRENSA ? SoundEvents.COMPOSTER_FILL : SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 0.7F, 0.9F);
            r = "Cargaste " + k + ". " + be.estado();
        }
        if (r != null) sp.displayClientMessage(Component.literal(r).withStyle(ChatFormatting.YELLOW), true);
        return InteractionResult.CONSUME;
    }

    private static String decantador(ServerPlayer p, PlantaBlockEntity be, ItemStack mano) {
        if (mano.isEmpty()) {
            if (be.garrafasLlenas <= 0) return be.estado();
            ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(PlantaBlockEntity.item("imcraftprof:garrafa_biodiesel"), be.garrafasLlenas));
            String r = "Sacaste " + be.garrafasLlenas + " garrafa(s) de biodiésel.";
            be.garrafasLlenas = 0;
            be.sync();
            return r;
        }
        if (mano.is(Items.GLASS_BOTTLE)) {
            boolean gli = be.glicerina >= 1;
            if (!gli && be.biodiesel < 1) return "No tiene glicerina ni biodiésel para embotellar.";
            if (gli) be.glicerina -= 1;
            else be.biodiesel -= 1;
            if (!p.getAbilities().instabuild) mano.shrink(1);
            ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(Aceite.item(gli ? "glicerina" : "biodiesel")));
            be.sync();
            return gli ? "Sacaste una botella de glicerina." : "Sacaste 1 L de biodiésel.";
        }
        // garrafa vacía
        if (be.biodiesel >= 10) {
            be.biodiesel -= 10;
            if (!p.getAbilities().instabuild) mano.shrink(1);
            ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(Aceite.item("garrafa_biodiesel")));
            be.sync();
            return String.format(Locale.ROOT, "Llenaste una garrafa (quedan %.1f L).", be.biodiesel);
        }
        int k = be.acepta(mano);
        if (k <= 0) return "Ya tiene 16 garrafas esperando.";
        if (!p.getAbilities().instabuild) mano.shrink(k);
        be.garrafasVacias += k;
        be.sync();
        return "Dejaste " + k + " garrafa(s): se llenan solas cuando junte 10 L.";
    }
}
