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
    public static volatile String profession = "";
    public static volatile List<String> traits = new ArrayList<>();
    public static volatile List<String> books = new ArrayList<>();
    public static volatile Stats stats = Stats.EMPTY;
    /** El servidor pidió abrir la pantalla de selección. */
    public static volatile boolean pendingOpen = false;

    public static void set(boolean isChosen, String prof, List<String> traitIds, List<String> bookIds) {
        chosen = isChosen;
        profession = prof;
        traits = new ArrayList<>(traitIds);
        books = new ArrayList<>(bookIds);
        stats = isChosen ? Stats.of(prof, traitIds, bookIds) : Stats.of("", List.of(), bookIds);
    }

    public static void reset() {
        set(false, "", List.of(), List.of());
        stats = Stats.EMPTY;
        pendingOpen = false;
    }

    private ClientCache() {}
}
