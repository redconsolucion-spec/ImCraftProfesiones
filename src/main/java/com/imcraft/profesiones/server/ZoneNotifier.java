package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.world.CityNames;
import com.imcraft.profesiones.world.LostCitiesCompat;
import com.imcraft.profesiones.world.Zones;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Avisos al caminar: "Has llegado a la ciudad tal", "Has entrado al pueblo tal", "Descubriste la metrópoli tal" y
 * "Campo abierto" al salir. Se basa en el centro de Lost Cities del chunk (el mismo que decide los edificios).
 * Para no parpadear en las orillas, el cambio tiene que durar 2 revisiones seguidas (2 s).
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class ZoneNotifier {

    private static final long CAMPO = Long.MIN_VALUE;
    private static final int EVERY = 20, STABLE = 2;
    private static final String DISCOVERED = "imcraftprof_metropolis";

    private static final class State {
        long current;
        long candidate = CAMPO;
        int count;
        boolean known;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        STATES.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        if (p.tickCount % EVERY != 0) return;
        KitConfig.Ajustes s = KitConfig.settings();
        if (!s.aviso_zonas || !LostCitiesCompat.present() || !PlayerData.hasChosen(p)) return;
        ServerLevel level = p.serverLevel();
        if (!LostCitiesCompat.active(level)) return;

        LostCitiesCompat.Chunk c = LostCitiesCompat.chunk(level, p.getBlockX() >> 4, p.getBlockZ() >> 4);
        CityNames.Place place = CityNames.of(level, c);
        long key = place == null ? CAMPO : place.key();

        if (s.aviso_zonas_info_op && p.hasPermissions(2)) debug(p, c, place);

        State st = STATES.computeIfAbsent(p.getUUID(), k -> new State());
        if (!st.known) {
            // primera revisión (al entrar o al aparecer): se anuncia si ya está en una ciudad
            st.known = true;
            st.current = key;
            if (place != null) announce(p, place);
            return;
        }
        if (key == st.current) {
            st.candidate = key;
            st.count = 0;
            return;
        }
        if (key != st.candidate) {
            st.candidate = key;
            st.count = 1;
        } else {
            st.count++;
        }
        if (st.count < STABLE) return;
        st.current = key;
        st.count = 0;
        if (place != null) announce(p, place);
        else if (!(s.aviso_zonas_info_op && p.hasPermissions(2)))
            p.connection.send(new ClientboundSetActionBarTextPacket(Component.literal("Campo abierto").withStyle(ChatFormatting.GRAY)));
    }

    private static void announce(ServerPlayer p, CityNames.Place place) {
        String sub;
        ChatFormatting color;
        switch (place.zone()) {
            case PUEBLO -> {
                sub = "Pueblo";
                color = ChatFormatting.GREEN;
            }
            case METROPOLI -> {
                boolean first = discover(p, place.key());
                sub = first ? "Metrópoli — ¡descubierta!" : "Metrópoli";
                color = ChatFormatting.RED;
            }
            default -> {
                sub = "Ciudad";
                color = ChatFormatting.GOLD;
            }
        }
        p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 50, 20));
        p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(sub).withStyle(color)));
        p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(place.name()).withStyle(ChatFormatting.WHITE)));
    }

    /** Marca la metrópoli como descubierta por este jugador; true si es la primera vez. */
    private static boolean discover(ServerPlayer p, long key) {
        CompoundTag persisted = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        long[] list = persisted.getLongArray(DISCOVERED);
        for (long k : list) if (k == key) return false;
        long[] next = java.util.Arrays.copyOf(list, list.length + 1);
        next[list.length] = key;
        persisted.putLongArray(DISCOVERED, next);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        return true;
    }

    /** ¿Este jugador ya descubrió la metrópoli con ese centro? */
    public static boolean discovered(Player p, long key) {
        for (long k : p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getLongArray(DISCOVERED)) if (k == key) return true;
        return false;
    }

    /** Solo OP: radio, tipo y estilo del chunk en la barra de acción (para pruebas). */
    private static void debug(ServerPlayer p, LostCitiesCompat.Chunk c, CityNames.Place place) {
        String txt;
        if (c == null) txt = "Lost Cities: sin datos";
        else if (!c.city()) txt = "Campo abierto";
        else {
            String style = c.style() == null || c.style().isEmpty() ? "?" : c.style().replace("lostcities:", "").replace("citystyle_", "");
            txt = (place == null ? "Ciudad sin centro" : place.kind() + " " + place.name() + " · radio " + Math.round(c.radius())
                    + " · centro " + place.blockX() + ", " + place.blockZ()) + " · estilo " + style
                    + " · " + (c.building() && c.type() != null && !c.type().isEmpty()
                    ? "edificio " + c.type().replace("imcraftprof:", "").replace("lostcities:", "") : "calle/parque");
        }
        p.connection.send(new ClientboundSetActionBarTextPacket(Component.literal(txt).withStyle(ChatFormatting.GRAY)));
    }

    private ZoneNotifier() {}
}
