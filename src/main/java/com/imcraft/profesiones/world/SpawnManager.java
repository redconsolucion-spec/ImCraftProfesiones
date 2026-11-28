package com.imcraft.profesiones.world;

import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.server.PlayerData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 * Zonas de inicio ("¿Dónde empiezas?").
 * - Si el mundo tiene zonas marcadas a mano (/profesion spawn agregar), se usan esas.
 * - Si no, y hay Lost Cities, se buscan N ciudades separadas entre sí.
 * - Siempre se puede elegir "cerca de un amigo".
 * Quien elige la misma zona cae en la misma ciudad pero en otra casa.
 */
public final class SpawnManager {

    public static final String CITY = "ciudad:";
    public static final String ZONE = "zona:";
    public static final String FRIEND = "amigo:";

    /** Lo que ve el cliente de cada opción. */
    public record Option(String id, String title, String description, int players) {}

    private static final String[] SIZE_TEXT = {"grande", "mediana", "pueblo"};

    // ------------------------------------------------------------------ opciones

    public static List<Option> options(ServerPlayer p) {
        List<Option> out = new ArrayList<>();
        KitConfig.Ajustes s = KitConfig.settings();
        if (!s.spawn_elegir_zona) return out;
        ServerLevel level = p.server.overworld();
        SpawnData data = SpawnData.get(level);

        if (!data.zones.isEmpty()) {
            for (String name : data.zones.keySet()) {
                if (data.zones.get(name).isEmpty()) continue;
                String desc = data.zoneDescriptions.getOrDefault(name, "");
                out.add(new Option(ZONE + name, name, desc, count(p.server, data, ZONE + name)));
            }
        } else {
            ensureCities(level);
            for (int i = 0; i < data.cities.size(); i++) {
                SpawnData.City c = data.cities.get(i);
                out.add(new Option(CITY + i, c.name, describe(c.size), count(p.server, data, CITY + i)));
            }
        }
        if (s.spawn_cerca_amigo && !out.isEmpty()) {
            for (ServerPlayer other : p.server.getPlayerList().getPlayers()) {
                if (other == p || !PlayerData.hasChosen(other) || other.level() != level) continue;
                out.add(new Option(FRIEND + other.getUUID(), "Cerca de " + other.getGameProfile().getName(),
                        "Empiezas cerca de esta persona", -1));
            }
        }
        return out;
    }

    private static String describe(String size) {
        return switch (size) {
            case "grande" -> "Ciudad grande · mucho botín, muchísimos zombies";
            case "mediana" -> "Ciudad · equilibrada";
            default -> "Pueblo · tranquilo, menos recursos";
        };
    }

    private static int count(MinecraftServer server, SpawnData data, String zone) {
        int n = 0;
        for (ServerPlayer o : server.getPlayerList().getPlayers()) {
            if (PlayerData.hasChosen(o) && zone.equals(data.playerZone.get(o.getUUID()))) n++;
        }
        return n;
    }

    // ------------------------------------------------------------------ buscar ciudades

    /** Busca las ciudades de inicio una sola vez por mundo (se guardan en el mundo). */
    public static void ensureCities(ServerLevel level) {
        SpawnData data = SpawnData.get(level);
        WorldMap.Data map = WorldMap.data(level);
        if (LostCitiesCompat.active(level) && WorldMap.pending(level)) return;   // primero el mapa
        if (map.computed && map.half > 0) {
            // nunca ofrecer una ciudad que quedó fuera del cerco
            if (data.cities.removeIf(c -> !WorldMap.inside(map, c.x, c.z, 48))) data.setDirty();
            if (!data.citiesSearched && !map.cities.isEmpty()) {
                fromMap(level, data, map);
                return;
            }
        }
        if (data.citiesSearched || !LostCitiesCompat.active(level)) return;
        KitConfig.Ajustes s = KitConfig.settings();
        int wanted = Math.max(1, s.ciudades_inicio);
        int minDist = Math.max(64, s.distancia_entre_ciudades);
        int radiusChunks = Math.max(32, s.radio_busqueda_ciudades / 16);
        int step = 3;

        BlockPos spawn = level.getSharedSpawnPos();
        int sx = spawn.getX() >> 4, sz = spawn.getZ() >> 4;
        List<int[]> grid = new ArrayList<>();
        for (int dx = -radiusChunks; dx <= radiusChunks; dx += step) {
            for (int dz = -radiusChunks; dz <= radiusChunks; dz += step) grid.add(new int[]{dx, dz});
        }
        grid.sort((a, b) -> Integer.compare(a[0] * a[0] + a[1] * a[1], b[0] * b[0] + b[1] * b[1]));

        List<String> names = new ArrayList<>(s.nombres_ciudades == null ? List.of() : s.nombres_ciudades);
        Collections.shuffle(names, new Random(level.getSeed()));

        for (int[] g : grid) {
            if (data.cities.size() >= wanted) break;
            int cx = sx + g[0], cz = sz + g[1];
            LostCitiesCompat.Chunk c = LostCitiesCompat.chunk(level, cx, cz);
            if (c == null) return;          // la API no responde: no hay ciudades de inicio
            if (!c.city()) continue;
            if (cityScore(level, cx, cz, 1, 2) < 8) continue;   // no es una ciudad de verdad
            int bx = (cx << 4) + 8, bz = (cz << 4) + 8;
            boolean far = true;
            for (SpawnData.City other : data.cities) {
                long ddx = other.x - bx, ddz = other.z - bz;
                if (ddx * ddx + ddz * ddz < (long) minDist * minDist) {
                    far = false;
                    break;
                }
            }
            if (!far) continue;
            int big = cityScore(level, cx, cz, 2, 3);   // 25 muestras
            String size = big >= 21 ? SIZE_TEXT[0] : big >= 14 ? SIZE_TEXT[1] : SIZE_TEXT[2];
            int index = data.cities.size();
            String name = index < names.size() ? names.get(index) : "Ciudad " + (index + 1);
            data.cities.add(new SpawnData.City(name, bx, bz, size));
        }
        data.citiesSearched = true;
        data.setDirty();
    }

    /** Ciudades de inicio tomadas de las del mapa cerrado (ya medidas completas y dentro del cerco). */
    private static void fromMap(ServerLevel level, SpawnData data, WorldMap.Data map) {
        KitConfig.Ajustes s = KitConfig.settings();
        int wanted = Math.max(1, s.ciudades_inicio);
        int minDist = Math.max(64, s.distancia_entre_ciudades);
        BlockPos spawn = level.getSharedSpawnPos();
        // ciudades y pueblos; las metrópolis no se ofrecen (se descubren jugando). Tipo y nombre salen del centro de
        // Lost Cities, igual que los avisos al caminar y los edificios.
        record Cand(WorldMap.City c, CityNames.Place place) {}
        List<Cand> pool = new ArrayList<>();
        java.util.Set<Long> seen = new java.util.HashSet<>();
        List<WorldMap.City> all = new ArrayList<>(map.cities);
        all.addAll(map.towns);
        for (WorldMap.City c : all) {
            CityNames.Place pl = CityNames.near(level, c.centerX(), c.centerZ());
            if (pl != null && (pl.zone() == Zones.Zone.METROPOLI || !seen.add(pl.key()))) continue;
            pool.add(new Cand(c, pl));
        }
        pool.sort((a, b) -> Long.compare(dist2(a.c(), spawn), dist2(b.c(), spawn)));
        // mitad pueblos y mitad ciudades (si falta de uno, se completa con el otro)
        int wantTowns = wanted / 2, wantCities = wanted - wantTowns;
        for (int stage = 0; stage < 3 && data.cities.size() < wanted; stage++) {
            for (int pass = 0; pass < 2 && data.cities.size() < wanted; pass++) {
                for (Cand cand : pool) {
                    if (data.cities.size() >= wanted) break;
                    WorldMap.City c = cand.c();
                    CityNames.Place pl = cand.place();
                    boolean town = pl != null ? pl.zone() == Zones.Zone.PUEBLO : c.chunks() < s.mapa_ciudad_min_chunks;
                    long towns = data.cities.stream().filter(o -> o.size.equals(SIZE_TEXT[2])).count();
                    long cities = data.cities.size() - towns;
                    if (stage == 0 && (!town || towns >= wantTowns)) continue;          // primero los pueblos
                    if (stage == 1 && (town || cities >= wantCities)) continue;         // luego las ciudades
                    int bx = c.centerX(), bz = c.centerZ();
                    if (!WorldMap.inside(map, bx, bz, 48)) continue;
                    boolean taken = false, far = true;
                    for (SpawnData.City o : data.cities) {
                        if (o.x == bx && o.z == bz) taken = true;
                        long dx = o.x - bx, dz = o.z - bz;
                        long md = pass == 0 ? minDist : minDist / 3;
                        if (dx * dx + dz * dz < md * md) far = false;
                    }
                    if (taken || !far) continue;
                    String size = town ? SIZE_TEXT[2] : SIZE_TEXT[1];
                    String name = pl != null ? pl.name() : "Ciudad " + (data.cities.size() + 1);
                    data.cities.add(new SpawnData.City(name, bx, bz, size));
                }
            }
        }
        data.citiesSearched = true;
        data.setDirty();
    }

    private static long dist2(WorldMap.City c, BlockPos p) {
        long dx = c.centerX() - p.getX(), dz = c.centerZ() - p.getZ();
        return dx * dx + dz * dz;
    }

    /** Cuántos chunks de ciudad hay alrededor (rejilla de (2r+1)^2 muestras separadas 'step' chunks). */
    private static int cityScore(ServerLevel level, int cx, int cz, int r, int step) {
        int n = 0;
        for (int i = -r; i <= r; i++) {
            for (int j = -r; j <= r; j++) {
                LostCitiesCompat.Chunk c = LostCitiesCompat.chunk(level, cx + i * step, cz + j * step);
                if (c != null && c.city()) n++;
            }
        }
        return n;
    }

    // ------------------------------------------------------------------ teletransporte

    /** Lleva al jugador a la zona elegida. Devuelve false si no se pudo (se queda donde está). */
    public static boolean send(ServerPlayer p, String option) {
        if (option == null || option.isEmpty()) return false;
        ServerLevel level = p.server.overworld();
        SpawnData data = SpawnData.get(level);
        RandomSource random = p.getRandom();
        BlockPos target = null;
        String zoneKey = option;

        try {
            if (option.startsWith(ZONE)) {
                List<BlockPos> houses = data.zones.get(option.substring(ZONE.length()));
                if (houses != null && !houses.isEmpty()) target = houses.get(random.nextInt(houses.size()));
            } else if (option.startsWith(CITY)) {
                int i = Integer.parseInt(option.substring(CITY.length()));
                if (i >= 0 && i < data.cities.size()) {
                    SpawnData.City city = data.cities.get(i);
                    if (KitConfig.settings().spawn_en_trabajo) {
                        List<String> jobs = KitConfig.settings().trabajos.get(
                                com.imcraft.profesiones.server.PlayerData.profession(p));
                        if (jobs != null && !jobs.isEmpty()) target = workplace(level, city, jobs, random);
                        if (target != null)
                            p.sendSystemMessage(Component.literal("Empiezas en tu lugar de trabajo.").withStyle(ChatFormatting.GRAY));
                    }
                    if (target == null) target = houseInCity(level, city, random);
                }
            } else if (option.startsWith(FRIEND)) {
                ServerPlayer friend = p.server.getPlayerList().getPlayer(UUID.fromString(option.substring(FRIEND.length())));
                if (friend != null && friend.level() == level) {
                    target = near(level, friend.blockPosition(), random);
                    zoneKey = data.playerZone.getOrDefault(friend.getUUID(), option);
                }
            }
        } catch (RuntimeException ignored) {
        }
        if (target == null) {
            p.sendSystemMessage(Component.literal("No se encontró un lugar seguro en esa zona; empiezas aquí.")
                    .withStyle(ChatFormatting.YELLOW));
            return false;
        }
        p.teleportTo(level, target.getX() + 0.5, target.getY(), target.getZ() + 0.5, random.nextFloat() * 360F, 0F);
        data.playerZone.put(p.getUUID(), zoneKey);
        data.setDirty();
        return true;
    }

    private static BlockPos houseInCity(ServerLevel level, SpawnData.City city, RandomSource random) {
        int radius = Math.max(16, KitConfig.settings().radio_casas_ciudad);
        for (int attempt = 0; attempt < 40; attempt++) {
            double a = random.nextDouble() * Math.PI * 2;
            double r = Math.sqrt(random.nextDouble()) * radius;
            int x = city.x + (int) (Math.cos(a) * r), z = city.z + (int) (Math.sin(a) * r);
            LostCitiesCompat.Chunk c = LostCitiesCompat.chunk(level, x >> 4, z >> 4);
            if (c == null || !c.building()) continue;
            BlockPos inside = insideBuilding(level, x >> 4, z >> 4, random);
            if (inside != null) return inside;
        }
        return surface(level, city.x, city.z);
    }

    /** El edificio de trabajo más cercano al centro de la ciudad (por orden de preferencia). */
    private static BlockPos workplace(ServerLevel level, SpawnData.City city, List<String> jobs, RandomSource random) {
        int ccx = city.x >> 4, ccz = city.z >> 4;
        int radius = Math.max(8, KitConfig.settings().radio_casas_ciudad / 16 + 8);
        for (String job : jobs) {
            int bestD = Integer.MAX_VALUE, bx = 0, bz = 0, cellars = 0;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    LostCitiesCompat.Chunk c = LostCitiesCompat.chunk(level, ccx + dx, ccz + dz);
                    if (c == null || c.type() == null || !c.type().startsWith("imcraftprof:")) continue;
                    String name = c.type().substring("imcraftprof:".length());
                    boolean match = name.equals(job) || (name.length() == job.length() + 2 && name.startsWith(job)
                            && Character.isDigit(name.charAt(name.length() - 1)));
                    if (!match) continue;
                    int dist = dx * dx + dz * dz;
                    if (dist < bestD) {
                        bestD = dist;
                        bx = ccx + dx;
                        bz = ccz + dz;
                        cellars = c.cellars();
                    }
                }
            }
            if (bestD != Integer.MAX_VALUE) {
                BlockPos inside = insideFloor(level, bx, bz, random, cellars > 0 ? 1 : 0);
                if (inside != null) return inside;
            }
        }
        return null;
    }

    /** Un lugar con techo en el piso número "skip" (0 = el más bajo) del edificio de este chunk. */
    public static BlockPos insideFloor(ServerLevel level, int chunkX, int chunkZ, RandomSource random, int skip) {
        level.getChunk(chunkX, chunkZ);
        int minY = Math.max(level.getMinBuildHeight() + 1, level.getSeaLevel() - 12);
        int maxY = Math.min(level.getMaxBuildHeight() - 3, minY + 140);
        int bx = chunkX << 4, bz = chunkZ << 4;
        int found = 0;
        for (int y = minY; y < maxY; y++) {
            List<BlockPos> floor = new ArrayList<>();
            for (int x = 1; x <= 14; x++) {
                for (int z = 1; z <= 14; z++) {
                    BlockPos pos = new BlockPos(bx + x, y, bz + z);
                    if (standable(level, pos) && !level.canSeeSky(pos)) floor.add(pos);
                }
            }
            if (floor.size() >= 6) {
                if (found == skip) return floor.get(random.nextInt(floor.size()));
                found++;
                y += 3;
            }
        }
        return null;
    }

    private static BlockPos near(ServerLevel level, BlockPos center, RandomSource random) {
        for (int attempt = 0; attempt < 12; attempt++) {
            double a = random.nextDouble() * Math.PI * 2;
            int d = 16 + random.nextInt(25);
            int x = center.getX() + (int) (Math.cos(a) * d), z = center.getZ() + (int) (Math.sin(a) * d);
            LostCitiesCompat.Chunk c = LostCitiesCompat.chunk(level, x >> 4, z >> 4);
            if (c != null && c.building()) {
                BlockPos inside = insideBuilding(level, x >> 4, z >> 4, random);
                if (inside != null) return inside;
            }
            if (attempt >= 6) return surface(level, x, z);
        }
        return surface(level, center.getX(), center.getZ());
    }

    /** Un lugar con techo dentro del edificio de este chunk, en el piso más bajo con suficiente espacio. */
    public static BlockPos insideBuilding(ServerLevel level, int chunkX, int chunkZ, RandomSource random) {
        level.getChunk(chunkX, chunkZ);
        int minY = Math.max(level.getMinBuildHeight() + 1, level.getSeaLevel() - 4);
        int maxY = Math.min(level.getMaxBuildHeight() - 3, minY + 140);
        int bx = chunkX << 4, bz = chunkZ << 4;
        List<BlockPos> best = new ArrayList<>();
        int bestY = Integer.MAX_VALUE;
        for (int y = minY; y < maxY && best.size() < 6; y++) {
            List<BlockPos> floor = new ArrayList<>();
            for (int x = 2; x <= 13; x++) {
                for (int z = 2; z <= 13; z++) {
                    BlockPos pos = new BlockPos(bx + x, y, bz + z);
                    if (standable(level, pos) && !level.canSeeSky(pos)) floor.add(pos);
                }
            }
            if (floor.size() >= 6 && y < bestY) {
                bestY = y;
                best = floor;
            }
        }
        return best.isEmpty() ? null : best.get(random.nextInt(best.size()));
    }

    public static boolean standable(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
                && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
                && level.getFluidState(pos).isEmpty();
    }

    private static BlockPos surface(ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        return new BlockPos(x, y, z);
    }

    private SpawnManager() {}
}
