package com.imcraft.profesiones.world;

import com.imcraft.profesiones.ImcraftProfesiones;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Coloca los muebles de otros mods que Lost Cities no sabe llenar de botín (casilleros de Assorted Storage,
 * cajas fuertes de Steelhold, vitrinas de TaCZ, la bomba de gasolina...).
 *
 * El generador de edificios (tools/lcgen.py) deja en su lugar un barril con una tabla de botín especial:
 * {@code imcraftprof:poner/<mod>/<bloque>/<tabla>} (tabla "-" = sin botín). El "facing" del barril es el valor
 * que lleva la propiedad "facing" del mueble (lcgen ya resolvió si en ese mod es el frente o la espalda).
 * Cuando el edificio ya quedó orientado hacia la calle, aquí se cambia el barril por el mueble real y se
 * llena con la tabla de botín. Si el mod del mueble no está instalado, se queda el barril con su botín.
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class FurniturePlacer {

    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("imcraftprof/muebles");
    public static final String PREFIX = "imcraftprof:poner/";
    private static final Queue<long[]> QUEUE = new ConcurrentLinkedQueue<>();
    private static final int MAX_QUEUE = 4000;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static int placed;
    private static final java.util.Set<String> warned = java.util.concurrent.ConcurrentHashMap.newKeySet();

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!event.isNewChunk() || !(event.getChunk() instanceof LevelChunk)) return;
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        if (QUEUE.size() < MAX_QUEUE) QUEUE.add(new long[]{event.getChunk().getPos().toLong(), 0});
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || QUEUE.isEmpty()) return;
        ServerLevel level = event.getServer().overworld();
        int budget = QUEUE.size();
        for (int i = 0; i < 4 && budget-- > 0 && !QUEUE.isEmpty(); i++) {
            long[] e = QUEUE.poll();
            ChunkPos cp = new ChunkPos(e[0]);
            try {
                if (!level.hasChunk(cp.x, cp.z) || !BuildingOrienter.settled(level, cp.x, cp.z)) {
                    if (e[1] < 600) QUEUE.add(new long[]{e[0], e[1] + 1});
                    continue;
                }
                processChunk(level, level.getChunk(cp.x, cp.z));
            } catch (RuntimeException ex) {
                LOG.warn("No se pudieron colocar los muebles en {}", cp, ex);
            }
        }
    }

    /** Busca los barriles marcados en un chunk y los cambia por su mueble. */
    public static int processChunk(ServerLevel level, LevelChunk chunk) {
        List<BlockPos> found = new ArrayList<>();
        for (BlockEntity be : chunk.getBlockEntities().values()) {
            if (be instanceof BarrelBlockEntity && marker(be) != null) found.add(be.getBlockPos().immutable());
        }
        int n = 0;
        for (BlockPos p : found) if (place(level, p)) n++;
        return n;
    }

    /** Lo mismo para un área (catálogo de edificios). */
    public static int processArea(ServerLevel level, BlockPos min, BlockPos max) {
        int n = 0;
        for (int cx = min.getX() >> 4; cx <= max.getX() >> 4; cx++)
            for (int cz = min.getZ() >> 4; cz <= max.getZ() >> 4; cz++)
                n += processChunk(level, level.getChunk(cx, cz));
        return n;
    }

    private static String marker(BlockEntity be) {
        String t = be.saveWithoutMetadata().getString("LootTable");
        return t.startsWith(PREFIX) ? t.substring(PREFIX.length()) : null;
    }

    private static boolean place(ServerLevel level, BlockPos pos) {
        BlockEntity old = level.getBlockEntity(pos);
        if (!(old instanceof BarrelBlockEntity)) return false;
        String m = marker(old);
        if (m == null) return false;
        String[] parts = m.split("/", 3);
        if (parts.length < 3) return false;
        ResourceLocation blockId = new ResourceLocation(parts[0], parts[1]);
        ResourceLocation table = parts[2].equals("-") ? null : new ResourceLocation(ImcraftProfesiones.MODID, parts[2]);
        BlockState barrel = level.getBlockState(pos);
        Direction front = barrel.hasProperty(BarrelBlock.FACING) ? barrel.getValue(BarrelBlock.FACING) : Direction.NORTH;
        if (front.getAxis() == Direction.Axis.Y) front = Direction.NORTH;
        RandomSource r = RandomSource.create(level.getSeed() ^ pos.asLong() * 0x9E3779B97F4A7C15L);

        Block block = ForgeRegistries.BLOCKS.getValue(blockId);
        if (block == null || block == Blocks.AIR) {
            // Sin el mod: si era solo decoración (sin botín), se quita el barril; si tenía botín, se queda el barril.
            if (table == null) {
                level.removeBlockEntity(pos);
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
                return true;
            }
            if (old instanceof RandomizableContainerBlockEntity rc) {
                if (table != null) rc.setLootTable(table, r.nextLong());
                else rc.setLootTable(null, 0);
                old.setChanged();
            }
            return true;
        }
        level.removeBlockEntity(pos);
        BlockState lower = with(with(with(block.defaultBlockState(), "facing", front.getSerializedName()), "half", "lower"), "top", "false");
        level.setBlock(pos, lower, FLAGS);
        boolean tall = has(lower, "half", "upper") || has(lower, "top", "true");
        if (tall) {
            BlockState upper = with(with(with(block.defaultBlockState(), "facing", front.getSerializedName()), "half", "upper"), "top", "true");
            if (level.getBlockState(pos.above()).canBeReplaced()) level.setBlock(pos.above(), upper, FLAGS);
        }
        if (blockId.getPath().equals("gas_pump")) fillFuel(level, pos, tall ? pos.above() : null, r);
        if (table != null) fill(level, pos, table, r);
        if (++placed % 200 == 1) LOG.info("Muebles colocados: {} (último {} en {})", placed, blockId, pos);
        return true;
    }

    // ------------------------------------------------------------------ estados por nombre de propiedad

    private static BlockState with(BlockState s, String prop, String value) {
        for (Property<?> p : s.getProperties()) {
            if (p.getName().equals(prop)) return set(s, p, value);
        }
        return s;
    }

    private static <T extends Comparable<T>> BlockState set(BlockState s, Property<T> p, String value) {
        Optional<T> v = p.getValue(value);
        return v.isPresent() ? s.setValue(p, v.get()) : s;
    }

    private static boolean has(BlockState s, String prop, String value) {
        for (Property<?> p : s.getProperties()) {
            if (p.getName().equals(prop)) return p.getValue(value).isPresent();
        }
        return false;
    }

    // ------------------------------------------------------------------ botín

    private static void fill(ServerLevel level, BlockPos pos, ResourceLocation table, RandomSource r) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be == null) return;
        if (be instanceof RandomizableContainerBlockEntity rc && rc.getContainerSize() >= 27) {
            rc.setLootTable(table, r.nextLong());    // grande: se llena al abrirlo (como un cofre normal)
            be.setChanged();
            return;
        }
        // contenedores chicos (gabinetes, cajones de 6 o 9): se llenan ya, con lo que quepa (antes: "over-fill a container")
        LootTable lt = level.getServer().getLootData().getLootTable(table);
        if (lt == LootTable.EMPTY) {
            LOG.warn("Tabla de botín inexistente: {}", table);
            return;
        }
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                .create(LootContextParamSets.CHEST);
        List<ItemStack> items = new ArrayList<>(lt.getRandomItems(params, r.nextLong()));
        if (items.isEmpty()) return;
        Optional<IItemHandler> handler = be.getCapability(ForgeCapabilities.ITEM_HANDLER, null).resolve();
        if (handler.isPresent()) {
            IItemHandler h = handler.get();
            for (ItemStack it : items) {
                ItemStack rest = it;
                // a una ranura al azar primero, para que no quede todo amontonado al principio
                int slot = h.getSlots() > 0 ? r.nextInt(h.getSlots()) : 0;
                if (h.getSlots() > 0) rest = h.insertItem(slot, rest, false);
                if (!rest.isEmpty()) ItemHandlerHelper.insertItem(h, rest, false);
            }
            be.setChanged();
            return;
        }
        if (be instanceof Container c) {
            for (ItemStack it : items) {
                for (int i = 0; i < c.getContainerSize() && !it.isEmpty(); i++) {
                    int slot = (i + r.nextInt(Math.max(1, c.getContainerSize()))) % c.getContainerSize();
                    if (c.getItem(slot).isEmpty()) {
                        c.setItem(slot, it);
                        it = ItemStack.EMPTY;
                    }
                }
            }
            be.setChanged();
            return;
        }
        // Vitrinas y tableros de TaCZ: setItem(int, ItemStack).
        if (setItems(be, items)) {
            be.setChanged();
            level.sendBlockUpdated(pos, be.getBlockState(), be.getBlockState(), Block.UPDATE_CLIENTS);
            return;
        }
        // Último intento: inventario guardado en NBT (cajas fuertes y similares sin capacidad de objetos)
        if (nbtItems(be, items)) {
            be.setChanged();
            return;
        }
        if (warned.add(String.valueOf(ForgeRegistries.BLOCK_ENTITY_TYPES.getKey(be.getType()))))
            LOG.warn("{} no acepta objetos; su botín ({}) no se pudo colocar", ForgeRegistries.BLOCK_ENTITY_TYPES.getKey(be.getType()), table);
    }

    /**
     * Escribe los objetos en el NBT del bloque: lista "Items" (estilo cofre) o un compuesto con "Items" y "Size"
     * (ItemStackHandler). Solo si el bloque ya guarda su inventario de una de esas formas.
     */
    private static boolean nbtItems(BlockEntity be, List<ItemStack> items) {
        try {
            net.minecraft.nbt.CompoundTag tag = be.saveWithoutMetadata();
            net.minecraft.nbt.CompoundTag target = null;
            int size = 27;
            if (tag.contains("Items", net.minecraft.nbt.Tag.TAG_LIST)) target = tag;
            else for (String k : tag.getAllKeys()) {
                if (tag.get(k) instanceof net.minecraft.nbt.CompoundTag c && c.contains("Items", net.minecraft.nbt.Tag.TAG_LIST)) {
                    target = c;
                    if (c.contains("Size")) size = c.getInt("Size");
                    break;
                }
            }
            if (target == null || size <= 0) return false;
            net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
            for (int i = 0; i < Math.min(size, items.size()); i++) {
                net.minecraft.nbt.CompoundTag it = new net.minecraft.nbt.CompoundTag();
                it.putByte("Slot", (byte) i);
                it.putInt("Slot", i);              // ItemStackHandler usa int; los cofres byte (getByte lee los dos)
                items.get(i).save(it);
                list.add(it);
            }
            target.put("Items", list);
            be.load(tag);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static boolean setItems(BlockEntity be, List<ItemStack> items) {
        try {
            Method set = null, size = null;
            for (Method mt : be.getClass().getMethods()) {
                Class<?>[] pt = mt.getParameterTypes();
                if (mt.getName().equals("setItem") && pt.length == 2 && pt[0] == int.class && pt[1] == ItemStack.class) set = mt;
                if (mt.getName().equals("getGridSize") && pt.length == 0) size = mt;
            }
            if (set == null) return false;
            int n = 1;
            if (size != null) {
                Object v = size.invoke(be);
                if (v instanceof Number num) n = num.intValue();
            }
            int slot = 0;
            for (ItemStack it : items) {
                if (slot >= Math.max(1, n)) break;
                set.invoke(be, slot++, it.copy());
            }
            return true;
        } catch (Throwable t) {
            LOG.debug("No se pudo llenar {}", be.getType(), t);
            return false;
        }
    }

    // ------------------------------------------------------------------ gasolina

    private static void fillFuel(ServerLevel level, BlockPos a, BlockPos b, RandomSource r) {
        Fluid fuel = ForgeRegistries.FLUIDS.getValue(new ResourceLocation("vehicle_restored", "fuelium"));
        if (fuel == null) return;
        float pct = r.nextFloat() < 0.3f ? 0f : 0.02f + r.nextFloat() * 0.18f;   // casi vacías
        if (pct <= 0) return;
        for (BlockPos p : b == null ? new BlockPos[]{a} : new BlockPos[]{a, b}) {
            BlockEntity be = level.getBlockEntity(p);
            if (be == null) continue;
            Optional<IFluidHandler> fh = be.getCapability(ForgeCapabilities.FLUID_HANDLER, null).resolve();
            if (fh.isEmpty() || fh.get().getTanks() == 0) continue;
            int amount = (int) (fh.get().getTankCapacity(0) * pct);
            if (amount > 0) fh.get().fill(new FluidStack(fuel, amount), IFluidHandler.FluidAction.EXECUTE);
            be.setChanged();
            return;
        }
    }

    private FurniturePlacer() {}
}
