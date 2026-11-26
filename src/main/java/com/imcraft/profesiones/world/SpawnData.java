package com.imcraft.profesiones.world;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Guardado dentro de la carpeta del mundo (data/imcraftprof_spawns.dat), así el mapa y sus
 * zonas de inicio viajan juntos.
 * - Ciudades encontradas con Lost Cities (nombre, centro, tamaño).
 * - Zonas marcadas a mano (nombre -> casas).
 * - En qué zona empezó cada jugador (para contar cuántos hay en cada una).
 */
public final class SpawnData extends SavedData {

    public static final String NAME = "imcraftprof_spawns";

    public static final class City {
        public String name;
        public int x, z;
        public String size;   // "grande", "mediana", "pueblo"

        public City(String name, int x, int z, String size) {
            this.name = name;
            this.x = x;
            this.z = z;
            this.size = size;
        }
    }

    public boolean citiesSearched = false;
    public final List<City> cities = new ArrayList<>();
    public final Map<String, List<BlockPos>> zones = new LinkedHashMap<>();
    public final Map<String, String> zoneDescriptions = new HashMap<>();
    public final Map<UUID, String> playerZone = new HashMap<>();

    public static SpawnData get(ServerLevel overworld) {
        return overworld.getDataStorage().computeIfAbsent(SpawnData::load, SpawnData::new, NAME);
    }

    public static SpawnData load(CompoundTag tag) {
        SpawnData d = new SpawnData();
        d.citiesSearched = tag.getBoolean("buscadas");
        for (Tag t : tag.getList("ciudades", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            d.cities.add(new City(c.getString("nombre"), c.getInt("x"), c.getInt("z"), c.getString("tamano")));
        }
        CompoundTag zones = tag.getCompound("zonas");
        for (String name : zones.getAllKeys()) {
            CompoundTag z = zones.getCompound(name);
            List<BlockPos> list = new ArrayList<>();
            for (long l : z.getLongArray("casas")) list.add(BlockPos.of(l));
            d.zones.put(name, list);
            if (z.contains("descripcion")) d.zoneDescriptions.put(name, z.getString("descripcion"));
        }
        CompoundTag players = tag.getCompound("jugadores");
        for (String key : players.getAllKeys()) {
            try {
                d.playerZone.put(UUID.fromString(key), players.getString(key));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("buscadas", citiesSearched);
        ListTag list = new ListTag();
        for (City c : cities) {
            CompoundTag t = new CompoundTag();
            t.putString("nombre", c.name);
            t.putInt("x", c.x);
            t.putInt("z", c.z);
            t.putString("tamano", c.size);
            list.add(t);
        }
        tag.put("ciudades", list);
        CompoundTag zones = new CompoundTag();
        for (Map.Entry<String, List<BlockPos>> e : this.zones.entrySet()) {
            CompoundTag z = new CompoundTag();
            z.putLongArray("casas", e.getValue().stream().mapToLong(BlockPos::asLong).toArray());
            String desc = zoneDescriptions.get(e.getKey());
            if (desc != null) z.putString("descripcion", desc);
            zones.put(e.getKey(), z);
        }
        tag.put("zonas", zones);
        CompoundTag players = new CompoundTag();
        playerZone.forEach((id, zone) -> players.putString(id.toString(), zone));
        tag.put("jugadores", players);
        return tag;
    }
}
