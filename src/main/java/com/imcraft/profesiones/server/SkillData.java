package com.imcraft.profesiones.server;

import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.data.ClientCache;
import com.imcraft.profesiones.data.Skills;
import com.imcraft.profesiones.data.Stats;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Experiencia de habilidades del jugador (guardada en su NBT). */
public final class SkillData {

    /** Jugadores con experiencia nueva que aún no se ha enviado al cliente. */
    private static final Set<UUID> DIRTY = ConcurrentHashMap.newKeySet();

    public static Map<String, Double> xpMap(Player p) {
        if (p.level().isClientSide) return ClientCache.skills;
        Map<String, Double> out = new HashMap<>();
        CompoundTag skills = PlayerData.root(p).getCompound("skills");
        for (String key : skills.getAllKeys()) out.put(key, skills.getDouble(key));
        return out;
    }

    public static int level(Player p, String skill) {
        return Skills.level(xpMap(p), skill);
    }

    public static void setAll(ServerPlayer p, Map<String, Double> xp) {
        CompoundTag root = PlayerData.root(p);
        CompoundTag skills = new CompoundTag();
        xp.forEach((k, v) -> skills.putDouble(k, Math.max(0, Math.min(Skills.maxXp(), v))));
        root.put("skills", skills);
        PlayerData.saveRoot(p, root);
        FtbCompat.sincronizar(p); // 5.19.0: etiquetas de nivel para FTB Quests
        Leyenda.revisarMaestro(p); // 5.19.3
    }

    /** Pone los niveles iniciales de una profesión (borra lo anterior). */
    public static void setStarting(ServerPlayer p, String professionId) {
        Map<String, Double> xp = new HashMap<>();
        Skills.startingLevels(professionId).forEach((skill, lvl) -> xp.put(skill, Skills.xpForLevel(lvl)));
        setAll(p, xp);
    }

    public static void clear(ServerPlayer p) {
        setAll(p, Map.of());
    }

    /**
     * Suma experiencia aplicando: ajuste global, rasgos (Aprendiz rápido/lento) y el libro del rango actual.
     */
    public static void addXp(ServerPlayer p, String skill, double base) {
        if (base <= 0 || !PlayerData.hasChosen(p) || Skills.get(skill) == null) return;
        Map<String, Double> xp = xpMap(p);
        double old = xp.getOrDefault(skill, 0.0);
        int oldLevel = Skills.level(old);
        double mult = KitConfig.settings().multiplicador_experiencia * Stats.mul(PlayerData.stats(p).xp)
                * Leyenda.bono(p, skill); // 4.22.1: discípulo +10 %, sucesor +20 %
        if (oldLevel >= Skills.MAX_LEVEL) {
            // 4.22: por encima del 10 se junta aparte hacia la Leyenda (oculto; sin libro)
            Leyenda.addXp(p, skill, base * mult);
            return;
        }

        int vol = Skills.bookVolumeForLevel(oldLevel);
        if (PlayerData.hasBook(p, skill + "_" + vol)) mult *= Skills.BOOK_MULTIPLIER[vol - 1];

        double now = Math.min(Skills.maxXp(), old + base * mult);
        CompoundTag root = PlayerData.root(p);
        CompoundTag skills = root.getCompound("skills");
        skills.putDouble(skill, now);
        root.put("skills", skills);
        p.getPersistentData().put(PlayerData.KEY, root);

        int newLevel = Skills.level(now);
        if (newLevel > oldLevel) {
            PlayerData.invalidate(p);
            PlayerData.applyAttributes(p);
            PlayerData.sync(p);
            DIRTY.remove(p.getUUID());
            FtbCompat.sincronizar(p); // 5.19.0: etiqueta del nivel nuevo (misiones de FTB Quests)
            Leyenda.alSubir(p, skill, oldLevel, newLevel); // 5.19.3: «Maestro de <oficio>» al llegar a 7
            p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5F, 1.6F);
            p.sendSystemMessage(Component.literal("¡" + Skills.get(skill).name() + " sube a nivel " + newLevel + "!")
                    .withStyle(ChatFormatting.GOLD));
        } else {
            DIRTY.add(p.getUUID());
        }
    }

    /** Envía al cliente la experiencia pendiente (se llama cada pocos segundos). */
    public static void flush(ServerPlayer p) {
        if (DIRTY.remove(p.getUUID())) PlayerData.sync(p);
    }

    public static void forget(Player p) {
        DIRTY.remove(p.getUUID());
    }

    private SkillData() {}
}
