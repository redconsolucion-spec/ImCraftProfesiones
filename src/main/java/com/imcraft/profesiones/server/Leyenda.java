package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.data.Skills;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/**
 * Nivel secreto 11: Leyenda (4.22). Nadie lo ve hasta que lo alcanza, ni siquiera después de que muere una leyenda.
 *  - La experiencia por encima del nivel 10 se junta aparte (en este SavedData, no en el jugador) hasta "experiencia_leyenda".
 *  - Solo 1 leyenda viva por habilidad. Al nombrarse, el progreso hacia el 11 de todos en esa habilidad se borra y nadie
 *    avanza mientras ella viva. Al morir pierde el 11 y el título; el lugar queda libre (oculto) y todos arrancan de 0.
 *  - Título en el chat y en la lista de jugadores; anuncio a todo el servidor.
 *  - Sus obras: 2 encantamientos propios +1, nunca peor que «buena», «Obra de la leyenda <nombre>» (ver Rareza).
 * Las leyendas muertas quedan en "pasadas" (para el diario y el sucesor, 4.22.1).
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class Leyenda {

    /** NBT en el objeto: nombre de la leyenda que lo hizo. */
    public static final String OBRA = "imcraft_leyenda";

    // ------------------------------------------------------------------ registro del servidor

    public static final class Data extends SavedData {
        /** habilidad -> {uuid, nombre, desde} (solo leyendas vivas). */
        final Map<String, CompoundTag> vivas = new HashMap<>();
        /** habilidad -> jugador -> experiencia por encima del 10. */
        final Map<String, Map<UUID, Double>> progreso = new HashMap<>();
        /** Leyendas que ya murieron: {habilidad, uuid, nombre, desde, murio}. */
        final ListTag pasadas = new ListTag();

        static Data get(MinecraftServer s) {
            return s.overworld().getDataStorage().computeIfAbsent(Data::load, Data::new, "imcraftprof_leyendas");
        }

        static Data load(CompoundTag tag) {
            Data d = new Data();
            CompoundTag v = tag.getCompound("vivas");
            for (String k : v.getAllKeys()) d.vivas.put(k, v.getCompound(k));
            CompoundTag p = tag.getCompound("progreso");
            for (String k : p.getAllKeys()) {
                Map<UUID, Double> m = new HashMap<>();
                for (Tag x : p.getList(k, Tag.TAG_COMPOUND)) {
                    CompoundTag c = (CompoundTag) x;
                    if (c.hasUUID("u")) m.put(c.getUUID("u"), c.getDouble("xp"));
                }
                d.progreso.put(k, m);
            }
            d.pasadas.addAll(tag.getList("pasadas", Tag.TAG_COMPOUND));
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            CompoundTag v = new CompoundTag();
            vivas.forEach(v::put);
            tag.put("vivas", v);
            CompoundTag p = new CompoundTag();
            progreso.forEach((k, m) -> {
                ListTag l = new ListTag();
                m.forEach((u, xp) -> {
                    CompoundTag c = new CompoundTag();
                    c.putUUID("u", u);
                    c.putDouble("xp", xp);
                    l.add(c);
                });
                p.put(k, l);
            });
            tag.put("progreso", p);
            tag.put("pasadas", pasadas.copy());
            return tag;
        }
    }

    private static Data data(ServerPlayer p) {
        return p.getServer() == null ? null : Data.get(p.getServer());
    }

    // ------------------------------------------------------------------ consultas

    /** ¿Es la leyenda viva de esa habilidad? */
    public static boolean es(ServerPlayer p, String habilidad) {
        Data d = data(p);
        if (d == null || habilidad == null) return false;
        CompoundTag c = d.vivas.get(habilidad);
        return c != null && c.hasUUID("uuid") && c.getUUID("uuid").equals(p.getUUID());
    }

    /** Habilidades de las que el jugador es leyenda (en el orden de Skills). */
    public static List<String> habilidadesDe(ServerPlayer p) {
        List<String> out = new ArrayList<>();
        Data d = data(p);
        if (d == null) return out;
        for (Skills.Skill s : Skills.SKILLS) {
            CompoundTag c = d.vivas.get(s.id());
            if (c != null && c.hasUUID("uuid") && c.getUUID("uuid").equals(p.getUUID())) out.add(s.id());
        }
        return out;
    }

    /** «de la herrería», «del combate», «de los primeros auxilios». */
    public static String de(String habilidad) {
        return switch (habilidad) {
            case "combate" -> "del combate";
            case "atletismo" -> "del atletismo";
            case "primeros_auxilios" -> "de los primeros auxilios";
            default -> {
                Skills.Skill s = Skills.get(habilidad);
                yield "de la " + (s == null ? habilidad : s.name().toLowerCase(Locale.ROOT));
            }
        };
    }

    // ------------------------------------------------------------------ experiencia por encima del 10

    /** Lo llama SkillData.addXp cuando la habilidad ya está en 10 (cantidad ya multiplicada, sin libro). */
    public static void addXp(ServerPlayer p, String habilidad, double cantidad) {
        Data d = data(p);
        if (d == null || cantidad <= 0 || Skills.get(habilidad) == null) return;
        if (d.vivas.containsKey(habilidad)) return; // congelado mientras viva la leyenda (ella incluida)
        Map<UUID, Double> m = d.progreso.computeIfAbsent(habilidad, k -> new HashMap<>());
        double v = m.getOrDefault(p.getUUID(), 0.0) + cantidad;
        double meta = Math.max(1, KitConfig.settings().experiencia_leyenda);
        if (v >= meta) {
            ascender(p, d, habilidad);
        } else {
            m.put(p.getUUID(), v);
            d.setDirty();
        }
    }

    private static void ascender(ServerPlayer p, Data d, String habilidad) {
        CompoundTag c = new CompoundTag();
        c.putUUID("uuid", p.getUUID());
        c.putString("nombre", p.getGameProfile().getName());
        c.putLong("desde", System.currentTimeMillis());
        d.vivas.put(habilidad, c);
        d.progreso.remove(habilidad); // el progreso de todos se borra y se congela
        d.setDirty();

        String nombreHab = Skills.get(habilidad).name();
        MinecraftServer s = p.getServer();
        s.getPlayerList().broadcastSystemMessage(Component.literal("✦ " + p.getGameProfile().getName() + " es una leyenda "
                + de(habilidad) + " ✦").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        for (ServerPlayer o : s.getPlayerList().getPlayers()) {
            o.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.MASTER, 0.8F, 1.0F);
        }
        p.sendSystemMessage(Component.literal(nombreHab + " sube a nivel 11: Leyenda. Mientras vivas, nadie más podrá alcanzarlo. "
                + "Tus obras llevarán tu nombre.").withStyle(ChatFormatting.GOLD));
        refrescarNombre(p);
        PlayerData.sync(p);
    }

    // ------------------------------------------------------------------ muerte

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onMuerte(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) alMorir(p);
    }

    /** Pierde el nivel 11 y el título; el lugar queda libre (y oculto). */
    public static void alMorir(ServerPlayer p) {
        Data d = data(p);
        if (d == null) return;
        List<String> suyas = habilidadesDe(p);
        if (suyas.isEmpty()) return;
        for (String h : suyas) {
            CompoundTag c = d.vivas.remove(h);
            CompoundTag pas = c.copy();
            pas.putString("habilidad", h);
            pas.putLong("murio", System.currentTimeMillis());
            d.pasadas.add(pas);
            d.progreso.remove(h); // todos arrancan de 0
            p.getServer().getPlayerList().broadcastSystemMessage(Component.literal("Ha muerto " + c.getString("nombre")
                    + ", la leyenda " + de(h) + ".").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), false);
        }
        d.setDirty();
        refrescarNombre(p);
    }

    // ------------------------------------------------------------------ títulos

    /** Título del jugador (null si no tiene). En 4.22.1 se suman discípulo y sucesor. */
    public static MutableComponent titulo(ServerPlayer p) {
        List<String> suyas = habilidadesDe(p);
        if (suyas.isEmpty()) return null;
        StringBuilder sb = new StringBuilder("Leyenda ");
        for (int i = 0; i < suyas.size(); i++) {
            if (i > 0) sb.append(i == suyas.size() - 1 ? " y " : ", ");
            sb.append(de(suyas.get(i)));
        }
        return Component.literal("[" + sb + "]").withStyle(ChatFormatting.GOLD);
    }

    public static void refrescarNombre(ServerPlayer p) {
        p.refreshDisplayName();
        p.refreshTabListName();
    }

    @SubscribeEvent
    public static void onNombre(PlayerEvent.NameFormat e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        MutableComponent t = titulo(p);
        if (t != null) e.setDisplayname(t.append(" ").append(e.getDisplayname()));
    }

    @SubscribeEvent
    public static void onNombreLista(PlayerEvent.TabListNameFormat e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        MutableComponent t = titulo(p);
        if (t == null) return;
        Component base = e.getDisplayName() != null ? e.getDisplayName() : p.getName();
        e.setDisplayName(t.append(" ").append(base.copy()));
    }

    @SubscribeEvent
    public static void onEntrar(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) refrescarNombre(p);
    }

    @SubscribeEvent
    public static void onReaparecer(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) refrescarNombre(p);
    }

    /** Para la pantalla «Mi personaje»: claves «leyenda:<habilidad>» que se mandan solo a la leyenda. */
    public static void agregarAlSync(ServerPlayer p, Map<String, Double> xp) {
        for (String h : habilidadesDe(p)) xp.put("leyenda:" + h, 1.0);
    }

    private Leyenda() {}
}
