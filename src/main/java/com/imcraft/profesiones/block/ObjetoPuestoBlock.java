package com.imcraft.profesiones.block;

import com.imcraft.profesiones.ImcraftProfesiones;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

/**
 * Objetos puestos en el mundo como decoración (4.20.0): agachado + clic derecho en la cara de arriba de un bloque sólido
 * con un objeto de {@link Colocables}. Los de tipo PILA se apilan en el mismo bloque (clic agachado sobre la pila).
 * Los de tipo MONTON crecen de {@link Colocables#porClic} en {@link Colocables#porClic}. Clic con la mano vacía
 * levanta el de arriba (un montón se levanta completo). Se dibujan con su modelo 3D (ObjetoPuestoRenderer).
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public class ObjetoPuestoBlock extends BaseEntityBlock {

    public ObjetoPuestoBlock(Properties props) {
        super(props);
    }

    @SubscribeEvent
    public static void onClick(PlayerInteractEvent.RightClickBlock e) {
        Player p = e.getEntity();
        if (!p.isShiftKeyDown()) return;
        ItemStack mano = e.getItemStack();
        Colocables.Spec s = Colocables.de(mano);
        if (s == null) return;
        Level lvl = e.getLevel();
        BlockPos clic = e.getPos();
        // agachado con trapo, atizador, cepillo o repuestos sobre una mesa propia: se limpia o repara, no se pone
        if (mano.getItem() instanceof com.imcraft.profesiones.item.LimpiezaItem
                && lvl.getBlockState(clic).getBlock() instanceof com.imcraft.profesiones.block.mesa.MesaBlock) return;
        BlockPos pos;
        if (lvl.getBlockState(clic).is(ModBlocks.OBJETO_PUESTO.get())) pos = clic;
        else {
            if (e.getFace() != Direction.UP) return;
            pos = clic.above();
            boolean libre = lvl.getBlockState(pos).canBeReplaced() && lvl.getFluidState(pos).isEmpty()
                    && lvl.getBlockState(clic).isFaceSturdy(lvl, clic, Direction.UP);
            if (!libre && !lvl.getBlockState(pos).is(ModBlocks.OBJETO_PUESTO.get())) return;
        }
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if (lvl.isClientSide) return;

        float giro = p.getDirection().getOpposite().toYRot();
        if (s.tipo() == Colocables.Tipo.PILA) giro += (lvl.random.nextFloat() - 0.5F) * 24F;
        int n = s.tipo() == Colocables.Tipo.MONTON ? Math.min(Colocables.porClic(mano), mano.getCount()) : 1;
        ObjetoPuestoBlockEntity be;
        if (lvl.getBlockEntity(pos) instanceof ObjetoPuestoBlockEntity ya) {
            if (!ya.cabe(s, mano)) {
                p.displayClientMessage(Component.literal("Ya no cabe más aquí.").withStyle(ChatFormatting.GRAY), true);
                return;
            }
            if (s.tipo() == Colocables.Tipo.MONTON) {
                int k = ya.agregar(n);
                if (!p.getAbilities().instabuild) mano.shrink(k);
                lvl.playSound(null, pos, sonido(mano, s), SoundSource.BLOCKS, 0.8F, 1.0F);
                return;
            }
            be = ya;
        } else {
            lvl.setBlock(pos, ModBlocks.OBJETO_PUESTO.get().defaultBlockState(), 3);
            if (!(lvl.getBlockEntity(pos) instanceof ObjetoPuestoBlockEntity nuevo)) return;
            be = nuevo;
        }
        be.poner(mano.copyWithCount(n), giro);
        if (!p.getAbilities().instabuild) mano.shrink(n);
        lvl.playSound(null, pos, sonido(mano, s), SoundSource.BLOCKS, 0.8F, 1.0F);
    }

    private static SoundEvent sonido(ItemStack st, Colocables.Spec s) {
        if (s.papel()) return SoundEvents.BOOK_PUT;
        String id = String.valueOf(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(st.getItem()));
        if (id.endsWith("_barro")) return SoundEvents.MUD_BRICKS_PLACE;
        if (id.endsWith("fundente")) return SoundEvents.SAND_PLACE;
        return s.tipo() == Colocables.Tipo.GRANDE ? SoundEvents.METAL_PLACE : SoundEvents.CHAIN_PLACE;
    }

    @Override
    public InteractionResult use(BlockState st, Level lvl, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        if (!p.getItemInHand(hand).isEmpty()) return InteractionResult.PASS;
        if (lvl.isClientSide) return InteractionResult.SUCCESS;
        if (!(lvl.getBlockEntity(pos) instanceof ObjetoPuestoBlockEntity be)) return InteractionResult.CONSUME;
        ItemStack st2 = be.quitarArriba();
        if (be.objetos.isEmpty()) lvl.removeBlock(pos, false);
        if (!st2.isEmpty() && !p.addItem(st2)) p.drop(st2, false);
        lvl.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.5F, 1.0F);
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState st, Level lvl, BlockPos pos, BlockState nuevo, boolean mov) {
        if (!st.is(nuevo.getBlock()) && lvl.getBlockEntity(pos) instanceof ObjetoPuestoBlockEntity be) {
            for (ObjetoPuestoBlockEntity.Puesto o : be.objetos) Block.popResource(lvl, pos, o.item());
            be.objetos.clear();
        }
        super.onRemove(st, lvl, pos, nuevo, mov);
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter lvl, BlockPos pos, BlockState st) {
        if (lvl.getBlockEntity(pos) instanceof ObjetoPuestoBlockEntity be && !be.objetos.isEmpty())
            return be.objetos.get(be.objetos.size() - 1).item().copyWithCount(1);
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canSurvive(BlockState st, LevelReader lvl, BlockPos pos) {
        return lvl.getBlockState(pos.below()).isFaceSturdy(lvl, pos.below(), Direction.UP);
    }

    @Override
    public BlockState updateShape(BlockState st, Direction dir, BlockState vecino, LevelAccessor lvl, BlockPos pos, BlockPos vecinoPos) {
        return dir == Direction.DOWN && !canSurvive(st, lvl, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(st, dir, vecino, lvl, pos, vecinoPos);
    }

    private static boolean grande(BlockGetter lvl, BlockPos pos) {
        if (!(lvl.getBlockEntity(pos) instanceof ObjetoPuestoBlockEntity be) || be.objetos.isEmpty()) return false;
        Colocables.Spec s = Colocables.de(be.objetos.get(0).item());
        return s != null && s.tipo() == Colocables.Tipo.GRANDE;
    }

    @Override
    public VoxelShape getShape(BlockState st, BlockGetter lvl, BlockPos pos, CollisionContext ctx) {
        float alto = lvl.getBlockEntity(pos) instanceof ObjetoPuestoBlockEntity be ? be.alto() : 0.1F;
        double h = Math.max(1.0, Math.min(16.0, alto * 16.0));
        return grande(lvl, pos) ? Block.box(3, 0, 3, 13, h, 13) : Block.box(2, 0, 2, 14, h, 14);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState st, BlockGetter lvl, BlockPos pos, CollisionContext ctx) {
        return grande(lvl, pos) ? getShape(st, lvl, pos, ctx) : Shapes.empty();
    }

    @Override
    public RenderShape getRenderShape(BlockState st) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState st) {
        return new ObjetoPuestoBlockEntity(pos, st);
    }
}
