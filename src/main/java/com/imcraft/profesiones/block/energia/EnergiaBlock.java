package com.imcraft.profesiones.block.energia;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.ForgeRegistries;
import com.imcraft.profesiones.block.ModBlocks;
import com.imcraft.profesiones.item.ModItems;
import com.imcraft.profesiones.server.Conocimiento;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Panel solar, molino de viento, generador de pedal y banco de baterías (4.19.0). Clic con mano vacía = estado
 * (en el pedal: pedalear; agachado = estado). Alambre de cobre = reparar. Kit = mejorar.
 */
public class EnergiaBlock extends BaseEntityBlock {

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty MEJORADO = BooleanProperty.create("mejorado");
    public static final BooleanProperty ACTIVO = BooleanProperty.create("activo");

    public final EnergiaTipo tipo;
    private final VoxelShape forma;

    public EnergiaBlock(EnergiaTipo tipo, Properties props) {
        super(props);
        this.tipo = tipo;
        this.forma = switch (tipo) {
            case PANEL_SOLAR -> Block.box(1, 0, 1, 15, 12, 15);
            case GENERADOR_PEDAL -> Block.box(0, 0, 0, 16, 16, 16);
            default -> Block.box(1, 0, 1, 15, 16, 15);
        };
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(MEJORADO, false).setValue(ACTIVO, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, MEJORADO, ACTIVO);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockState rotate(BlockState st, Rotation r) {
        return st.setValue(FACING, r.rotate(st.getValue(FACING)));
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState mirror(BlockState st, Mirror m) {
        return st.rotate(m.getRotation(st.getValue(FACING)));
    }

    @Override
    public VoxelShape getShape(BlockState st, BlockGetter lvl, BlockPos pos, CollisionContext ctx) {
        return forma;
    }

    @Override
    public RenderShape getRenderShape(BlockState st) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState st) {
        return new EnergiaBlockEntity(pos, st);
    }

    @Override
    public void onPlace(BlockState st, Level lvl, BlockPos pos, BlockState viejo, boolean mov) {
        super.onPlace(st, lvl, pos, viejo, mov);
        if (lvl instanceof ServerLevel sl && !viejo.is(this)) EnergiaData.get(sl).agregar(pos);
    }

    @Override
    public void onRemove(BlockState st, Level lvl, BlockPos pos, BlockState nuevo, boolean mov) {
        if (!nuevo.is(this) && lvl instanceof ServerLevel sl) EnergiaData.get(sl).quitar(pos);
        super.onRemove(st, lvl, pos, nuevo, mov);
    }

    @Override
    public InteractionResult use(BlockState st, Level lvl, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        ItemStack mano = p.getItemInHand(hand);
        boolean alambre = mano.is(ModItems.ALAMBRE_COBRE.get());
        String kit = kitDe(mano);
        boolean trapo = tipo == EnergiaTipo.PANEL_SOLAR && mano.is(ModItems.TRAPO.get());   // 5.15.0: limpiar el polvo
        MejoraEnergia mejora = MejoraEnergia.de(mano);   // 5.15.1
        boolean llave = p.isShiftKeyDown() && esLlave(mano);
        if (!mano.isEmpty() && !alambre && kit == null && !trapo && mejora == null && !llave) return InteractionResult.PASS;
        if (lvl.isClientSide) return InteractionResult.SUCCESS;
        if (!(lvl.getBlockEntity(pos) instanceof EnergiaBlockEntity be) || !(p instanceof ServerPlayer sp)) return InteractionResult.CONSUME;
        if (mano.isEmpty() && p.isShiftKeyDown() && be.auto != null) {   // 5.15.5: soltar las pinzas del auto
            be.soltarAuto(sp.serverLevel(), null);
            msg(sp, "Soltaste las pinzas del auto.", ChatFormatting.YELLOW);
            return InteractionResult.CONSUME;
        }
        if (llave) quitarMejora(sp, be);
        else if (mejora != null) ponerMejora(sp, be, mano, mejora);
        else if (trapo) {
            if (be.polvo < 1) msg(sp, "Ya está limpio.", ChatFormatting.GRAY);
            else {
                be.polvo = 0;
                be.setChanged();
                if (!p.getAbilities().instabuild) {
                    if (mano.isDamageableItem()) mano.hurtAndBreak(1, p, x -> x.broadcastBreakEvent(hand));
                    else if (lvl.random.nextInt(4) == 0) mano.shrink(1);
                }
                lvl.playSound(null, pos, SoundEvents.BRUSH_GENERIC, SoundSource.BLOCKS, 0.8F, 1.2F);
                msg(sp, "Limpiaste el panel: vuelve a dar todo.", ChatFormatting.GREEN);
            }
        } else if (alambre) reparar(sp, be, mano);
        else if (kit != null) instalar(sp, be, st, mano, kit);
        else if (tipo == EnergiaTipo.GENERADOR_PEDAL && !p.isShiftKeyDown())
            msg(sp, be.pedalear(sp) + " " + be.estadoTexto(), ChatFormatting.GRAY);
        else msg(sp, be.estadoTexto(), ChatFormatting.GRAY);
        return InteractionResult.CONSUME;
    }

    /** Alambre de cobre: quita 25 % de desgaste. Es un intento de electrónica: si falla, se va el alambre y da toque. */
    private static void reparar(ServerPlayer p, EnergiaBlockEntity be, ItemStack mano) {
        if (be.desgaste <= 0) {
            msg(p, "No le hace falta reparación.", ChatFormatting.GRAY);
            return;
        }
        if (!p.getAbilities().instabuild) mano.shrink(1);
        if (Conocimiento.intento(p, "electronica", -1)) {
            EnergiaBlockEntity.toque(p, be.getBlockPos());
            msg(p, "Se te cruzaron los cables: toque eléctrico y se echó a perder el alambre.", ChatFormatting.RED);
            return;
        }
        be.desgaste = Math.max(0, be.desgaste - 25);
        be.setChanged();
        p.serverLevel().playSound(null, be.getBlockPos(), SoundEvents.COPPER_PLACE, SoundSource.BLOCKS, 1F, 1.2F);
        msg(p, "Reparado. Desgaste: " + be.desgaste + " %.", ChatFormatting.GREEN);
    }

    /** Kit: convierte el básico en mejorado. Intento de electrónica: si falla, se quema parte del cableado (+20 % desgaste) y da toque; el kit no se pierde. */
    private void instalar(ServerPlayer p, EnergiaBlockEntity be, BlockState st, ItemStack mano, String kit) {
        if (!kit.equals(tipo.kit)) {
            msg(p, "Ese kit no es para " + tipo.nombre.toLowerCase() + ".", ChatFormatting.GOLD);
            return;
        }
        if (st.getValue(MEJORADO)) {
            msg(p, "Ya está mejorado.", ChatFormatting.GRAY);
            return;
        }
        if (Conocimiento.intento(p, "electronica", -1)) {
            EnergiaBlockEntity.toque(p, be.getBlockPos());
            be.desgaste = Math.min(100, be.desgaste + 20);
            be.setChanged();
            msg(p, "Conectaste mal: se quemó parte del cableado (desgaste " + be.desgaste + " %). Inténtalo otra vez.", ChatFormatting.RED);
            return;
        }
        if (!p.getAbilities().instabuild) mano.shrink(1);
        p.serverLevel().setBlock(be.getBlockPos(), st.setValue(MEJORADO, true), 3);
        p.serverLevel().playSound(null, be.getBlockPos(), SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 1F, 1F);
        msg(p, "Instalaste el kit: " + tipo.nombre + " mejorado.", ChatFormatting.GREEN);
    }

    /** 5.15.1: pone una mejora visible. Intento de su tema: si falla, se gasta el aparato (+10 %) y la pieza no se pierde. */
    private void ponerMejora(ServerPlayer p, EnergiaBlockEntity be, ItemStack mano, MejoraEnergia m) {
        if (m.tipo != tipo) {
            msg(p, m.nombre + " no es para " + tipo.nombre.toLowerCase() + ".", ChatFormatting.GOLD);
            return;
        }
        if (be.tiene(m)) {
            msg(p, "Ya tiene " + m.nombre.toLowerCase() + ".", ChatFormatting.GRAY);
            return;
        }
        if (Conocimiento.intento(p, m.habilidad, -1)) {
            if (m.habilidad.equals("electronica")) EnergiaBlockEntity.toque(p, be.getBlockPos());
            else p.hurt(p.serverLevel().damageSources().generic(), 2F);
            be.desgaste = Math.min(100, be.desgaste + 10);
            be.setChanged();
            msg(p, "No quedó bien puesta" + (m.habilidad.equals("electronica") ? " y te dio toque" : " y te machucaste") + " (desgaste "
                    + be.desgaste + " %). Inténtalo otra vez.", ChatFormatting.RED);
            return;
        }
        if (!p.getAbilities().instabuild) mano.shrink(1);
        be.ponerMejora(m, true);
        p.serverLevel().playSound(null, be.getBlockPos(), SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 1F, 1.1F);
        msg(p, "Pusiste " + m.nombre.toLowerCase() + ": " + m.efecto + ".", ChatFormatting.GREEN);
    }

    /** 5.15.1: Shift + llave quita la última mejora puesta y te la devuelve. */
    private void quitarMejora(ServerPlayer p, EnergiaBlockEntity be) {
        MejoraEnergia[] ms = MejoraEnergia.values();
        for (int i = ms.length - 1; i >= 0; i--) {
            MejoraEnergia m = ms[i];
            if (m.tipo != tipo || !be.tiene(m)) continue;
            be.ponerMejora(m, false);
            var it = ForgeRegistries.ITEMS.getValue(new ResourceLocation("imcraftprof", m.item));
            if (it != null) {
                ItemStack st = new ItemStack(it);
                if (!p.getInventory().add(st)) p.drop(st, false);
            }
            p.serverLevel().playSound(null, be.getBlockPos(), SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.8F, 1.2F);
            msg(p, "Quitaste " + m.nombre.toLowerCase() + ".", ChatFormatting.YELLOW);
            return;
        }
        msg(p, "No tiene mejoras que quitar.", ChatFormatting.GRAY);
    }

    /** Llaves que sirven (las del desguace): de Vehicle Restored, de Refurbished o la propia. */
    static boolean esLlave(ItemStack st) {
        if (st.isEmpty()) return false;
        ResourceLocation rl = ForgeRegistries.ITEMS.getKey(st.getItem());
        return rl != null && (rl.getPath().equals("wrench") || rl.toString().equals("imcraftprof:llave"));
    }

    @Nullable
    private static String kitDe(ItemStack st) {
        if (st.isEmpty()) return null;
        ResourceLocation rl = ForgeRegistries.ITEMS.getKey(st.getItem());
        if (rl == null || !rl.getNamespace().equals("imcraftprof")) return null;
        for (EnergiaTipo t : EnergiaTipo.values()) if (t.kit.equals(rl.getPath())) return t.kit;
        return null;
    }

    private static void msg(ServerPlayer p, String s, ChatFormatting c) {
        p.displayClientMessage(Component.literal(s).withStyle(c), true);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level lvl, BlockState st, BlockEntityType<T> type) {
        return lvl.isClientSide ? null : createTickerHelper(type, ModBlocks.ENERGIA_BE.get(), EnergiaBlockEntity::tick);
    }

    static EnergiaBlock de(BlockState st) {
        return (EnergiaBlock) st.getBlock();
    }
}
