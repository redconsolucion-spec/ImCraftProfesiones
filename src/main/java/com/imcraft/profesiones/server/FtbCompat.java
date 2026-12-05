package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.data.Skills;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

/**
 * 5.19.0: enlace con los mods de FTB, sin depender de ellos (todo por reflexión o por cosas de vanilla).
 * <ul>
 *   <li><b>Sin grupos de FTB Teams</b> ({@code ftb_sin_grupos}): FTB Teams 2001.3.x no trae opción en su config; trae
 *   {@code FTBTeamsAPI.api().setPartyCreationFromAPIOnly(true)}, que bloquea el comando y el botón de crear grupo
 *   («In this modpack you cannot create party teams directly!»). Sin grupos nadie puede unirse a uno: cada quien queda
 *   en su equipo personal, que es el que usa FTB Quests. El valor no se guarda: se pone en cada arranque del servidor.</li>
 *   <li><b>Etiquetas de nivel</b> ({@code ftb_etiquetas_nivel}): el jugador lleva {@code imcraft_<habilidad>_<n>} por cada
 *   nivel alcanzado (1 a 10). La tarea «Stage» de FTB Quests, sin Game Stages ni KubeJS, lee estas etiquetas (las de
 *   {@code /tag}) cada segundo; así una misión-llave se completa sola al subir de nivel.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class FtbCompat {

    public static final String PREFIJO = "imcraft_";

    private FtbCompat() {}

    // ------------------------------------------------------------------ FTB Teams: sin grupos

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent e) {
        if (!ModList.get().isLoaded("ftbteams")) return;
        boolean bloquear = KitConfig.settings().ftb_sin_grupos;
        try {
            Object api = Class.forName("dev.ftb.mods.ftbteams.api.FTBTeamsAPI").getMethod("api").invoke(null);
            if (api == null) {
                ImcraftProfesiones.LOGGER.warn("[ImCraft] FTB Teams está, pero su API aún no existe: no se pudieron bloquear los grupos.");
                return;
            }
            Class.forName("dev.ftb.mods.ftbteams.api.FTBTeamsAPI$API")
                    .getMethod("setPartyCreationFromAPIOnly", boolean.class).invoke(api, bloquear);
            ImcraftProfesiones.LOGGER.info("[ImCraft] FTB Teams: crear grupos {}.", bloquear ? "bloqueado (cada quien en su equipo personal)" : "permitido");
        } catch (Throwable t) {
            ImcraftProfesiones.LOGGER.warn("[ImCraft] No se pudo cambiar la creación de grupos de FTB Teams ({}).", t.toString());
        }
    }

    // ------------------------------------------------------------------ etiquetas de nivel

    public static String etiqueta(String habilidad, int nivel) {
        return PREFIJO + habilidad + "_" + nivel;
    }

    /** Pone las etiquetas de los niveles que tiene y quita las de arriba (por si bajó: muerte, reinicio, diario). */
    public static void sincronizar(ServerPlayer p) {
        if (p == null) return;
        boolean activas = KitConfig.settings().ftb_etiquetas_nivel;
        for (Skills.Skill s : Skills.SKILLS) {
            int nivel = activas ? Math.min(Skills.MAX_LEVEL, SkillData.level(p, s.id())) : 0;
            for (int n = 1; n <= Skills.MAX_LEVEL; n++) {
                String t = etiqueta(s.id(), n);
                if (n <= nivel) p.addTag(t);
                else p.removeTag(t);
            }
        }
        etiquetasTitulo(p);
    }

    /** 5.20.1: etiquetas de título para el capítulo secreto: imcraft_maestro e imcraft_leyenda (mientras lo sea). */
    public static void etiquetasTitulo(ServerPlayer p) {
        if (p == null) return;
        boolean activas = KitConfig.settings().ftb_etiquetas_nivel;
        boolean maestro = activas && !PlayerData.root(p).getString(Leyenda.MAESTRO_DE).isEmpty();
        boolean leyenda = activas && !Leyenda.habilidadesDe(p).isEmpty();
        if (maestro) p.addTag(PREFIJO + "maestro");
        else p.removeTag(PREFIJO + "maestro");
        if (leyenda) p.addTag(PREFIJO + "leyenda");
        else p.removeTag(PREFIJO + "leyenda");
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) sincronizar(p);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) sincronizar(p);
    }
}
