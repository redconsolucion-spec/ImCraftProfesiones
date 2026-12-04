package com.imcraft.profesiones.almacen;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Contenedor (5.14.0). No tiene ventana: se usa con la terminal pegada a su toma (el frente, FACING). Al romperlo se
 * queda con lo de adentro (botín con copy_nbt) y pesa lo que carga.
 */
public class AlmacenBlock extends HorizontalDirectionalBlock implements EntityBlock, NodoTubo {

    /** 5.16.0: los tubos se le pegan por cualquier cara, pero el aire no sigue de largo por el contenedor. */
    @Override
    public boolean dejaPasar() {
        return false;
    }

    /** 5.14.2: candado puesto y marca de que lo forzaron (se ven en el bloque). */
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty CANDADO =
            net.minecraft.world.level.block.state.properties.BooleanProperty.create("candado");
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty FORZADO =
            net.minecraft.world.level.block.state.properties.BooleanProperty.create("forzado");
    /** 5.14.3: desgaste visible (0 bien, 1 desgastado, 2 muy dañado: óxido o madera podrida). */
    public static final net.minecraft.world.level.block.state.properties.IntegerProperty DESGASTE =
            net.minecraft.world.level.block.state.properties.IntegerProperty.create("desgaste", 0, 2);
    /** 5.14.4: agujero de rata (solo se ve en el de madera). */
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty AGUJERO =
            net.minecraft.world.level.block.state.properties.BooleanProperty.create("agujero");
    /** 5.14.5: equipos de frío (0 nada, 1 cámara fría, 2 cámara + congelador) y escarcha cuando está encendida. */
    public static final net.minecraft.world.level.block.state.properties.IntegerProperty CAMARA =
            net.minecraft.world.level.block.state.properties.IntegerProperty.create("camara", 0, 2);
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty HELADO =
            net.minecraft.world.level.block.state.properties.BooleanProperty.create("helado");
    /** Golpes de cizalla o palanca para que ceda el candado (uno cada 8 ticks: ~4 s). */
    public static final int GOLPES = 10;

    public final AlmacenRegistro.Tamano tamano;

    public AlmacenBlock(AlmacenRegistro.Tamano tamano, Properties props) {
        super(props);
        this.tamano = tamano;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(CANDADO, false).setValue(FORZADO, false).setValue(DESGASTE, 0).setValue(AGUJERO, false).setValue(CAMARA, 0).setValue(HELADO, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, CANDADO, FORZADO, DESGASTE, AGUJERO, CAMARA, HELADO);
    }

    /** Herramienta para forzar candados: cizalla o palanca (de cualquier mod). */
    public static boolean esForzador(ItemStack h) {
        if (h.is(com.imcraft.profesiones.item.ModItems.CIZALLA.get())) return true;
        String id = String.valueOf(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(h.getItem()));
        return id.contains("crowbar") || id.contains("palanca");
    }

    /**
     * Candado y forzar (lo usan el contenedor y la terminal). Devuelve el resultado si hizo algo, o null para seguir.
     * Clic con un candado de bodega: ponerlo. Shift + clic con la mano vacía (dueño): quitarlo.
     * Cizalla o palanca sobre uno ajeno con candado: golpes con ruido hasta que cede (queda la marca de forzado).
     */
    @Nullable
    public static InteractionResult candado(AlmacenBlockEntity be, Player p, InteractionHand hand, Level lvl, BlockPos donde) {
        ItemStack h = p.getItemInHand(hand);
        if (h.is(AlmacenRegistro.CANDADO.get())) {
            if (lvl.isClientSide) return InteractionResult.SUCCESS;
            if (be.candado()) p.displayClientMessage(Component.literal("Ya tiene candado.").withStyle(ChatFormatting.GRAY), true);
            else {
                be.ponerCandado(p.getUUID());
                if (!p.getAbilities().instabuild) h.shrink(1);
                lvl.playSound(null, donde, net.minecraft.sounds.SoundEvents.CHAIN_PLACE, net.minecraft.sounds.SoundSource.BLOCKS, 1f, 1.2f);
                p.displayClientMessage(Component.literal("Le pusiste candado: solo tú lo abres.").withStyle(ChatFormatting.GREEN), true);
            }
            return InteractionResult.CONSUME;
        }
        if (h.isEmpty() && p.isShiftKeyDown() && be.candado() && p.getUUID().equals(be.candadoDe())) {
            if (lvl.isClientSide) return InteractionResult.SUCCESS;
            be.quitarCandado();
            if (!p.getInventory().add(new ItemStack(AlmacenRegistro.CANDADO.get())))
                p.drop(new ItemStack(AlmacenRegistro.CANDADO.get()), false);
            lvl.playSound(null, donde, net.minecraft.sounds.SoundEvents.CHAIN_BREAK, net.minecraft.sounds.SoundSource.BLOCKS, 0.8f, 1.2f);
            return InteractionResult.CONSUME;
        }
        if (be.candado() && !be.puede(p) && esForzador(h)) {
            if (lvl.isClientSide) return InteractionResult.SUCCESS;
            long ahora = lvl.getGameTime();
            int n = be.golpe(ahora);
            if (n < 0) return InteractionResult.CONSUME;   // muy seguido: no cuenta
            boolean cede = n >= GOLPES;
            lvl.playSound(null, donde, net.minecraft.sounds.SoundEvents.CHAIN_HIT, net.minecraft.sounds.SoundSource.BLOCKS, 1.2f, 0.8f + lvl.random.nextFloat() * 0.3f);
            com.imcraft.profesiones.mochila.MochilaEventos.ruido(lvl, donde, 16);
            h.hurtAndBreak(1, p, x -> x.broadcastBreakEvent(hand));
            if (cede) {
                be.forzar(p.getName().getString());
                lvl.playSound(null, donde, net.minecraft.sounds.SoundEvents.ANVIL_LAND, net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 1.5f);
                p.displayClientMessage(Component.literal("¡Cedió el candado! (hizo mucho ruido)").withStyle(ChatFormatting.GOLD), true);
            } else p.displayClientMessage(Component.literal("Forzando el candado… " + (be.golpes() * 100 / GOLPES) + " %")
                    .withStyle(ChatFormatting.YELLOW), true);
            return InteractionResult.CONSUME;
        }
        return null;
    }

    // ------------------------------------------------------------------ frío (5.14.5)

    /** Instalar la cámara fría o el congelador con clic (en el contenedor o su terminal). */
    @Nullable
    public static InteractionResult equipo(AlmacenBlockEntity be, Player p, InteractionHand hand, Level lvl, BlockPos donde) {
        ItemStack h = p.getItemInHand(hand);
        boolean cam = h.is(AlmacenRegistro.CAMARA_FRIA.get()), cong = h.is(AlmacenRegistro.CONGELADOR.get());
        if (!cam && !cong) return null;
        if (lvl.isClientSide) return InteractionResult.SUCCESS;
        be.revisar();
        String no = be.esMadera() ? "Solo va en los de metal (gabinete, contenedor o bóveda)."
                : cam && be.camara() ? "Ya tiene cámara fría."
                : cong && !be.camara() ? "Primero ponle la cámara fría; el congelador va con ella."
                : cong && be.congelador() ? "Ya tiene congelador." : null;
        if (no == null && cong) {
            long aparta = (long) Math.floor(be.tamano().lugares * com.imcraft.profesiones.config.KitConfig.settings().congelador_parte);
            if (be.usados() > be.capacidad() - aparta)
                no = "Hazle espacio: el congelador aparta " + Math.round(com.imcraft.profesiones.config.KitConfig.settings().congelador_parte * 100)
                        + " % del contenedor.";
        }
        if (no != null) {
            p.displayClientMessage(Component.literal(no).withStyle(ChatFormatting.GOLD), true);
            return InteractionResult.CONSUME;
        }
        if (cam) be.ponerCamara();
        else be.ponerCongelador();
        if (!p.getAbilities().instabuild) h.shrink(1);
        if (p instanceof net.minecraft.server.level.ServerPlayer sp) com.imcraft.profesiones.server.SkillData.addXp(sp, "electronica", 5);
        lvl.playSound(null, donde, net.minecraft.sounds.SoundEvents.IRON_TRAPDOOR_CLOSE, net.minecraft.sounds.SoundSource.BLOCKS, 0.9f, 0.7f);
        p.displayClientMessage(Component.literal(cam ? "Instalaste la cámara fría: con luz, la comida dura como en el refri."
                : "Instalaste el congelador: en la terminal, pestaña «Congelador».").withStyle(ChatFormatting.GREEN), true);
        return InteractionResult.CONSUME;
    }

    // ------------------------------------------------------------------ deterioro (5.14.3)

    @Override
    public boolean isRandomlyTicking(BlockState st) {
        return true;
    }

    @Override
    public void randomTick(BlockState st, net.minecraft.server.level.ServerLevel lvl, BlockPos pos, net.minecraft.util.RandomSource r) {
        if (lvl.getBlockEntity(pos) instanceof AlmacenBlockEntity be) be.revisar();
    }

    /**
     * Mantenimiento con clic derecho. Madera: 2 tablones en la mano + 4 clavos en el inventario (+20). Metal: una placa en
     * la mano + 4 remaches en el inventario (+20), o el cepillo de alambre para quitar el óxido (+8, hasta 90). Los dos:
     * sebo = protección por 30 días (se desgasta a la mitad) y +3.
     */
    @Nullable
    public static InteractionResult mantenimiento(AlmacenBlockEntity be, Player p, InteractionHand hand, Level lvl, BlockPos donde) {
        ItemStack h = p.getItemInHand(hand);
        if (h.isEmpty()) return null;
        boolean madera = be.esMadera();
        String id = String.valueOf(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(h.getItem()));
        boolean sebo = h.is(com.imcraft.profesiones.item.ModItems.SEBO.get());
        boolean tablones = madera && h.is(net.minecraft.tags.ItemTags.PLANKS);
        boolean placa = !madera && h.getItem() instanceof com.imcraft.profesiones.item.PiezaItem pi && pi.forma.equals("placa");
        boolean cepillo = !madera && id.equals("imcraftprof:cepillo_alambre");
        if (!sebo && !tablones && !placa && !cepillo) return null;
        if (lvl.isClientSide) return InteractionResult.SUCCESS;
        be.revisar();
        if (be.estadoActual() >= 100 && !sebo && !(tablones && be.agujero())) {
            p.displayClientMessage(Component.literal("Está como nuevo.").withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.CONSUME;
        }
        net.minecraft.world.item.Item clavo = madera ? com.imcraft.profesiones.item.ModItems.CLAVOS.get() : com.imcraft.profesiones.item.ModItems.REMACHES.get();
        boolean instant = p.getAbilities().instabuild;
        if ((tablones || placa) && !instant && contar(p, clavo) < 4) {
            p.displayClientMessage(Component.literal("Te faltan 4 " + (madera ? "clavos" : "remaches") + " en el inventario.")
                    .withStyle(ChatFormatting.GOLD), true);
            return InteractionResult.CONSUME;
        }
        if (tablones && !instant && h.getCount() < 2) {
            p.displayClientMessage(Component.literal("Necesitas 2 tablones.").withStyle(ChatFormatting.GOLD), true);
            return InteractionResult.CONSUME;
        }
        if (cepillo && be.estadoActual() >= 90) {
            p.displayClientMessage(Component.literal("Ya no tiene óxido que quitar: le falta lámina nueva (placa y remaches).")
                    .withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.CONSUME;
        }
        double puntos = sebo ? 3 : cepillo ? Math.min(8, 90 - be.estadoActual()) : 20;
        boolean tapa = tablones && be.agujero();   // 5.14.4: los tablones tapan el agujero de rata
        if (!be.arreglar(puntos, sebo ? 30 : 0)) return InteractionResult.CONSUME;
        if (tapa) be.taparAgujero();
        if (!instant) {
            if (cepillo) h.hurtAndBreak(1, p, x -> x.broadcastBreakEvent(hand));
            else h.shrink(tablones ? 2 : 1);
            if (tablones || placa) gastar(p, clavo, 4);
        }
        if (p instanceof net.minecraft.server.level.ServerPlayer sp)
            com.imcraft.profesiones.server.SkillData.addXp(sp, madera ? "carpinteria" : "mecanica", sebo ? 1 : 3);
        lvl.playSound(null, donde, sebo ? net.minecraft.sounds.SoundEvents.HONEY_BLOCK_PLACE : madera
                ? net.minecraft.sounds.SoundEvents.WOOD_PLACE : net.minecraft.sounds.SoundEvents.ANVIL_USE,
                net.minecraft.sounds.SoundSource.BLOCKS, 0.7f, 1.2f);
        p.displayClientMessage(Component.literal(String.format(Locale.ROOT, sebo ? "Le pusiste sebo: aguanta más (estado %.0f %%)."
                : "Lo reparaste: estado %.0f %%.", be.estadoActual())
                + (tapa ? (be.ratas() > 0 ? " Tapaste el agujero… con la rata adentro." : " Tapaste el agujero de rata.") : ""))
                .withStyle(ChatFormatting.GREEN), true);
        return InteractionResult.CONSUME;
    }

    private static int contar(Player p, net.minecraft.world.item.Item it) {
        int n = 0;
        for (ItemStack x : p.getInventory().items) if (x.is(it)) n += x.getCount();
        return n;
    }

    private static void gastar(Player p, net.minecraft.world.item.Item it, int n) {
        for (ItemStack x : p.getInventory().items) {
            if (n <= 0) return;
            if (!x.is(it)) continue;
            int k = Math.min(n, x.getCount());
            x.shrink(k);
            n -= k;
        }
    }

    /** Con candado ajeno no se puede picar: hay que forzarlo primero. */
    @Override
    public float getDestroyProgress(BlockState st, Player p, net.minecraft.world.level.BlockGetter lvl, BlockPos pos) {
        if (lvl.getBlockEntity(pos) instanceof AlmacenBlockEntity be && !be.puede(p)) return 0f;
        return super.getDestroyProgress(st, p, lvl, pos);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockState rotate(BlockState st, Rotation rot) {
        return st.setValue(FACING, rot.rotate(st.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState st, Mirror m) {
        return st.rotate(m.getRotation(st.getValue(FACING)));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState st) {
        return new AlmacenBlockEntity(pos, st);
    }

    @Override
    public void setPlacedBy(Level lvl, BlockPos pos, BlockState st, @Nullable LivingEntity quien, ItemStack item) {
        super.setPlacedBy(lvl, pos, st, quien, item);
        if (!lvl.isClientSide && lvl.getBlockEntity(pos) instanceof AlmacenBlockEntity be) {
            if (quien instanceof Player p && be.dueno() == null) be.dueno(p.getUUID());
            be.reiniciarReloj();   // 5.14.3: lo que pasó guardado como objeto no lo desgasta
            be.estado();   // 5.14.2: el candado que traía se ve
        }
    }

    /** Sin ventana: dice qué tan lleno va y que le falta la terminal. Con un bloque en la mano, deja ponerlo (la terminal). */
    @Override
    public InteractionResult use(BlockState st, Level lvl, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        if (lvl.getBlockEntity(pos) instanceof AlmacenBlockEntity be0) {
            InteractionResult r = candado(be0, p, hand, lvl, pos);
            if (r != null) return r;
        }
        if (lvl.getBlockEntity(pos) instanceof AlmacenBlockEntity be1 && be1.puede(p)) {
            InteractionResult r = Ratas.usar(be1, p, hand, lvl, pos, false);   // 5.14.4: trampa y veneno
            if (r != null) return r;
            r = equipo(be1, p, hand, lvl, pos);   // 5.14.5: cámara fría y congelador
            if (r != null) return r;
            r = mantenimiento(be1, p, hand, lvl, pos);   // 5.14.3
            if (r != null) return r;
        }
        if (p.getItemInHand(hand).getItem() instanceof BlockItem) return InteractionResult.PASS;
        if (lvl.isClientSide) return InteractionResult.SUCCESS;
        if (lvl.getBlockEntity(pos) instanceof AlmacenBlockEntity be) {
            be.revisar();
            double pct = be.usados() * 100.0 / be.capacidad();
            p.displayClientMessage(Component.literal(String.format(Locale.ROOT, "%s: %.1f %% lleno (%s de %s lugares, %d tipos). ",
                    tamano.nombre, pct, AlmacenItem.miles((long) Math.ceil(be.usados())), AlmacenItem.miles(be.capacidad()), be.datos().size()))
                    .withStyle(ChatFormatting.GOLD)
                    .append(Component.literal(String.format(Locale.ROOT, "Estado %.0f %%%s. ", be.estadoActual(),
                            be.atorado() ? " (atorado: repáralo)" : be.tratado() ? ", con sebo" : ""))
                            .withStyle(be.estadoActual() < 25 ? ChatFormatting.RED : be.estadoActual() < 60 ? ChatFormatting.YELLOW : ChatFormatting.GRAY))
                    .append(Component.literal(Ratas.senas(be)).withStyle(ChatFormatting.RED))
                    .append(Component.literal(!be.camara() ? "" : (be.encendida() ? "Cámara fría encendida" : "Cámara fría sin luz")
                            + (be.congelador() ? " (con congelador). " : ". ")).withStyle(be.encendida() ? ChatFormatting.AQUA : ChatFormatting.GRAY))
                    .append(Component.literal(be.candado() ? (be.puede(p) ? "Con tu candado. " : "Tiene candado. ")
                            : be.forzado() ? "Lo forzaron. " : "").withStyle(be.forzado() && !be.candado() ? ChatFormatting.RED : ChatFormatting.GRAY))
                    .append(Component.literal("Se usa con una terminal pegada a la toma del frente.").withStyle(ChatFormatting.GRAY)), true);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState st) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState st, Level lvl, BlockPos pos) {
        if (!(lvl.getBlockEntity(pos) instanceof AlmacenBlockEntity be) || be.usados() <= 0) return 0;
        return 1 + (int) Math.floor(be.usados() / be.capacidad() * 14);
    }
}
