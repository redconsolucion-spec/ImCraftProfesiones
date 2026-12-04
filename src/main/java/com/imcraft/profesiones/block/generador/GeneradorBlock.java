package com.imcraft.profesiones.block.generador;

import com.imcraft.profesiones.block.ModBlocks;
import com.imcraft.profesiones.item.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

/**
 * Generador armado (5.15.2): ocupa 2 bloques como una cama. FACING = hacia dónde ve el frente; la cola va a la izquierda
 * de quien lo mira de frente (x+ del modelo). El bastidor (cola=false) guarda todo. Clic con mano vacía: su ventana (5.15.2b);
 * Shift + mano vacía: estado (y restablece el disyuntor); pieza: ponerla; Shift + llave: quitar la última; refacciones o
 * alambre de cobre: reparar; bidón de gasolina o garrafa de diésel: llenar (Shift con el bidón o la garrafa vacía: sacar).
 */
public class GeneradorBlock extends BaseEntityBlock {

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty COLA = BooleanProperty.create("cola");
    private static final VoxelShape FORMA = Block.box(0, 0, 0, 16, 16, 16);
    private static final ResourceLocation FUELIUM = new ResourceLocation("vehicle_restored", "fuelium");

    public GeneradorBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(COLA, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, COLA);
    }

    public static Direction haciaCola(Direction frente) {
        return frente.getCounterClockWise();
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction f = ctx.getHorizontalDirection().getOpposite();
        BlockPos otra = ctx.getClickedPos().relative(haciaCola(f));
        Level l = ctx.getLevel();
        if (!l.getBlockState(otra).canBeReplaced(ctx) || !l.getWorldBorder().isWithinBounds(otra)) return null;
        return defaultBlockState().setValue(FACING, f);
    }

    @Override
    public void setPlacedBy(Level l, BlockPos pos, BlockState st, @Nullable LivingEntity quien, ItemStack item) {
        super.setPlacedBy(l, pos, st, quien, item);
        if (!l.isClientSide) l.setBlock(pos.relative(haciaCola(st.getValue(FACING))), st.setValue(COLA, true), 3);
    }

    /** Posición del bastidor (bloque principal) desde cualquiera de las dos mitades. */
    public static BlockPos principal(BlockPos pos, BlockState st) {
        return st.getValue(COLA) ? pos.relative(haciaCola(st.getValue(FACING)).getOpposite()) : pos;
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState updateShape(BlockState st, Direction d, BlockState otro, net.minecraft.world.level.LevelAccessor l, BlockPos pos, BlockPos otroPos) {
        Direction hacia = st.getValue(COLA) ? haciaCola(st.getValue(FACING)).getOpposite() : haciaCola(st.getValue(FACING));
        if (d == hacia && !(otro.is(this) && otro.getValue(COLA) != st.getValue(COLA)))
            return net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        return super.updateShape(st, d, otro, l, pos, otroPos);
    }

    @Override
    public void playerWillDestroy(Level l, BlockPos pos, BlockState st, Player p) {
        if (!l.isClientSide && p.isCreative() && l.getBlockEntity(principal(pos, st)) instanceof GeneradorBlockEntity be) be.sinSoltar = true;
        super.playerWillDestroy(l, pos, st, p);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState st, Level l, BlockPos pos, BlockState nuevo, boolean mov) {
        if (!st.is(nuevo.getBlock()) && !st.getValue(COLA) && l instanceof ServerLevel sl
                && l.getBlockEntity(pos) instanceof GeneradorBlockEntity be && !be.sinSoltar) {
            // suelta el bastidor con todo lo puesto, el combustible y las horas (apagado)
            be.encendido = false;
            ItemStack item = new ItemStack(this);
            BlockItem.setBlockEntityData(item, ModBlocks.GENERADOR_BE.get(), be.saveWithoutMetadata());
            Block.popResource(sl, pos, item);
        }
        super.onRemove(st, l, pos, nuevo, mov);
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
        return st.getValue(COLA) ? null : new GeneradorBlockEntity(pos, st);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState st, BlockEntityType<T> type) {
        return l.isClientSide || st.getValue(COLA) ? null : createTickerHelper(type, ModBlocks.GENERADOR_BE.get(), GeneradorBlockEntity::tick);
    }

    @Override
    public InteractionResult use(BlockState st, Level l, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        if (l.isClientSide) return InteractionResult.SUCCESS;
        BlockPos main = principal(pos, st);
        if (!(l.getBlockEntity(main) instanceof GeneradorBlockEntity be) || !(p instanceof ServerPlayer sp) || !(l instanceof ServerLevel sl))
            return InteractionResult.CONSUME;
        ItemStack mano = p.getItemInHand(hand);
        String r = null;
        if (mano.isEmpty()) {
            if (p.isShiftKeyDown()) {
                if (be.disyuntor) {
                    be.restablecer();
                    l.playSound(null, main, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 1F, 1.2F);
                    msg(sp, "Restableciste el disyuntor.", ChatFormatting.GREEN);
                }
                for (String s : be.estado()) sp.sendSystemMessage(Component.literal(s).withStyle(ChatFormatting.GRAY));
                return InteractionResult.CONSUME;
            }
            GeneradorMenu.abrir(sp, be);   // 5.15.2b: la ventana (arrancar, paro, casillas)
            return InteractionResult.CONSUME;
        } else if (mano.is(ModItems.MANGUERA.get())) r = manguera(sp, be, mano);   // 5.15.3c
        else if (p.isShiftKeyDown() && esLlave(mano)) r = be.quitarUltima(sp);
        else if (be.destino(mano) != null) r = be.poner(sp, mano);
        else if (mano.is(ModItems.ALAMBRE_COBRE.get())) r = be.reparar(sp, mano, true);
        else if (id(mano).equals("imcraftprof:refacciones")) r = be.reparar(sp, mano, false);
        else if ((r = combustible(sp, be, mano, s -> p.setItemInHand(hand, s), p.isShiftKeyDown())) == null) return InteractionResult.PASS;
        if (r != null) msg(sp, r, ChatFormatting.YELLOW);
        return InteractionResult.CONSUME;
    }

    /** 5.15.3c: manguera ya conectada a un depósito: la conecta a este generador (necesita la toma; 16 bloques). */
    private static String manguera(ServerPlayer p, GeneradorBlockEntity be, ItemStack mano) {
        var tag = mano.getTag();
        if (tag == null || !tag.contains("imcraft_dep")) {
            if (be.deposito == null) return "Primero da clic con la manguera en un depósito grande.";
            be.deposito = null;
            be.sync();
            return "Desconectaste la manguera del depósito.";
        }
        if (be.nivel(Casilla.DEPOSITO) < 2) return "Al generador le falta la toma para depósito grande.";
        BlockPos dep = BlockPos.of(tag.getLong("imcraft_dep"));
        var d = com.imcraft.profesiones.block.aceite.DepositoBlock.maestro(p.level(), dep);
        if (d == null) {
            tag.remove("imcraft_dep");
            return "Ese depósito ya no está.";
        }
        if (d.centro().distanceTo(be.getBlockPos().getCenter()) > 16) return "El depósito está a más de 16 bloques: la manguera no llega.";
        be.deposito = d.getBlockPos();
        be.sync();
        if (!p.getAbilities().instabuild) mano.shrink(1);
        p.serverLevel().playSound(null, be.getBlockPos(), SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.6F, 1.2F);
        return "Conectaste la manguera: el generador se llenará solo del depósito (" + d.nombre() + ").";
    }

    private static String id(ItemStack st) {
        return String.valueOf(ForgeRegistries.ITEMS.getKey(st.getItem()));
    }

    static boolean esLlave(ItemStack st) {
        ResourceLocation rl = ForgeRegistries.ITEMS.getKey(st.getItem());
        return rl != null && (rl.getPath().equals("wrench") || rl.toString().equals("imcraftprof:llave"));
    }

    /** Combustible con lo que traigas (mano o cursor): null si no es combustible. */
    @Nullable
    public static String combustible(ServerPlayer p, GeneradorBlockEntity be, ItemStack st, java.util.function.Consumer<ItemStack> poner, boolean shift) {
        if (id(st).equals("imcraftprof:garrafa_diesel")) return diesel(p, be, st, false);
        if (id(st).equals("imcraftprof:garrafa_biodiesel")) return diesel(p, be, st, true);   // 5.15.3a
        if (id(st).equals("imcraftprof:garrafa")) return shift ? sacarDiesel(p, be, st) : "La garrafa está vacía (Shift = sacar 10 L de diésel del tanque).";
        if (st.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent()) return gasolina(p, be, st, poner, shift);
        return null;
    }

    /** Bidón de Vehicle Restored (fuelium): lo vacía en el tanque; con Shift, saca gasolina del tanque al bidón. */
    private static String gasolina(ServerPlayer p, GeneradorBlockEntity be, ItemStack mano, java.util.function.Consumer<ItemStack> poner, boolean shift) {
        var fluido = ForgeRegistries.FLUIDS.getValue(FUELIUM);
        var h = mano.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).resolve().orElse(null);
        if (fluido == null || h == null || mano.getCount() != 1) return "Eso no sirve de combustible.";
        if (shift) {
            if (!"gasolina".equals(be.tipoComb) || be.combustible < 1) return "El tanque no tiene gasolina.";
            int cabe = h.fill(new FluidStack(fluido, (int) be.combustible), IFluidHandler.FluidAction.SIMULATE);
            if (cabe <= 0) return "El bidón está lleno.";
            int q = be.sacar(cabe);
            h.fill(new FluidStack(fluido, q), IFluidHandler.FluidAction.EXECUTE);
            poner.accept(h.getContainer());
            be.sync();
            return "Sacaste " + q / 1000.0 + " L de gasolina.";
        }
        FluidStack hay = h.drain(new FluidStack(fluido, Integer.MAX_VALUE), IFluidHandler.FluidAction.SIMULATE);
        if (hay.isEmpty()) return "El bidón no tiene gasolina.";
        String[] err = {""};
        int q = be.meter("gasolina", hay.getAmount(), err);
        if (q < 0) return err[0];
        h.drain(new FluidStack(fluido, q), IFluidHandler.FluidAction.EXECUTE);
        poner.accept(h.getContainer());
        p.serverLevel().playSound(null, be.getBlockPos(), SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.8F, 1F);
        be.sync();
        return String.format(java.util.Locale.ROOT, "Le echaste %.1f L de gasolina (%.1f / %d L).", q / 1000.0, be.combustible / 1000, be.capacidad() / 1000);
    }

    /** Garrafa de diésel (10 L): se vacía completa en el tanque y queda la garrafa. */
    private static String diesel(ServerPlayer p, GeneradorBlockEntity be, ItemStack mano, boolean bio) {
        if (be.capacidad() - be.combustible < 10000) return "No caben 10 L en el tanque.";
        String[] err = {""};
        if (be.meter("diesel", 10000, err) < 0) return err[0];
        if (bio) be.bio += 10000;
        if (!p.getAbilities().instabuild) {
            mano.shrink(1);
            GeneradorBlockEntity.dar(p, new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("imcraftprof", "garrafa"))));
        }
        p.serverLevel().playSound(null, be.getBlockPos(), SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.8F, 0.9F);
        be.sync();
        return String.format(java.util.Locale.ROOT, "Le echaste 10 L de %s (%.1f / %d L).", bio ? "biodiésel" : "diésel", be.combustible / 1000, be.capacidad() / 1000);
    }

    /** Shift + garrafa vacía: saca 10 L de diésel del tanque. */
    private static String sacarDiesel(ServerPlayer p, GeneradorBlockEntity be, ItemStack mano) {
        if (!"diesel".equals(be.tipoComb) || be.combustible < 10000) return "El tanque no tiene 10 L de diésel.";
        boolean bio = be.bio > be.combustible / 2;
        be.sacar(10000);
        mano.shrink(1);
        GeneradorBlockEntity.dar(p, new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("imcraftprof", bio ? "garrafa_biodiesel" : "garrafa_diesel"))));
        be.sync();
        return "Llenaste la garrafa con 10 L de diésel.";
    }

    private static void msg(ServerPlayer p, String s, ChatFormatting c) {
        p.displayClientMessage(Component.literal(s).withStyle(c), true);
    }
}
