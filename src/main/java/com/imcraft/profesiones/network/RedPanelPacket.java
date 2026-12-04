package com.imcraft.profesiones.network;

import com.imcraft.profesiones.almacen.TerminalMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** 5.17: servidor -> cliente: lo de la red para el panel de una mesa o la fragua (activo = la mesa está pegada a un tubo). */
public final class RedPanelPacket {

    public final int ventana;
    public final boolean activo;
    public final String aviso;
    public final List<TerminalMenu.Entrada> lista;

    public RedPanelPacket(int ventana, boolean activo, String aviso, List<TerminalMenu.Entrada> lista) {
        this.ventana = ventana;
        this.activo = activo;
        this.aviso = aviso;
        this.lista = lista;
    }

    public RedPanelPacket(FriendlyByteBuf buf) {
        ventana = buf.readVarInt();
        activo = buf.readBoolean();
        aviso = buf.readUtf();
        int n = buf.readVarInt();
        lista = new ArrayList<>(n);
        for (int i = 0; i < n; i++) lista.add(new TerminalMenu.Entrada(buf.readItem(), buf.readVarLong(), buf.readVarLong(), buf.readUtf()));
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(ventana);
        buf.writeBoolean(activo);
        buf.writeUtf(aviso);
        buf.writeVarInt(lista.size());
        for (TerminalMenu.Entrada e : lista) {
            buf.writeItem(e.st());
            buf.writeVarLong(e.n());
            buf.writeVarLong(e.orden());
            buf.writeUtf(e.donde());
        }
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.imcraft.profesiones.client.almacen.PanelRedVista.datos(this));
    }
}
