package com.imcraft.profesiones.world;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * /profesion spawn agregar "Centro" [descripción]  -> marca la casa donde estás parado
 * /profesion spawn quitar "Centro"                  -> borra la zona completa
 * /profesion spawn lista                            -> zonas marcadas y ciudades encontradas
 * /profesion spawn buscar                           -> vuelve a buscar ciudades con Lost Cities
 */
public final class SpawnCommands {

    public static int add(CommandSourceStack src, String zone, String description) {
        ServerPlayer p;
        try {
            p = src.getPlayerOrException();
        } catch (Exception e) {
            src.sendFailure(Component.literal("Usa este comando estando dentro del juego."));
            return 0;
        }
        if (p.level() != p.server.overworld()) {
            src.sendFailure(Component.literal("Solo se pueden marcar zonas en el mundo normal."));
            return 0;
        }
        SpawnData data = SpawnData.get(p.server.overworld());
        List<BlockPos> houses = data.zones.computeIfAbsent(zone, k -> new ArrayList<>());
        houses.add(p.blockPosition());
        if (description != null && !description.isBlank()) data.zoneDescriptions.put(zone, description.trim());
        data.setDirty();
        int n = houses.size();
        src.sendSuccess(() -> Component.literal("Zona '" + zone + "': casa #" + n + " marcada en "
                + p.blockPosition().toShortString()).withStyle(ChatFormatting.GREEN), true);
        return n;
    }

    public static int remove(CommandSourceStack src, String zone) {
        SpawnData data = SpawnData.get(src.getServer().overworld());
        if (data.zones.remove(zone) == null) {
            src.sendFailure(Component.literal("No existe la zona '" + zone + "'."));
            return 0;
        }
        data.zoneDescriptions.remove(zone);
        data.setDirty();
        src.sendSuccess(() -> Component.literal("Zona '" + zone + "' borrada.").withStyle(ChatFormatting.YELLOW), true);
        return 1;
    }

    public static int list(CommandSourceStack src) {
        ServerLevel level = src.getServer().overworld();
        SpawnData data = SpawnData.get(level);
        if (!data.zones.isEmpty()) {
            src.sendSuccess(() -> Component.literal("Zonas marcadas (se usan en lugar de las ciudades):")
                    .withStyle(ChatFormatting.GOLD), false);
            data.zones.forEach((name, houses) -> src.sendSuccess(() -> Component.literal(" - " + name + ": "
                    + houses.size() + " casas").withStyle(ChatFormatting.GRAY), false));
            return data.zones.size();
        }
        SpawnManager.ensureCities(level);
        if (data.cities.isEmpty()) {
            src.sendSuccess(() -> Component.literal(LostCitiesCompat.active(level)
                    ? "No se encontraron ciudades cerca del spawn. Sube 'radio_busqueda_ciudades' o marca zonas."
                    : "Este mundo no tiene Lost Cities activado. Marca zonas con /profesion spawn agregar.")
                    .withStyle(ChatFormatting.YELLOW), false);
            return 0;
        }
        src.sendSuccess(() -> Component.literal("Ciudades de inicio:").withStyle(ChatFormatting.GOLD), false);
        for (SpawnData.City c : data.cities) {
            src.sendSuccess(() -> Component.literal(" - " + c.name + " (" + c.size + ") en " + c.x + ", " + c.z)
                    .withStyle(ChatFormatting.GRAY), false);
        }
        return data.cities.size();
    }

    public static int research(CommandSourceStack src) {
        ServerLevel level = src.getServer().overworld();
        SpawnData data = SpawnData.get(level);
        data.cities.clear();
        data.citiesSearched = false;
        data.setDirty();
        return list(src);
    }

    /** /profesion interiores [radio]: amuebla los edificios ya generados alrededor y muestra qué detecta. */
    public static int furnish(CommandSourceStack src, int radius) {
        return furnish(src, radius, false);
    }

    public static int furnish(CommandSourceStack src, int radius, boolean force) {
        ServerPlayer p;
        try {
            p = src.getPlayerOrException();
        } catch (Exception e) {
            src.sendFailure(Component.literal("Usa este comando estando dentro del juego."));
            return 0;
        }
        ServerLevel level = p.server.overworld();
        if (p.level() != level) {
            src.sendFailure(Component.literal("Solo funciona en el mundo normal."));
            return 0;
        }
        LostCitiesCompat.Chunk here = LostCitiesCompat.chunk(level, p.blockPosition().getX() >> 4, p.blockPosition().getZ() >> 4);
        String hereText = here == null ? "Lost Cities no respondió (¿mundo sin ciudades?)"
                : "Chunk actual: " + (here.city() ? "ciudad" : "fuera de ciudad") + ", pisos " + here.floors()
                + ", sótanos " + here.cellars();
        src.sendSuccess(() -> Component.literal(hereText).withStyle(ChatFormatting.GRAY), false);
        String scan = InteriorDecorator.scan(level, new net.minecraft.world.level.ChunkPos(p.blockPosition()));
        src.sendSuccess(() -> Component.literal(scan).withStyle(ChatFormatting.GRAY), false);
        InteriorDecorator.Result r = InteriorDecorator.around(level, p.blockPosition(), Math.max(0, Math.min(radius, 16)), force);
        src.sendSuccess(() -> Component.literal("Amueblado: " + r.buildings() + " edificios, " + r.floors()
                + " pisos, " + r.furniture() + " muebles.").withStyle(ChatFormatting.GREEN), true);
        return r.furniture();
    }

    /** /profesion buscar <edificio>: el edificio más cercano de ese tipo (policia, hospital...). */
    public static int locate(CommandSourceStack src, String what) {
        ServerLevel level = src.getServer().overworld();
        net.minecraft.world.phys.Vec3 at = src.getPosition();
        int cx = (int) Math.floor(at.x) >> 4, cz = (int) Math.floor(at.z) >> 4;
        String needle = what.toLowerCase(java.util.Locale.ROOT);
        for (int r = 0; r <= 160; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    LostCitiesCompat.Chunk c = LostCitiesCompat.chunk(level, cx + dx, cz + dz);
                    if (c == null) {
                        src.sendFailure(Component.literal("Este mundo no tiene Lost Cities activado."));
                        return 0;
                    }
                    if (c.type() != null && c.type().startsWith("imcraftprof:")
                            && c.type().toLowerCase(java.util.Locale.ROOT).contains(needle)) {
                        int bx = ((cx + dx) << 4) + 8, bz = ((cz + dz) << 4) + 8;
                        String name = c.type();
                        src.sendSuccess(() -> Component.literal(name + " en " + bx + ", " + bz + " (a "
                                + (int) Math.sqrt((bx - at.x) * (bx - at.x) + (bz - at.z) * (bz - at.z)) + " bloques)")
                                .withStyle(ChatFormatting.GREEN), false);
                        return 1;
                    }
                }
            }
        }
        src.sendFailure(Component.literal("No encontré '" + what + "' en 2500 bloques a la redonda."));
        return 0;
    }

    private SpawnCommands() {}
}
