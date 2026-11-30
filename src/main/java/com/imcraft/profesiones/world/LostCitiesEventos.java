package com.imcraft.profesiones.world;

import com.imcraft.profesiones.ImcraftProfesiones;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

/**
 * Eventos de {@link Variety} y {@link CitySizes}. Esas clases usan tipos de Lost Cities en sus métodos: si se
 * registraran solas en el bus de eventos, Forge las leería al cargar y, sin Lost Cities, el mod no arrancaría
 * (NoClassDefFoundError CityStyle). Aquí solo se tocan si Lost Cities está instalado.
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class LostCitiesEventos {

    private static boolean hay() {
        return ModList.get().isLoaded("lostcities");
    }

    @SubscribeEvent
    public static void onAboutToStart(ServerAboutToStartEvent event) {
        if (hay()) Variety.alIniciar(event.getServer().getWorldData().worldGenOptions().seed());
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        if (!hay()) return;
        Variety.alDetener();
        CitySizes.alDetener();
    }

    private LostCitiesEventos() {}
}
