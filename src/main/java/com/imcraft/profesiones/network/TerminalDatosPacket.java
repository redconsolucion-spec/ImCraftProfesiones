package com.imcraft.profesiones.network;

import com.imcraft.profesiones.almacen.AlmacenBlockEntity;
import com.imcraft.profesiones.almacen.TerminalMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Servidor -> cliente: lo que hay en el contenedor de la terminal abierta (5.14.0). */
public final class TerminalDatosPacket {

    private final int ventana;
    private final double usados;
    private final float estado;
    private final boolean ratas;
    private final List<TerminalMenu.Entrada> lista;

    private TerminalDatosPacket(int ventana, double usados, float estado, boolean ratas, List<TerminalMenu.Entrada> lista) {
        this.ventana = ventana;
        this.usados = usados;
        this.estado = estado;
        this.ratas = ratas;
        this.lista = lista;
    }

    public static TerminalDatosPacket de(int ventana, AlmacenBlockEntity be, boolean burla) {
        List<TerminalMenu.Entrada> l = new ArrayList<>(be.datos().size() + 1);
        for (var e : be.datos().entrySet()) l.add(new TerminalMenu.Entrada(e.getKey().st, e.getValue().n, e.getValue().orden));
        if (burla) l.add(new TerminalMenu.Entrada(new net.minecraft.world.item.ItemStack(com.imcraft.profesiones.almacen.AlmacenRegistro.RATA.get()),
                1, Long.MAX_VALUE / 2));   // 5.14.4: la rata se asoma (la más reciente)
        return new TerminalDatosPacket(ventana, be.usados(), (float) be.estadoActual(), be.ratas() > 0, l);
    }

    public TerminalDatosPacket(FriendlyByteBuf buf) {
        this.ventana = buf.readVarInt();
        this.usados = buf.readDouble();
        this.estado = buf.readFloat();
        this.ratas = buf.readBoolean();
        int n = buf.readVarInt();
        this.lista = new ArrayList<>(n);
        for (int i = 0; i < n; i++) lista.add(new TerminalMenu.Entrada(buf.readItem(), buf.readVarLong(), buf.readVarLong()));
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(ventana);
        buf.writeDouble(usados);
        buf.writeFloat(estado);
        buf.writeBoolean(ratas);
        buf.writeVarInt(lista.size());
        for (TerminalMenu.Entrada e : lista) {
            buf.writeItem(e.st());
            buf.writeVarLong(e.n());
            buf.writeVarLong(e.orden());
        }
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                com.imcraft.profesiones.client.almacen.AlmacenClient.datos(ventana, lista, usados, estado, ratas));
    }
}
