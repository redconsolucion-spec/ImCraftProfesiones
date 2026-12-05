package com.imcraft.profesiones.data;

import java.util.ArrayList;
import java.util.List;

/**
 * Copia en el cliente de la elección del jugador local.
 * Se necesita para que la velocidad de minado coincida en cliente y servidor.
 * No usa clases exclusivas del cliente, así que es seguro cargarla en un servidor dedicado.
 */
public final class ClientCache {

    public static volatile boolean chosen = false;
    /** 5.4: rango de peso (-1 = sin dato) y tendencia (-1, 0, 1). */
    public static volatile int pesoRango = -1, pesoTendencia = 0;
    /** 5.13.2: lo que cargas y lo que aguantas (kg); nivel 0 bien, 1 cargado, 2 muy cargado, 3 sobrecargado; -1 apagado. */
    public static volatile float cargaKg = 0, cargaLimite = 20;
    public static volatile int cargaNivel = -1;
    public static volatile String profession = "";
    public static volatile List<String> traits = new ArrayList<>();
    public static volatile List<String> books = new ArrayList<>();
    public static volatile java.util.Map<String, Double> skills = new java.util.HashMap<>();
    public static volatile List<String> magazines = new ArrayList<>();
    /** Aviso de receta bloqueada (se dibuja dentro de la mesa de crafteo). */
    public static volatile String lockName = "";
    public static volatile String lockRequirement = "";
    public static volatile long lockUntil = 0;
    public static volatile com.imcraft.profesiones.network.DeathInfoPacket death = null;
    public static volatile Stats stats = Stats.EMPTY;
    /** Etapa de cada padecimiento del jugador local (0 sano ... 4 severo). */
    public static volatile java.util.Map<String, Integer> salud = new java.util.LinkedHashMap<>();
    /** Encabezado del aviso de receta bloqueada; vacío = "No sabes fabricar: ". */
    public static volatile String lockEncabezado = "";

    public static int salud(String id) {
        return salud.getOrDefault(id, 0);
    }

    /** Padecimientos con alivio por medicina (sin síntomas por un rato). */
    public static volatile java.util.Set<String> alivios = new java.util.HashSet<>();
    /** 5.22.0: heridas por parte del cuerpo (HeridasPacket). */
    public static volatile java.util.List<Heridas.Herida> heridas = java.util.List.of();
    /** 5.23.0: ticks del reloj del mundo que dura un día visible (lo manda el servidor). */
    public static volatile long ticksDia = 24000;

    /** Etapa para los síntomas: con alivio, a lo más moderado. */
    public static int efecto(String id) {
        int e = salud(id);
        return alivios.contains(id) ? Math.min(e, 2) : e;
    }

    /** El servidor pidió abrir la pantalla de selección. */
    public static volatile boolean pendingOpen = false;
    /** Zonas de inicio que mandó el servidor junto con la orden de abrir la pantalla. */
    public static volatile List<com.imcraft.profesiones.network.OpenScreenPacket.SpawnOption> spawnOptions = new ArrayList<>();

    public static void set(boolean isChosen, String prof, List<String> traitIds, List<String> bookIds,
                           java.util.Map<String, Double> skillXp) {
        chosen = isChosen;
        profession = prof;
        traits = new ArrayList<>(traitIds);
        books = new ArrayList<>(bookIds);
        skills = new java.util.HashMap<>(skillXp);
        com.imcraft.profesiones.config.KitConfig.Ajustes set = com.imcraft.profesiones.config.KitConfig.settings();
        stats = Stats.of(isChosen ? prof : "", isChosen ? traitIds : List.of(), bookIds, skillXp,
                set.multiplicador_bonos_rasgos, set.multiplicador_bonos_libros);
    }

    public static void reset() {
        set(false, "", List.of(), List.of(), java.util.Map.of());
        magazines = new ArrayList<>();
        stats = Stats.EMPTY;
        pendingOpen = false;
        salud = new java.util.LinkedHashMap<>();
        alivios = new java.util.HashSet<>();
        heridas = java.util.List.of();
    }

    private ClientCache() {}
}
