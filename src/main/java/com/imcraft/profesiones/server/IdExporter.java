package com.imcraft.profesiones.server;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.TieredItem;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.forgespi.language.IModInfo;
import net.minecraftforge.registries.ForgeRegistries;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * /profesion exportar — guarda en "imcraftprof_ids.txt" (carpeta del juego) la lista de mods
 * y todos los IDs de objetos y criaturas que no son de Minecraft, para configurar kits y ropa.
 */
public final class IdExporter {

    public static int export(CommandSourceStack src) {
        StringBuilder sb = new StringBuilder();
        sb.append("# ImCraft Profesiones - exportación de IDs\n\n");

        sb.append("## Mods instalados\n");
        List<String> mods = new ArrayList<>();
        for (IModInfo info : ModList.get().getMods()) {
            mods.add(info.getModId() + "  " + info.getVersion() + "  (" + info.getDisplayName() + ")");
        }
        mods.sort(String::compareTo);
        mods.forEach(m -> sb.append(m).append('\n'));

        // Objetos agrupados por mod
        Map<String, List<String>> items = new TreeMap<>();
        int itemCount = 0;
        for (var entry : ForgeRegistries.ITEMS.getEntries()) {
            var id = entry.getKey().location();
            if ("minecraft".equals(id.getNamespace())) continue;
            Item item = entry.getValue();
            String tag = "";
            if (item instanceof ArmorItem armor) {
                tag = "  [ropa/armadura: " + armor.getEquipmentSlot().getName() + "]";
            } else if (item instanceof TieredItem || item instanceof ProjectileWeaponItem) {
                tag = "  [herramienta/arma]";
            }
            items.computeIfAbsent(id.getNamespace(), k -> new ArrayList<>()).add(id + tag);
            itemCount++;
        }
        sb.append("\n## Objetos (").append(itemCount).append(")\n");
        for (var e : items.entrySet()) {
            sb.append("\n### ").append(e.getKey()).append('\n');
            e.getValue().stream().sorted().forEach(l -> sb.append(l).append('\n'));
        }

        // Criaturas (para zombies y compatibilidades futuras)
        List<String> entities = new ArrayList<>();
        for (var entry : ForgeRegistries.ENTITY_TYPES.getEntries()) {
            var id = entry.getKey().location();
            if ("minecraft".equals(id.getNamespace())) continue;
            EntityType<?> type = entry.getValue();
            entities.add(id + "  (" + type.getCategory().getName() + ")");
        }
        entities.sort(String::compareTo);
        sb.append("\n## Criaturas (").append(entities.size()).append(")\n");
        entities.forEach(l -> sb.append(l).append('\n'));

        Path out = FMLPaths.GAMEDIR.get().resolve("imcraftprof_ids.txt");
        try {
            Files.writeString(out, sb.toString(), StandardCharsets.UTF_8);
        } catch (Exception ex) {
            src.sendFailure(Component.literal("No se pudo guardar el archivo: " + ex.getMessage()));
            return 0;
        }
        int total = itemCount;
        src.sendSuccess(() -> Component.literal("Exportados " + total + " objetos y " + entities.size()
                + " criaturas en: ").withStyle(ChatFormatting.GREEN)
                .append(Component.literal(out.toAbsolutePath().toString()).withStyle(ChatFormatting.YELLOW)), false);
        return 1;
    }

    private IdExporter() {}
}
