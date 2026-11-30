package com.imcraft.profesiones.world;

import com.imcraft.profesiones.world.plano.Calles;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Map;

/**
 * Bloques de las calles: de Saros Road Blocks / Road Signs si están instalados; si no (o si un bloque o una
 * propiedad no existe con ese nombre), bloques vanilla parecidos. Así nunca truena por un nombre mal escrito.
 */
final class BloquesCalle {

    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("imcraftprof/calles");
    static final String RB = "saros_road_blocks_mod", RS = "saros_road_signs_mod";
    private static final Map<String, Block> CACHE = new HashMap<>();
    private static final java.util.Set<String> AVISADOS = new java.util.HashSet<>();

    /** El bloque con ese id, o null si no existe en el juego. */
    static Block bloque(String id) {
        return CACHE.computeIfAbsent(id, k -> {
            ResourceLocation rl = ResourceLocation.tryParse(k);
            Block b = rl == null ? null : ForgeRegistries.BLOCKS.getValue(rl);
            if (b == null || (b == Blocks.AIR && !k.equals("minecraft:air"))) {
                if (AVISADOS.add(k)) LOG.info("No existe el bloque {}: se usa uno vanilla", k);
                return null;
            }
            return b;
        });
    }

    /** Pone la propiedad si el bloque la tiene y el valor es válido; si no, lo deja igual. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static BlockState con(BlockState s, String prop, String valor) {
        Property p = s.getBlock().getStateDefinition().getProperty(prop);
        if (p == null) return s;
        java.util.Optional v = p.getValue(valor);
        return v.isPresent() ? s.setValue(p, (Comparable) v.get()) : s;
    }

    static boolean tiene(BlockState s, String prop, String valor) {
        Property<?> p = s.getBlock().getStateDefinition().getProperty(prop);
        return p != null && p.getValue(valor).isPresent();
    }

    private static String dir(int d) {
        return switch (d) {
            case 1 -> "east";
            case 2 -> "south";
            case 3 -> "west";
            default -> "north";
        };
    }

    static Direction direccion(int d) {
        return switch (d) {
            case 1 -> Direction.EAST;
            case 2 -> Direction.SOUTH;
            case 3 -> Direction.WEST;
            default -> Direction.NORTH;
        };
    }

    // ------------------------------------------------------------------ suelo

    /** Asfalto de Saros con la textura pedida (o la primera que exista de la lista); null si no está Saros. */
    private static BlockState asfalto(int eje, String... texturas) {
        Block b = bloque(RB + ":asphalt");
        if (b == null) return null;
        BlockState s = con(b.defaultBlockState(), "variant", "default");
        s = con(s, "facing", eje == 1 ? "east" : "north");
        for (String t : texturas)
            if (tiene(s, "texture_variant", t)) return con(s, "texture_variant", t);
        return null;
    }

    /** El bloque del suelo para una pieza de {@link Calles} (en la superficie). */
    static BlockState suelo(byte pieza, int eje, boolean puente) {
        BlockState s;
        switch (pieza) {
            case Calles.ASFALTO, Calles.ASFALTO_VIEJO -> {
                s = asfalto(eje, "default");
                return s != null ? s : (pieza == Calles.ASFALTO ? Blocks.BLACK_CONCRETE : Blocks.GRAY_CONCRETE).defaultBlockState();
            }
            case Calles.BACHE -> {
                return Blocks.COBBLED_DEEPSLATE.defaultBlockState();
            }
            case Calles.LINEA_AMARILLA -> {
                s = asfalto(eje, "road_block_linie_yellow");
                return s != null ? s : Blocks.YELLOW_CONCRETE.defaultBlockState();
            }
            case Calles.LINEA_BLANCA -> {
                s = asfalto(eje, "road_block_linie_white", "road_block_linie", "ohae");
                return s != null ? s : Blocks.WHITE_CONCRETE.defaultBlockState();
            }
            case Calles.CEBRA -> {
                s = asfalto(eje, "ohae");
                return s != null ? s : Blocks.WHITE_CONCRETE.defaultBlockState();
            }
            case Calles.BANQUETA, Calles.GUARNICION -> {
                Block b = bloque(RB + ":sidewalk");
                return b != null ? con(b.defaultBlockState(), "variant", "default") : Blocks.SMOOTH_STONE.defaultBlockState();
            }
            case Calles.CAMELLON, Calles.CAMELLON_ORILLA -> {
                return Blocks.DIRT.defaultBlockState();
            }
            case Calles.TIERRA -> {
                return Blocks.DIRT_PATH.defaultBlockState();
            }
            case Calles.GRAVA -> {
                return (puente ? Blocks.POLISHED_ANDESITE : Blocks.GRAVEL).defaultBlockState();
            }
            default -> {
                return null;
            }
        }
    }

    /** Lo que va un bloque arriba del suelo (banqueta a media altura, guarnición, pasto del camellón); null si nada. */
    static BlockState encima(byte pieza) {
        switch (pieza) {
            case Calles.BANQUETA -> {
                Block b = bloque(RB + ":sidewalk");
                if (b != null) {
                    BlockState s = b.defaultBlockState();
                    if (tiene(s, "variant", "8")) return con(s, "variant", "8");
                }
                return Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
            }
            case Calles.GUARNICION -> {
                return Blocks.POLISHED_ANDESITE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
            }
            case Calles.CAMELLON, Calles.CAMELLON_ORILLA -> {
                return Blocks.GRASS_BLOCK.defaultBlockState();
            }
            default -> {
                return null;
            }
        }
    }

    // ------------------------------------------------------------------ muebles

    /** Poste de farol (de abajo hacia arriba), con la cabeza volteando hacia 'd'. */
    static BlockState[] farol(int d) {
        Block poste = bloque(RB + ":street_light_pole"), luz = bloque(RB + ":street_light");
        if (poste != null && luz != null) {
            BlockState p = con(poste.defaultBlockState(), "facing", dir(d));
            return new BlockState[]{p, p, p, p, p, con(luz.defaultBlockState(), "facing", dir(d))};
        }
        BlockState m = Blocks.COBBLESTONE_WALL.defaultBlockState();
        return new BlockState[]{m, m, m, m, Blocks.LANTERN.defaultBlockState()};
    }

    /** Semáforo en amarillo intermitente (no hay luz) mirando hacia 'd'; null si no está Saros Road Signs. */
    static BlockState[] semaforo(int d) {
        Block base = bloque(RS + ":pfosten_unten"), poste = bloque(RS + ":pfosten"), luz = bloque(RS + ":trafficlight");
        if (base == null || poste == null || luz == null) return null;
        BlockState l = con(con(luz.defaultBlockState(), "facing", dir(d)), "light_state", "flashing_yellow");
        return new BlockState[]{base.defaultBlockState(), poste.defaultBlockState(), poste.defaultBlockState(), l};
    }

    /** Señal de alto mirando hacia 'd'; null si no hay una en Saros Road Signs. */
    static BlockState[] alto(int d) {
        Block base = bloque(RS + ":pfosten_unten"), poste = bloque(RS + ":pfosten");
        if (base == null || poste == null) return null;
        for (String n : new String[]{"stop", "schild_stop", "stopschild", "schild_206"}) {
            Block s = bloque(RS + ":" + n);
            if (s != null) return new BlockState[]{base.defaultBlockState(), poste.defaultBlockState(), con(s.defaultBlockState(), "facing", dir(d))};
        }
        return null;
    }

    static BlockState hojas() {
        return Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    }

    static BlockState barandal() {
        return Blocks.ANDESITE_WALL.defaultBlockState();
    }

    private BloquesCalle() {}
}
