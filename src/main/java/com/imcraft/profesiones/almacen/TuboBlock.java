package com.imcraft.profesiones.almacen;

import com.imcraft.profesiones.config.KitConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * 5.16.0: tramo de tubo neumático (metal, vidrio o esmerilado). Se une solo con los tubos, motores, aparatos y
 * contenedores que tenga al lado (por cualquier cara).
 * <p>
 * 5.16.3: se desgasta. Fuga (la red pierde presión; se oye y salen chorritos): juntas para tubo (o electrodos en el de
 * metal). Tapón (no deja pasar nada de ahí en adelante): cepillo de alambre. El vidrio se ensucia (dos niveles; con el
 * más sucio ya no se ve qué pasa): trapo. El vidrio se rompe con proyectiles y explosiones. Clic con la mano vacía: estado.
 */
public class TuboBlock extends PipeBlock implements NodoTubo {

    public static final BooleanProperty FUGA = BooleanProperty.create("fuga"), TAPON = BooleanProperty.create("tapon");
    public static final IntegerProperty SUCIO = IntegerProperty.create("sucio", 0, 2);

    public final TuboTipo tipo;

    public TuboBlock(TuboTipo tipo, Properties p) {
        super(0.1875F, p.randomTicks());
        this.tipo = tipo;
        registerDefaultState(stateDefinition.any().setValue(NORTH, false).setValue(EAST, false).setValue(SOUTH, false)
                .setValue(WEST, false).setValue(UP, false).setValue(DOWN, false).setValue(FUGA, false).setValue(TAPON, false).setValue(SUCIO, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(NORTH, EAST, SOUTH, WEST, UP, DOWN, FUGA, TAPON, SUCIO);
    }

    public static boolean conecta(BlockState otro) {
        return otro.getBlock() instanceof NodoTubo;
    }

    public BlockState estado(BlockGetter l, BlockPos pos) {
        BlockState st = defaultBlockState();
        for (Direction d : Direction.values()) st = st.setValue(PROPERTY_BY_DIRECTION.get(d), conecta(l.getBlockState(pos.relative(d))));
        return st;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return estado(ctx.getLevel(), ctx.getClickedPos());
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState updateShape(BlockState st, Direction d, BlockState otro, LevelAccessor l, BlockPos pos, BlockPos otroPos) {
        RedTubos.cambio();
        return st.setValue(PROPERTY_BY_DIRECTION.get(d), conecta(otro));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState st, Level l, BlockPos pos, BlockState nuevo, boolean mov) {
        if (!st.is(nuevo.getBlock())) RedTubos.cambio();
        super.onRemove(st, l, pos, nuevo, mov);
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean isPathfindable(BlockState st, BlockGetter l, BlockPos pos, PathComputationType t) {
        return false;
    }

    // ------------------------------------------------------------------ 5.16.3: desgaste

    private boolean unido(BlockState st) {
        for (Direction d : Direction.values()) if (st.getValue(PROPERTY_BY_DIRECTION.get(d))) return true;
        return false;
    }

    /** Un tick al azar (≈ 17 por día): fugas, tapones y suciedad según los días promedio de los ajustes. */
    @Override
    @SuppressWarnings("deprecation")
    public void randomTick(BlockState st, ServerLevel l, BlockPos pos, RandomSource r) {
        if (!unido(st)) return;
        KitConfig.Ajustes a = KitConfig.settings();
        double porTick = 1.0 / 17.6;   // un día ≈ 17.6 ticks al azar por bloque
        BlockState n = st;
        double fuga = tipo == TuboTipo.METAL ? a.tubo_fuga_dias : a.tubo_fuga_dias * 0.7;
        if (!st.getValue(FUGA) && fuga > 0 && r.nextDouble() < porTick / fuga) n = n.setValue(FUGA, true);
        if (!st.getValue(TAPON) && a.tubo_tapon_dias > 0 && r.nextDouble() < porTick / a.tubo_tapon_dias) n = n.setValue(TAPON, true);
        if (tipo.vidrio() && st.getValue(SUCIO) < 2 && a.vidrio_sucio_dias > 0 && r.nextDouble() < porTick / a.vidrio_sucio_dias)
            n = n.setValue(SUCIO, st.getValue(SUCIO) + 1);
        if (n != st) {
            l.setBlock(pos, n, 3);
            if (n.getValue(TAPON) != st.getValue(TAPON) || n.getValue(FUGA) != st.getValue(FUGA)) RedTubos.cambio();
        }
    }

    /** Se oye el aire que se sale y salen chorritos. */
    @Override
    public void animateTick(BlockState st, Level l, BlockPos pos, RandomSource r) {
        if (!st.getValue(FUGA) || r.nextInt(3) != 0) return;
        l.addParticle(ParticleTypes.CLOUD, pos.getX() + 0.3 + r.nextDouble() * 0.4, pos.getY() + 0.7, pos.getZ() + 0.3 + r.nextDouble() * 0.4,
                (r.nextDouble() - 0.5) * 0.05, 0.03, (r.nextDouble() - 0.5) * 0.05);
        if (r.nextInt(6) == 0) l.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.FIRE_EXTINGUISH,
                SoundSource.BLOCKS, 0.08F, 1.9F + r.nextFloat() * 0.1F, false);
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState st, Level l, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        ItemStack h = p.getItemInHand(hand);
        String id = String.valueOf(ForgeRegistries.ITEMS.getKey(h.getItem()));
        boolean juntas = h.is(AlmacenRegistro.JUNTAS.get()), electrodos = tipo == TuboTipo.METAL && id.equals("imcraftprof:electrodos");
        if (st.getValue(FUGA) && (juntas || electrodos)) {
            if (l.isClientSide) return InteractionResult.SUCCESS;
            if (!p.getAbilities().instabuild) h.shrink(1);
            l.setBlock(pos, st.setValue(FUGA, false), 3);
            RedTubos.cambio();
            l.playSound(null, pos, electrodos ? SoundEvents.FIRE_EXTINGUISH : SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.7F, 1.2F);
            msg(p, "Fuga arreglada.", ChatFormatting.GREEN);
            return InteractionResult.CONSUME;
        }
        if (st.getValue(TAPON) && id.equals("imcraftprof:cepillo_alambre")) {
            if (l.isClientSide) return InteractionResult.SUCCESS;
            h.hurtAndBreak(1, p, x -> x.broadcastBreakEvent(hand));
            l.setBlock(pos, st.setValue(TAPON, false), 3);
            RedTubos.cambio();
            l.playSound(null, pos, SoundEvents.SAND_BREAK, SoundSource.BLOCKS, 0.8F, 1.3F);
            msg(p, "Tubo destapado.", ChatFormatting.GREEN);
            return InteractionResult.CONSUME;
        }
        if (tipo.vidrio() && st.getValue(SUCIO) > 0 && id.equals("imcraftprof:trapo")) {
            if (l.isClientSide) return InteractionResult.SUCCESS;
            if (l.random.nextInt(4) == 0 && !p.getAbilities().instabuild) h.shrink(1);
            l.setBlock(pos, st.setValue(SUCIO, 0), 3);
            l.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.6F, 1.4F);
            msg(p, "Vidrio limpio.", ChatFormatting.GREEN);
            return InteractionResult.CONSUME;
        }
        if (!h.isEmpty()) return InteractionResult.PASS;
        if (l.isClientSide) return InteractionResult.SUCCESS;
        StringBuilder s = new StringBuilder(tipo.nombre);
        if (st.getValue(FUGA)) s.append(" · con fuga (juntas").append(tipo == TuboTipo.METAL ? " o electrodos" : "").append(")");
        if (st.getValue(TAPON)) s.append(" · tapado (cepillo de alambre)");
        if (st.getValue(SUCIO) > 0) s.append(st.getValue(SUCIO) == 2 ? " · muy sucio (trapo)" : " · sucio (trapo)");
        if (!st.getValue(FUGA) && !st.getValue(TAPON) && st.getValue(SUCIO) == 0) s.append(" · en buen estado");
        msg(p, s.toString(), ChatFormatting.GRAY);
        return InteractionResult.CONSUME;
    }

    /** El vidrio se rompe con proyectiles (flechas, balas, bolas de nieve…). */
    @Override
    @SuppressWarnings("deprecation")
    public void onProjectileHit(Level l, BlockState st, BlockHitResult hit, Projectile pr) {
        if (!tipo.vidrio() || l.isClientSide) return;
        if (tipo == TuboTipo.ESMERILADO && l.random.nextInt(3) == 0) return;   // algo más resistente
        l.destroyBlock(hit.getBlockPos(), false);
    }

    private static void msg(Player p, String s, ChatFormatting c) {
        p.displayClientMessage(Component.literal(s).withStyle(c), true);
    }
}
