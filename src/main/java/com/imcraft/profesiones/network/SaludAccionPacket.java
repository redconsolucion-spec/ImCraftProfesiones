package com.imcraft.profesiones.network;

import com.imcraft.profesiones.item.MedicinaItem;
import com.imcraft.profesiones.server.FirstAidCompat;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> servidor (5.21.1): desde la pestaña Salud de «Mi personaje»: vendar una parte (0) o tomar medicina (1). */
public final class SaludAccionPacket {

    public static final int VENDAR = 0, MEDICINA = 1;

    private final int accion;
    private final String dato;

    public SaludAccionPacket(int accion, String dato) {
        this.accion = accion;
        this.dato = dato;
    }

    public SaludAccionPacket(FriendlyByteBuf buf) {
        this.accion = buf.readByte();
        this.dato = buf.readUtf(64);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeByte(accion);
        buf.writeUtf(dato, 64);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer p = ctx.get().getSender();
        if (p == null || !p.isAlive()) return;
        if (accion == VENDAR) {
            try {
                FirstAidCompat.vendar(p, Integer.parseInt(dato));
            } catch (NumberFormatException ignored) {
            }
        } else if (accion == MEDICINA) {
            MedicinaItem.tomarDesdeMenu(p, dato);
        }
    }
}
