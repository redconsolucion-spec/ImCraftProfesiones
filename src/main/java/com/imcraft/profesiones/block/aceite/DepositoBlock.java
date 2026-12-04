package com.imcraft.profesiones.block.aceite;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.block.ModBlocks;
import com.imcraft.profesiones.item.ModItems;
import com.imcraft.profesiones.item.PiezaItem;
import com.imcraft.profesiones.server.Conocimiento;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Depósito grande (5.15.3c): tanque cilíndrico de 2×2 y 3 de alto. PARTE = y·4 + dz·2 + dx desde la esquina (parte 0,
 * que guarda todo). Clic: garrafas de diésel o biodiésel, bidón de gasolina (Shift = sacar), manguera (luego clic en un
 * generador con toma), placa de acero + electrodos = parchar una fuga; mano vacía = nivel. Golpes y explosiones lo agujeran.
 */
public class DepositoBlock extends BaseEntityBlock {

    public static final IntegerProperty PARTE = IntegerProperty.create("parte", 0, 11);
    private static final ResourceLocation FUELIUM = new ResourceLocation("vehicle_restored", "fuelium");

    public DepositoBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(PARTE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(PARTE);
    }

    static BlockPos desde(BlockPos origen, int parte) {
        return origen.offset(parte % 2, parte / 4, (parte / 2) % 2);
    }

    public static BlockPos principal(BlockPos pos, BlockState st) {
        int p = st.getValue(PARTE);
        return pos.offset(-(p % 2), -(p / 4), -((p / 2) % 2));
    }

    /** El depósito al que pertenece este bloque, si es parte de uno. */
    @Nullable
    public static DepositoBlockEntity maestro(Level l, BlockPos pos) {
        BlockState st = l.getBlockState(pos);
        if (!(st.getBlock() instanceof DepositoBlock)) return null;
        return l.getBlockEntity(principal(pos, st)) instanceof DepositoBlockEntity d ? d : null;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockPos o = ctx.getClickedPos();
        for (int k = 1; k < 12; k++) {
            BlockPos q = desde(o, k);
            if (!ctx.getLevel().getBlockState(q).canBeReplaced(ctx) || !ctx.getLevel().isInWorldBounds(q)) return null;
        }
        return defaultBlockState();
    }

    @Override
    public void setPlacedBy(Level l, BlockPos pos, BlockState st, @Nullable LivingEntity quien, ItemStack item) {
        super.setPlacedBy(l, pos, st, quien, item);
        if (!l.isClientSide) for (int k = 1; k < 12; k++) l.setBlock(desde(pos, k), st.setValue(PARTE, k), 3);
    }

    @Override
    public void playerWillDestroy(Level l, BlockPos pos, BlockState st, Player p) {
        if (!l.isClientSide && p.isCreative() && l.getBlockEntity(principal(pos, st)) instanceof DepositoBlockEntity d) d.getPersistentData().putBoolean("sinSoltar", true);
        super.playerWillDestroy(l, pos, st, p);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState st, Level l, BlockPos pos, BlockState nuevo, boolean mov) {
        if (!st.is(nuevo.getBlock()) && l instanceof ServerLevel sl) {
            BlockPos o = principal(pos, st);
            if (st.getValue(PARTE) == 0 && l.getBlockEntity(pos) instanceof DepositoBlockEntity d && !d.getPersistentData().getBoolean("sinSoltar")) {
                ItemStack it = new ItemStack(this);
                if (d.litros > 0 || d.fugas > 0) BlockItem.setBlockEntityData(it, ModBlocks.DEPOSITO_BE.get(), d.saveWithoutMetadata());
                Block.popResource(sl, pos, it);
            }
            super.onRemove(st, l, pos, nuevo, mov);
            for (int k = 0; k < 12; k++) {
                BlockPos q = desde(o, k);
                if (!q.equals(pos) && l.getBlockState(q).is(this)) l.setBlock(q, Blocks.AIR.defaultBlockState(), 3);
            }
            return;
        }
        super.onRemove(st, l, pos, nuevo, mov);
    }

    @Override
    public RenderShape getRenderShape(BlockState st) {
        return RenderShape.MODEL;
    }

    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState st, BlockGetter l, BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext ctx) {
        return Block.box(0, 0, 0, 16, 16, 16);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState st) {
        return st.getValue(PARTE) == 0 ? new DepositoBlockEntity(pos, st) : null;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState st, BlockEntityType<T> type) {
        return l.isClientSide || st.getValue(PARTE) != 0 ? null : createTickerHelper(type, ModBlocks.DEPOSITO_BE.get(), DepositoBlockEntity::tick);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void attack(BlockState st, Level l, BlockPos pos, Player p) {
        // un golpe fuerte (con algo en la mano) a veces lo agujera
        if (!l.isClientSide && !p.getMainHandItem().isEmpty() && l.random.nextFloat() < 0.08F
                && l.getBlockEntity(principal(pos, st)) instanceof DepositoBlockEntity d && d.fugas < 3) {
            d.fugas++;
            d.sync();
            l.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.5F, 1.6F);
            p.displayClientMessage(Component.literal("¡Le hiciste un agujero al depósito! Está goteando.").withStyle(ChatFormatting.RED), true);
        }
        super.attack(st, l, pos, p);
    }

    @Override
    public InteractionResult use(BlockState st, Level l, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        if (l.isClientSide) return InteractionResult.SUCCESS;
        if (!(l.getBlockEntity(principal(pos, st)) instanceof DepositoBlockEntity d) || !(p instanceof ServerPlayer sp)) return InteractionResult.CONSUME;
        ItemStack mano = p.getItemInHand(hand);
        String id = String.valueOf(ForgeRegistries.ITEMS.getKey(mano.getItem()));
        String r;
        if (mano.isEmpty()) r = d.estado();
        else if (mano.is(ModItems.MANGUERA.get())) {
            mano.getOrCreateTag().putLong("imcraft_dep", d.getBlockPos().asLong());
            r = "Manguera conectada al depósito: ahora clic en un generador con toma (hasta 16 bloques).";
        } else if (mano.getItem() instanceof PiezaItem pi && pi.forma.equals("placa") && "acero".equals(PiezaItem.metal(mano))) {
            r = parchar(sp, d, mano);
        } else if (id.equals("imcraftprof:garrafa_diesel") || id.equals("imcraftprof:garrafa_biodiesel")) {
            boolean bio = id.endsWith("biodiesel");
            double q = d.meter("diesel", 10, bio ? 10 : 0);
            if (q < 0) r = "El depósito tiene gasolina: no lo mezcles.";
            else if (q < 10) {
                if (q > 0) d.sacar(q);
                r = "No caben 10 L.";
            } else {
                if (!p.getAbilities().instabuild) {
                    mano.shrink(1);
                    ItemHandlerHelper.giveItemToPlayer(sp, new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(ImcraftProfesiones.MODID, "garrafa"))));
                }
                l.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.8F, 0.9F);
                r = d.estado();
            }
        } else if (id.equals("imcraftprof:garrafa") && p.isShiftKeyDown()) {
            if (!"diesel".equals(d.tipo) || d.litros < 10) r = "No tiene 10 L de diésel o biodiésel.";
            else {
                boolean bio = d.bio > d.litros / 2;
                d.sacar(10);
                mano.shrink(1);
                ItemHandlerHelper.giveItemToPlayer(sp, new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(ImcraftProfesiones.MODID,
                        bio ? "garrafa_biodiesel" : "garrafa_diesel"))));
                r = "Llenaste la garrafa. " + d.estado();
            }
        } else if (mano.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent()) {
            r = gasolina(sp, d, hand, mano);
        } else return InteractionResult.PASS;
        sp.displayClientMessage(Component.literal(r).withStyle(ChatFormatting.YELLOW), true);
        return InteractionResult.CONSUME;
    }

    private static String parchar(ServerPlayer p, DepositoBlockEntity d, ItemStack placa) {
        if (d.fugas <= 0) return "No tiene fugas.";
        var inv = p.getInventory();
        int e = -1;
        for (int i = 0; i < inv.getContainerSize(); i++)
            if ("imcraftprof:electrodos".equals(String.valueOf(ForgeRegistries.ITEMS.getKey(inv.getItem(i).getItem())))) { e = i; break; }
        if (e < 0 && !p.getAbilities().instabuild) return "Para soldar el parche necesitas electrodos en el inventario.";
        if (!p.getAbilities().instabuild) {
            placa.shrink(1);
            inv.getItem(e).shrink(1);
        }
        if (Conocimiento.intento(p, "herreria", -1)) return "El parche no quedó: sigue goteando.";
        d.fugas--;
        d.sync();
        p.serverLevel().playSound(null, d.getBlockPos(), SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.6F, 1.3F);
        return d.fugas > 0 ? "Parchaste una fuga (quedan " + d.fugas + ")." : "Parchaste la fuga: ya no gotea.";
    }

    private static String gasolina(ServerPlayer p, DepositoBlockEntity d, InteractionHand hand, ItemStack mano) {
        var fluido = ForgeRegistries.FLUIDS.getValue(FUELIUM);
        var h = mano.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).resolve().orElse(null);
        if (fluido == null || h == null || mano.getCount() != 1) return "Eso no sirve.";
        if (p.isShiftKeyDown()) {
            if (!"gasolina".equals(d.tipo) || d.litros < 0.5) return "El depósito no tiene gasolina.";
            int cabe = h.fill(new FluidStack(fluido, (int) (d.litros * 1000)), IFluidHandler.FluidAction.SIMULATE);
            if (cabe <= 0) return "El bidón está lleno.";
            d.sacar(cabe / 1000.0);
            h.fill(new FluidStack(fluido, cabe), IFluidHandler.FluidAction.EXECUTE);
            p.setItemInHand(hand, h.getContainer());
            return String.format(Locale.ROOT, "Sacaste %.1f L de gasolina.", cabe / 1000.0);
        }
        FluidStack hay = h.drain(new FluidStack(fluido, Integer.MAX_VALUE), IFluidHandler.FluidAction.SIMULATE);
        if (hay.isEmpty()) return "El bidón no tiene gasolina.";
        double q = d.meter("gasolina", hay.getAmount() / 1000.0, 0);
        if (q < 0) return "El depósito tiene diésel: no lo mezcles.";
        if (q <= 0) return "El depósito está lleno.";
        h.drain(new FluidStack(fluido, (int) Math.round(q * 1000)), IFluidHandler.FluidAction.EXECUTE);
        p.setItemInHand(hand, h.getContainer());
        p.serverLevel().playSound(null, d.getBlockPos(), SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.8F, 1F);
        return String.format(Locale.ROOT, "Echaste %.1f L de gasolina. %s", q, d.estado());
    }

    /** Las explosiones cerca (6 bloques) le abren fugas. */
    @Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
    public static final class Eventos {
        @SubscribeEvent
        public static void onExplosion(ExplosionEvent.Detonate e) {
            if (!(e.getLevel() instanceof ServerLevel l)) return;
            Vec3 c = e.getExplosion().getPosition();
            for (DepositoBlockEntity d : DepositoBlockEntity.de(l)) {
                if (d.centro().distanceToSqr(c) > 49 || d.fugas >= 3) continue;
                d.fugas = Math.min(3, d.fugas + 1 + l.random.nextInt(2));
                d.sync();
            }
        }

        private Eventos() {}
    }
}
