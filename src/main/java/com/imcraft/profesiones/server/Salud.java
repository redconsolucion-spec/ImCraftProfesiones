package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.data.Padecimientos;
import com.imcraft.profesiones.network.Network;
import com.imcraft.profesiones.network.SaludPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Padecimientos del personaje: puntos por tipo, etapa y efectos permanentes (atributos).
 * Se guardan en el NBT del jugador en una llave propia que NO se copia al morir: el personaje nuevo empieza sano.
 */
public final class Salud {

    private static final String KEY = ImcraftProfesiones.MODID + "_salud";
    private static final long TICKS_DIA = 24000L;

    private static final UUID VIDA_ID = UUID.fromString("6f1b6c2e-3a41-4c55-9d1e-0a1b2c3d4e21");
    private static final UUID VEL_ID = UUID.fromString("6f1b6c2e-3a41-4c55-9d1e-0a1b2c3d4e22");
    private static final UUID ATQ_ID = UUID.fromString("6f1b6c2e-3a41-4c55-9d1e-0a1b2c3d4e23");

    private static CompoundTag root(Player p) {
        CompoundTag all = p.getPersistentData();
        if (!all.contains(KEY)) all.put(KEY, new CompoundTag());
        return all.getCompound(KEY);
    }

    private static CompoundTag tipo(Player p, String id) {
        CompoundTag r = root(p);
        if (!r.contains(id)) r.put(id, new CompoundTag());
        return r.getCompound(id);
    }

    public static int puntos(Player p, String id) {
        return root(p).getCompound(id).getInt("p");
    }

    /** Etapa actual (0 sano ... 4 severo). El severo se queda aunque bajen los puntos. */
    public static int etapa(Player p, String id) {
        CompoundTag t = root(p).getCompound(id);
        if (t.getBoolean("sev")) return Padecimientos.SEVERO;
        return Padecimientos.etapa(t.getInt("p"));
    }

    public static boolean severo(Player p, String id) {
        return etapa(p, id) >= Padecimientos.SEVERO;
    }

    /** ¿Tiene alivio por medicina ahora? */
    public static boolean alivio(Player p, String id) {
        return root(p).getCompound(id).getLong("alv") > p.level().getGameTime();
    }

    /** Etapa para los síntomas: con alivio, a lo más moderado (los bloqueos del severo siguen). */
    public static int efectiva(Player p, String id) {
        int e = etapa(p, id);
        return alivio(p, id) ? Math.min(e, Padecimientos.MODERADO) : e;
    }

    /** Última vez que se trató este padecimiento (para no repetir la dosis). */
    public static long ultimoTrato(Player p, String id) {
        return root(p).getCompound(id).getLong("trat");
    }

    /** Medicina: quita puntos (el severo no baja) y da alivio por unos minutos. */
    public static void tratar(ServerPlayer p, String id, int puntos, long alivioTicks) {
        Padecimientos.Tipo info = Padecimientos.get(id);
        if (info == null) return;
        int antes = etapa(p, id);
        CompoundTag t = tipo(p, id);
        long ahora = p.level().getGameTime();
        if (!t.getBoolean("sev")) t.putInt("p", Math.max(0, t.getInt("p") - puntos));
        t.putLong("trat", ahora);
        t.putLong("alv", ahora + alivioTicks);
        t.putBoolean("alvOn", true);
        int despues = etapa(p, id);
        if (despues < antes) {
            p.sendSystemMessage(Component.literal(info.nombre() + ": mejoraste (" + Padecimientos.etapaNombre(despues) + ").")
                    .withStyle(ChatFormatting.GREEN));
        }
        aplicar(p);
        sync(p);
    }

    /** Etapas de todos los tipos (para el cliente y el diario). */
    public static Map<String, Integer> etapas(Player p) {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (Padecimientos.Tipo t : Padecimientos.TIPOS) out.put(t.id(), etapa(p, t.id()));
        return out;
    }

    /** La peor etapa entre los tipos que afectan la escritura, y cuál es. */
    public static String peorParaEscribir(Player p) {
        String peor = null;
        int e = Padecimientos.SANO;
        for (Padecimientos.Tipo t : Padecimientos.TIPOS) {
            if (t.diario().isEmpty()) continue;
            int et = etapa(p, t.id());
            if (et > e) {
                e = et;
                peor = t.id();
            }
        }
        return e >= Padecimientos.GRAVE ? peor : null;
    }

    /** Suma puntos (o los pone, si fijar) y avisa si cambió de etapa. Marca la exposición para que no baje pronto. */
    public static void sumar(ServerPlayer p, String id, int puntos, boolean avisar) {
        Padecimientos.Tipo info = Padecimientos.get(id);
        if (info == null) return;
        int antes = etapa(p, id);
        CompoundTag t = tipo(p, id);
        t.putInt("p", Math.max(0, Math.min(30, t.getInt("p") + puntos)));
        t.putLong("ult", p.level().getGameTime());
        if (Padecimientos.etapa(t.getInt("p")) >= Padecimientos.SEVERO) t.putBoolean("sev", true);
        int despues = etapa(p, id);
        if (despues != antes) cambio(p, info, antes, despues, avisar);
    }

    /** Para el comando: fija los puntos (y quita el severo si bajan de 10). */
    public static void fijar(ServerPlayer p, String id, int puntos) {
        Padecimientos.Tipo info = Padecimientos.get(id);
        if (info == null) return;
        int antes = etapa(p, id);
        CompoundTag t = tipo(p, id);
        t.putInt("p", Math.max(0, Math.min(30, puntos)));
        t.putLong("ult", p.level().getGameTime());
        t.putBoolean("sev", puntos >= Padecimientos.UMBRAL[3]);
        int despues = etapa(p, id);
        if (despues != antes) cambio(p, info, antes, despues, true);
        else sync(p);
    }

    private static void cambio(ServerPlayer p, Padecimientos.Tipo info, int antes, int despues, boolean avisar) {
        if (avisar && despues > antes && despues >= Padecimientos.MODERADO) {
            String texto = switch (despues) {
                case Padecimientos.MODERADO -> info.nombre() + ": moderado. Cuídate o va a empeorar.";
                case Padecimientos.GRAVE -> info.nombre() + ": GRAVE. " + info.grave();
                default -> info.nombre() + ": SEVERO, ya no se quita. " + info.severo();
            };
            p.sendSystemMessage(Component.literal(texto).withStyle(despues >= Padecimientos.GRAVE ? ChatFormatting.RED : ChatFormatting.GOLD));
        } else if (avisar && despues < antes) {
            p.sendSystemMessage(Component.literal(info.nombre() + ": mejoraste (" + Padecimientos.etapaNombre(despues) + ").")
                    .withStyle(ChatFormatting.GREEN));
        }
        aplicar(p);
        sync(p);
    }

    /** Baja 1 punto por tipo cada N días sin exponerse. Llamar de vez en cuando (cada pocos segundos). */
    public static void bajar(ServerPlayer p) {
        double dias = KitConfig.settings().riesgo_dias_para_bajar;
        if (dias <= 0) return;
        long periodo = (long) (dias * TICKS_DIA);
        long ahora = p.level().getGameTime();
        CompoundTag r = root(p);
        boolean cambio = false;
        for (String id : r.getAllKeys()) {
            CompoundTag t = r.getCompound(id);
            if (t.getBoolean("alvOn") && t.getLong("alv") <= ahora) {
                t.putBoolean("alvOn", false);
                Padecimientos.Tipo info = Padecimientos.get(id);
                if (info != null && etapa(p, id) >= Padecimientos.GRAVE) {
                    p.displayClientMessage(Component.literal(info.nombre() + ": se acabó el efecto de la medicina.")
                            .withStyle(ChatFormatting.GOLD), true);
                }
                cambio = true;
            }
            int pts = t.getInt("p");
            if (pts <= 0) continue;
            long ult = t.getLong("ult");
            if (ult > ahora) ult = ahora; // mundo con tiempo reiniciado
            if (ahora - ult < periodo) continue;
            int antes = etapa(p, id);
            t.putInt("p", pts - 1);
            t.putLong("ult", ahora);
            int despues = etapa(p, id);
            if (despues != antes) {
                Padecimientos.Tipo info = Padecimientos.get(id);
                if (info != null && despues < antes) {
                    p.sendSystemMessage(Component.literal(info.nombre() + ": mejoraste (" + Padecimientos.etapaNombre(despues) + ").")
                            .withStyle(ChatFormatting.GREEN));
                }
                cambio = true;
            }
        }
        if (cambio) {
            aplicar(p);
            sync(p);
        }
    }

    /** Efectos permanentes: vida máxima, velocidad y velocidad de ataque. */
    public static void aplicar(ServerPlayer p) {
        double vida = 0, vel = 0, atq = 0;
        int intox = efectiva(p, "intoxicacion"), infec = efectiva(p, "infeccion"), espalda = efectiva(p, "espalda");
        int manos = efectiva(p, "manos"), dedos = efectiva(p, "dedos");
        if (intox >= Padecimientos.SEVERO) vida -= 4;
        if (infec >= Padecimientos.SEVERO) vida -= 4;
        if (espalda == Padecimientos.GRAVE) vel -= 0.05;
        if (espalda >= Padecimientos.SEVERO) vel -= 0.12;
        if (manos == Padecimientos.GRAVE) atq -= 0.10;
        if (manos >= Padecimientos.SEVERO) atq -= 0.25;
        if (dedos == Padecimientos.GRAVE) atq -= 0.08;
        if (dedos >= Padecimientos.SEVERO) atq -= 0.20;
        set(p, Attributes.MAX_HEALTH, VIDA_ID, vida, AttributeModifier.Operation.ADDITION);
        set(p, Attributes.MOVEMENT_SPEED, VEL_ID, vel, AttributeModifier.Operation.MULTIPLY_TOTAL);
        set(p, Attributes.ATTACK_SPEED, ATQ_ID, atq, AttributeModifier.Operation.MULTIPLY_TOTAL);
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }

    private static void set(Player p, Attribute attribute, UUID id, double amount, AttributeModifier.Operation op) {
        AttributeInstance inst = p.getAttribute(attribute);
        if (inst == null) return;
        inst.removeModifier(id);
        if (amount != 0) inst.addPermanentModifier(new AttributeModifier(id, "imcraftprof_salud", amount, op));
    }

    public static void sync(ServerPlayer p) {
        java.util.Set<String> alivios = new java.util.HashSet<>();
        for (Padecimientos.Tipo t : Padecimientos.TIPOS) if (alivio(p, t.id())) alivios.add(t.id());
        Network.sendTo(p, new SaludPacket(etapas(p), alivios));
    }

    /** Lista para el comando y la pantalla de muerte: "Vista dañada (grave)". */
    public static java.util.List<String> resumen(Player p, int desde) {
        java.util.List<String> out = new java.util.ArrayList<>();
        for (Padecimientos.Tipo t : Padecimientos.TIPOS) {
            int e = etapa(p, t.id());
            if (e >= desde) out.add(t.nombre() + " (" + Padecimientos.etapaNombre(e) + ")");
        }
        return out;
    }

    private Salud() {}
}
