package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.world.SpawnManager;
import com.imcraft.profesiones.world.Zones;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * Cuántos zombies hay según la zona: campo pocos, pueblo algunos, ciudad muchos, metrópoli muchísimos (en grupos).
 * Si sobran, los nuevos naturales no aparecen; si faltan, cada 10 s aparecen unos cuantos fuera de la vista
 * (de día solo bajo techo, para que no se quemen).
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class ZoneZombies {

    private static final int RANGE = 48;

    private static int pick(List<Integer> l, Zones.Zone z, int def) {
        int i = z.ordinal();
        return l != null && i < l.size() ? l.get(i) : def;
    }

    private static int nearby(ServerLevel level, BlockPos p) {
        return level.getEntitiesOfClass(Zombie.class, new AABB(p).inflate(RANGE, 24, RANGE)).size();
    }

    @SubscribeEvent
    public static void onFinalize(MobSpawnEvent.FinalizeSpawn event) {
        if (!(event.getEntity() instanceof Zombie)) return;
        if (event.getSpawnType() != MobSpawnType.NATURAL && event.getSpawnType() != MobSpawnType.CHUNK_GENERATION) return;
        if (!(event.getLevel().getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        KitConfig.Ajustes s = KitConfig.settings();
        if (!s.zombies_por_zona) return;
        BlockPos p = event.getEntity().blockPosition();
        Zones.Zone z = Zones.at(level, p.getX(), p.getZ());
        if (nearby(level, p) >= pick(s.zombies_maximo, z, 24)) event.setSpawnCancelled(true);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % 200 != 0) return;
        KitConfig.Ajustes s = KitConfig.settings();
        if (!s.zombies_por_zona) return;
        ServerLevel level = event.getServer().overworld();
        if (level.getDifficulty() == Difficulty.PEACEFUL || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator() || p.isCreative()) continue;
            Zones.Zone z = Zones.at(level, p.getBlockX(), p.getBlockZ());
            int want = pick(s.zombies_minimo, z, 0);
            int have = nearby(level, p.blockPosition());
            if (have >= want) continue;
            int add = Math.min(want - have, z == Zones.Zone.METROPOLI ? 6 : 3);
            RandomSource r = level.getRandom();
            BlockPos at = null;
            int group = z == Zones.Zone.METROPOLI ? 2 + r.nextInt(3) : 1;
            for (int i = 0; i < add; i++) {
                if (at == null || i % group == 0) at = spot(level, p, r);
                if (at == null) break;
                Zombie zb = EntityType.ZOMBIE.create(level);
                if (zb == null) return;
                zb.moveTo(at.getX() + 0.5 + r.nextFloat() - 0.5, at.getY(), at.getZ() + 0.5 + r.nextFloat() - 0.5, r.nextFloat() * 360f, 0);
                zb.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null, null);
                level.addFreshEntity(zb);
            }
        }
    }

    /** Lugar a 24–44 bloques del jugador, donde se puede estar; de día, solo bajo techo. */
    private static BlockPos spot(ServerLevel level, ServerPlayer p, RandomSource r) {
        boolean day = level.isDay();
        for (int tries = 0; tries < (day ? 4 : 16); tries++) {
            double a = r.nextDouble() * Math.PI * 2, d = 24 + r.nextDouble() * 20;
            int x = (int) (p.getX() + Math.cos(a) * d), z = (int) (p.getZ() + Math.sin(a) * d);
            if (!level.hasChunk(x >> 4, z >> 4)) continue;
            BlockPos pos;
            if (day) {
                pos = SpawnManager.insideFloor(level, x >> 4, z >> 4, r, 0);
                if (pos == null || level.canSeeSky(pos)) continue;
            } else {
                pos = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            }
            if (Math.abs(pos.getY() - p.getY()) > 20) continue;
            if (SpawnManager.standable(level, pos)) return pos;
        }
        return null;
    }

    private ZoneZombies() {}
}
