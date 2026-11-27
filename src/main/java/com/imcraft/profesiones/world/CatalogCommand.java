package com.imcraft.profesiones.world;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.imcraft.profesiones.ImcraftProfesiones;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.Vec3;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * /imcraft catalogo: pone todos los edificios de ImCraft, uno de cada uno, en filas a partir de donde estás
 * (pensado para un mundo plano). Cada edificio lleva un letrero con su nombre al frente (lado norte) y
 * calles de 8 bloques entre ellos. Sirve para revisarlos en el juego sin buscarlos en las ciudades.
 */
public final class CatalogCommand {

    private static final int STREET = 8;
    private static final int ROW_WIDTH = 200;

    public static int run(CommandSourceStack src) {
        ServerLevel level = src.getLevel();
        Vec3 at = src.getPosition();
        JsonArray list;
        try (InputStream in = CatalogCommand.class.getResourceAsStream("/data/imcraftprof/catalogo.json")) {
            if (in == null) {
                src.sendFailure(Component.literal("Falta catalogo.json en el mod."));
                return 0;
            }
            list = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray();
        } catch (Exception e) {
            src.sendFailure(Component.literal("No se pudo leer el catálogo: " + e.getMessage()));
            return 0;
        }
        int x0 = (int) Math.floor(at.x) + 4, z0 = (int) Math.floor(at.z) + 4;
        int ground = (int) Math.floor(at.y) - 1;
        int x = x0, z = z0, rowDepth = 0, placed = 0, furniture = 0;
        for (var el : list) {
            JsonObject o = el.getAsJsonObject();
            String key = o.get("clave").getAsString();
            int w = o.get("ancho").getAsInt(), d = o.get("fondo").getAsInt(), below = o.get("sotano").getAsInt();
            if (x > x0 && x + w > x0 + ROW_WIDTH) {
                x = x0;
                z += rowDepth + STREET;
                rowDepth = 0;
            }
            Optional<StructureTemplate> t = level.getStructureManager().get(new ResourceLocation(ImcraftProfesiones.MODID, "catalogo/" + key));
            if (t.isEmpty()) {
                src.sendFailure(Component.literal("Falta la estructura de " + key));
                continue;
            }
            int baseY = Math.max(ground, level.getMinBuildHeight() + below + 1);
            BlockPos origin = new BlockPos(x, baseY - below, z);
            StructurePlaceSettings settings = new StructurePlaceSettings();
            t.get().placeInWorld(level, origin, origin, settings, level.random, Block.UPDATE_CLIENTS);
            BlockPos max = origin.offset(w - 1, o.get("alto").getAsInt() - 1, d - 1);
            furniture += FurniturePlacer.processArea(level, origin, max);
            sign(level, new BlockPos(x + w / 2, baseY + 1, z - 2), o.get("nombre").getAsString());
            placed++;
            rowDepth = Math.max(rowDepth, d);
            x += w + STREET;
        }
        int n = placed, f = furniture;
        src.sendSuccess(() -> Component.literal("Catálogo listo: " + n + " edificios, " + f + " muebles de otros mods colocados.")
                .withStyle(ChatFormatting.GREEN), true);
        return placed;
    }

    private static void sign(ServerLevel level, BlockPos pos, String name) {
        level.setBlock(pos, Blocks.OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, 8), Block.UPDATE_CLIENTS);
        if (level.getBlockEntity(pos) instanceof SignBlockEntity sign) {
            SignText text = new SignText();
            String[] words = name.split(" ");
            String[] lines = new String[]{"", "", "", ""};
            int line = 0;
            for (String wd : words) {
                if (line < 4 && lines[line].length() + wd.length() + 1 > 15 && !lines[line].isEmpty()) line++;
                if (line >= 4) break;
                lines[line] = lines[line].isEmpty() ? wd : lines[line] + " " + wd;
            }
            for (int i = 0; i < 4; i++) text = text.setMessage(i, Component.literal(lines[i]));
            sign.setText(text, true);
            sign.setChanged();
            level.sendBlockUpdated(pos, sign.getBlockState(), sign.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private CatalogCommand() {}
}
