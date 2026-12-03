package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.block.ModBlocks;
import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.item.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 5.5: sal de mina. El agua dulce no tiene sal: la sal sale de yacimientos bajo tierra (roca salina pobre, media y rica),
 * que se encuentran con la brújula de sal, se trituran (roca + pico) y se disuelven en el agua de la palangana de
 * Butchery; al evaporarse queda la sal según cuánta roca molida se le echó (sin roca, solo sarro).
 * <p>
 * Yacimientos: uno al azar por región de {@code sal_region} bloques ({@code sal_probabilidad}), centro entre las capas 22
 * y 51, radio 25-40 (alto ×0.45). Se calculan con la semilla del mundo, así la brújula y el generador coinciden.
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class Sal {

    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(ForgeRegistries.FEATURES, ImcraftProfesiones.MODID);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> YACIMIENTO = FEATURES.register("yacimiento_sal", YacimientoFeature::new);

    public static final String CARGA = "imcraftprof_sal";
    private static final int CARGA_MAX = 16;

    public record Yacimiento(int x, int y, int z, int r) {
        /** Distancia normalizada (0 centro, 1 orilla), con la orilla un poco irregular. */
        double distancia(int bx, int by, int bz) {
            double dx = (bx - x) / (double) r, dz = (bz - z) / (double) r, dy = (by - y) / (r * 0.45);
            double ruido = 0.15 * Math.sin(bx * 0.13 + z * 0.7) * Math.cos(bz * 0.11 + x * 0.3) + 0.08 * Math.sin(by * 0.3 + bx * 0.05);
            return Math.sqrt(dx * dx + dy * dy + dz * dz) * (1 + ruido);
        }
    }

    /** El yacimiento de una región, o null. */
    public static Yacimiento deRegion(long seed, int rx, int rz) {
        KitConfig.Ajustes a = KitConfig.settings();
        int tam = Math.max(128, a.sal_region);
        Random r = new Random(seed ^ (rx * 341873128712L) ^ (rz * 132897987541L) ^ 0x5A175A17L);
        if (r.nextDouble() >= a.sal_probabilidad) return null;
        int margen = 64;
        int x = rx * tam + margen + r.nextInt(Math.max(1, tam - 2 * margen));
        int z = rz * tam + margen + r.nextInt(Math.max(1, tam - 2 * margen));
        return new Yacimiento(x, 22 + r.nextInt(30), z, 25 + r.nextInt(16));
    }

    /** Yacimientos de las regiones alrededor de (x, z), a {@code radio} regiones. */
    public static List<Yacimiento> cerca(long seed, int x, int z, int radio) {
        int tam = Math.max(128, KitConfig.settings().sal_region);
        int rx = Math.floorDiv(x, tam), rz = Math.floorDiv(z, tam);
        List<Yacimiento> out = new ArrayList<>();
        for (int i = -radio; i <= radio; i++)
            for (int j = -radio; j <= radio; j++) {
                Yacimiento y = deRegion(seed, rx + i, rz + j);
                if (y != null) out.add(y);
            }
        return out;
    }

    /** Los ~3 bloques de sal pura del centro: el centro y dos vecinos al azar (siempre los mismos). */
    static List<BlockPos> centro(Yacimiento y) {
        BlockPos c = new BlockPos(y.x(), y.y(), y.z());
        Random r = new Random(y.x() * 31L + y.z() * 17L + y.y());
        net.minecraft.core.Direction[] dirs = net.minecraft.core.Direction.values();
        List<BlockPos> out = new ArrayList<>(List.of(c));
        int extra = 1 + r.nextInt(3); // 2 a 4 en total
        while (out.size() < 1 + extra) {
            BlockPos q = out.get(r.nextInt(out.size())).relative(dirs[r.nextInt(dirs.length)]);
            if (!out.contains(q)) out.add(q);
        }
        return out;
    }

    private static long hash(int x, int y, int z) {
        long h = x * 3129871L ^ z * 116129781L ^ y;
        h = h * h * 42317861L + h * 11L;
        return h >> 16;
    }

    /** Pone la roca salina del chunk que se está generando. */
    public static final class YacimientoFeature extends Feature<NoneFeatureConfiguration> {
        public YacimientoFeature() {
            super(NoneFeatureConfiguration.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
            if (!KitConfig.settings().sal_yacimientos) return false;
            WorldGenLevel lvl = ctx.level();
            int x0 = (ctx.origin().getX() >> 4) << 4, z0 = (ctx.origin().getZ() >> 4) << 4;
            boolean algo = false;
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
            for (Yacimiento y : cerca(lvl.getSeed(), x0 + 8, z0 + 8, 1)) {
                int rv = (int) Math.ceil(y.r() * 0.45 * 1.25), rh = (int) Math.ceil(y.r() * 1.25);
                if (x0 + 15 < y.x() - rh || x0 > y.x() + rh || z0 + 15 < y.z() - rh || z0 > y.z() + rh) continue;
                Block pobre = ModBlocks.ROCA_SALINA_POBRE.get(), media = ModBlocks.ROCA_SALINA_MEDIA.get(), rica = ModBlocks.ROCA_SALINA_RICA.get();
                for (int bx = x0; bx < x0 + 16; bx++)
                    for (int bz = z0; bz < z0 + 16; bz++)
                        for (int by = Math.max(lvl.getMinBuildHeight() + 1, y.y() - rv); by <= y.y() + rv; by++) {
                            double d = y.distancia(bx, by, bz);
                            if (d >= 1) continue;
                            double llenado = d < 0.4 ? 0.9 : d < 0.7 ? 0.75 : 0.55;
                            if ((Math.floorMod(hash(bx, by, bz), 1000)) / 1000.0 >= llenado) continue;
                            p.set(bx, by, bz);
                            BlockState s = lvl.getBlockState(p);
                            if (!s.is(BlockTags.BASE_STONE_OVERWORLD)) continue;
                            lvl.setBlock(p, (d < 0.4 ? rica : d < 0.7 ? media : pobre).defaultBlockState(), 2);
                            algo = true;
                        }
                // 5.5.1: en el centro, unos 3 bloques de sal pura (bloque de sal de Butchery; si no está, roca rica)
                Block pura = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("butchery", "salt_block"));
                if (pura == null || pura == net.minecraft.world.level.block.Blocks.AIR) pura = rica;
                for (BlockPos c : centro(y)) {
                    if (c.getX() < x0 || c.getX() > x0 + 15 || c.getZ() < z0 || c.getZ() > z0 + 15) continue;
                    lvl.setBlock(c, pura.defaultBlockState(), 2);
                    algo = true;
                }
            }
            return algo;
        }
    }

    // ------------------------------------------------------------------ brújula

    private static final String[] RUMBOS = {"sur", "suroeste", "oeste", "noroeste", "norte", "noreste", "este", "sureste"};

    /** Lo que dice la brújula de sal en la posición del jugador. */
    public static Component leerBrujula(ServerLevel lvl, Player p) {
        if (lvl.dimension() != Level.OVERWORLD) return Component.literal("La aguja da vueltas sin parar.").withStyle(ChatFormatting.GRAY);
        int px = p.getBlockX(), pz = p.getBlockZ();
        Yacimiento mejor = null;
        double md = Double.MAX_VALUE;
        for (Yacimiento y : cerca(lvl.getSeed(), px, pz, 3)) {
            double d = Math.hypot(y.x() - px, y.z() - pz);
            if (d < md) {
                md = d;
                mejor = y;
            }
        }
        if (mejor == null) return Component.literal("La aguja no se mueve: no hay sal por aquí.").withStyle(ChatFormatting.GRAY);
        int hondo = Math.max(0, (int) Math.round((p.getY() - mejor.y()) / 5.0) * 5);
        if (md < mejor.r() * 0.8)
            return Component.literal("La aguja apunta hacia abajo: hay sal a unos " + hondo + " bloques de profundidad.").withStyle(ChatFormatting.AQUA);
        double ang = Math.toDegrees(Math.atan2(-(mejor.x() - px), mejor.z() - pz));
        int i = Math.floorMod(Math.round((float) (ang / 45.0)), 8);
        int dist = (int) Math.max(25, Math.round(md / 25.0) * 25);
        return Component.literal("Hay sal hacia el " + RUMBOS[i] + ", a unos " + dist + " bloques, y unos " + hondo + " hacia abajo.")
                .withStyle(ChatFormatting.AQUA);
    }

    // ------------------------------------------------------------------ palangana de Butchery

    private static IntegerProperty estado(BlockState st) {
        for (Property<?> pr : st.getProperties()) if (pr instanceof IntegerProperty ip && pr.getName().equals("blockstate")) return ip;
        return null;
    }

    /**
     * Palangana de Butchery: estado 0 vacía, el máximo = sal lista, en medio = con agua evaporándose.
     * Con roca molida en la mano y agua: se disuelve (carga). Al estar lista: se saca la sal según la carga (sin carga, sarro).
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onPalangana(PlayerInteractEvent.RightClickBlock e) {
        Level lvl = e.getLevel();
        if (lvl.isClientSide || e.getHand() != InteractionHand.MAIN_HAND) return;
        BlockPos pos = e.getPos();
        BlockState st = lvl.getBlockState(pos);
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(st.getBlock());
        if (id == null || !id.toString().equals("butchery:basin")) return;
        IntegerProperty prop = estado(st);
        BlockEntity be = lvl.getBlockEntity(pos);
        if (prop == null || be == null) return;
        int v = st.getValue(prop), max = prop.getPossibleValues().stream().mapToInt(Integer::intValue).max().orElse(0);
        Player p = e.getEntity();
        ItemStack mano = e.getItemStack();
        CompoundTag pd = be.getPersistentData();
        if (mano.is(ModItems.ROCA_SALINA_MOLIDA.get())) {
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.SUCCESS);
            int c = pd.getInt(CARGA);
            if (v == 0 || v == max) {
                p.displayClientMessage(Component.literal("Primero llénala de agua.").withStyle(ChatFormatting.GRAY), true);
            } else if (c >= CARGA_MAX) {
                p.displayClientMessage(Component.literal("El agua ya no disuelve más roca.").withStyle(ChatFormatting.GRAY), true);
            } else {
                pd.putInt(CARGA, c + 1);
                if (!p.getAbilities().instabuild) mano.shrink(1);
                be.setChanged();
                lvl.playSound(null, pos, SoundEvents.SAND_PLACE, SoundSource.BLOCKS, 0.8F, 1.2F);
                p.displayClientMessage(Component.literal("Disuelves la roca en el agua (" + (c + 1) + ").").withStyle(ChatFormatting.AQUA), true);
            }
            return;
        }
        if (v != max || max == 0) return;
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        int c = pd.getInt(CARGA);
        pd.remove(CARGA);
        pd.putBoolean("basinEvaporating", false);
        lvl.setBlock(pos, st.setValue(prop, 0), 3);
        be.setChanged();
        lvl.playSound(null, pos, SoundEvents.BRUSH_GENERIC, SoundSource.BLOCKS, 1F, 1F);
        Item sal = ForgeRegistries.ITEMS.getValue(new ResourceLocation("butchery", "salt"));
        if (c <= 0 || sal == null) {
            p.displayClientMessage(Component.literal("Solo queda sarro: el agua dulce no tiene sal. Disuélvele roca salina molida.")
                    .withStyle(ChatFormatting.GOLD), true);
            return;
        }
        ItemStack out = new ItemStack(sal, c);
        if (!p.getInventory().add(out)) p.drop(out, false);
        p.displayClientMessage(Component.literal("Juntas " + c + " de sal.").withStyle(ChatFormatting.AQUA), true);
    }

    private Sal() {}
}
