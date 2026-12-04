package com.imcraft.profesiones.world;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Corte de luz y agua para los muebles de otros mods (Paladin's, CFM/Nosiphus, Let's Do, Vehicle Restored).
 * Refurbished ya se apaga por su cuenta; aquí se cancela el clic derecho en los aparatos de la lista
 * mientras dura el corte, salvo que haya un generador de Refurbished encendido cerca.
 * Lo que ya está prendido (lámparas, apagadores) se puede apagar, pero no volver a prender.
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class ServiceBlocker {

    private static List<Pattern> power, water;
    private static List<String> powerSrc, waterSrc;
    private static final Map<UUID, Long> lastMsg = new HashMap<>();

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        KitConfig.Ajustes set = KitConfig.settings();
        if (!set.corte_servicios) return;
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        if (id == null || id.getNamespace().equals("minecraft") || id.getNamespace().equals("refurbished_furniture")) return;
        String name = id.toString();
        compile(set);
        boolean needsPower = matches(power, name), needsWater = matches(water, name);
        if (!needsPower && !needsWater) return;
        // 5.15.0: el aparato se cuenta en la red (gasta lo que diga energia_consumos); sin corte siempre tiene luz
        boolean conLuz = !needsPower || com.imcraft.profesiones.server.RedElectrica.usarMueble(level, pos, state, false);
        boolean noPower = needsPower && WorldServices.powerOut(level) && !conLuz;
        boolean noWater = needsWater && WorldServices.waterOut(level);
        if (!noPower && !noWater) return;
        // Apagar sí se puede: lámparas y apagadores prendidos.
        if (noPower && !noWater && (isTrue(state, "lit") || isTrue(state, "powered") || isTrue(state, "on"))) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.FAIL);
        tell(event.getEntity(), level, noWater ? "No sale agua: se cortó el servicio."
                : "No hay luz: no alcanza lo de los generadores, fuentes caseras o baterías cerca (revísalo con el multímetro).");
    }

    private static void compile(KitConfig.Ajustes set) {
        if (power == null || powerSrc != set.corte_luz_bloques) {
            powerSrc = set.corte_luz_bloques;
            power = toPatterns(powerSrc);
        }
        if (water == null || waterSrc != set.corte_agua_bloques) {
            waterSrc = set.corte_agua_bloques;
            water = toPatterns(waterSrc);
        }
    }

    private static List<Pattern> toPatterns(List<String> src) {
        List<Pattern> out = new ArrayList<>();
        if (src == null) return out;
        for (String s : src) {
            try {
                out.add(Pattern.compile(s));
            } catch (RuntimeException e) {
                ImcraftProfesiones.LOGGER.warn("Expresión inválida en los cortes: {}", s);
            }
        }
        return out;
    }

    private static boolean matches(List<Pattern> list, String id) {
        for (Pattern p : list) if (p.matcher(id).matches()) return true;
        return false;
    }

    static boolean isTrue(BlockState state, String prop) {
        for (Property<?> p : state.getProperties()) {
            if (p.getName().equals(prop)) return Boolean.TRUE.equals(state.getValue(p));
        }
        return false;
    }

    /** ¿Hay un generador de Refurbished encendido a menos de r bloques? */
    public static boolean generatorNear(ServerLevel level, BlockPos pos, int r) {
        if (r <= 0) return false;
        int c0x = (pos.getX() - r) >> 4, c1x = (pos.getX() + r) >> 4;
        int c0z = (pos.getZ() - r) >> 4, c1z = (pos.getZ() + r) >> 4;
        long r2 = (long) r * r;
        for (int cx = c0x; cx <= c1x; cx++)
            for (int cz = c0z; cz <= c1z; cz++) {
                if (!level.hasChunk(cx, cz)) continue;
                LevelChunk chunk = level.getChunk(cx, cz);
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    BlockPos p = be.getBlockPos();
                    if (p.distSqr(pos) > r2) continue;
                    BlockState s = be.getBlockState();
                    ResourceLocation id = ForgeRegistries.BLOCKS.getKey(s.getBlock());
                    if (id == null || !id.getPath().endsWith("electricity_generator")) continue;
                    if (isTrue(s, "powered")) return true;
                }
            }
        return false;
    }

    private static void tell(Player player, ServerLevel level, String text) {
        long now = level.getGameTime();
        Long last = lastMsg.get(player.getUUID());
        if (last != null && now - last < 40) return;
        lastMsg.put(player.getUUID(), now);
        player.displayClientMessage(Component.literal(text).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
    }

    private ServiceBlocker() {}
}
