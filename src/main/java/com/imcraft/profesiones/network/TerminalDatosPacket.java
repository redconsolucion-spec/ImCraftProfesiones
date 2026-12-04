package com.imcraft.profesiones.network;

import com.imcraft.profesiones.almacen.AlmacenBlockEntity;
import com.imcraft.profesiones.almacen.TerminalMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Servidor -> cliente: lo que hay en el contenedor de la terminal abierta (5.14.0). 5.14.4: si hay ratas (y la rata de
 * burla en la lista). 5.14.5: el apartado del congelador, las capacidades y el estado de la cámara fría.
 */
public final class TerminalDatosPacket {

    public final int ventana;
    public final double usados, usadosFrio;
    public final float estado;
    public final boolean ratas;
    public final long capacidad, capFrio;
    /** 0 sin cámara, 1 encendida, 2 sin luz. */
    public final byte camara;
    public final List<TerminalMenu.Entrada> lista, frio;
    /** 5.16.1: aviso de la red. */
    public final String aviso;

    private TerminalDatosPacket(int ventana, double usados, float estado, boolean ratas, List<TerminalMenu.Entrada> lista,
                                double usadosFrio, long capacidad, long capFrio, byte camara, List<TerminalMenu.Entrada> frio, String aviso) {
        this.aviso = aviso;
        this.ventana = ventana;
        this.usados = usados;
        this.estado = estado;
        this.ratas = ratas;
        this.lista = lista;
        this.usadosFrio = usadosFrio;
        this.capacidad = capacidad;
        this.capFrio = capFrio;
        this.camara = camara;
        this.frio = frio;
    }

    private static List<TerminalMenu.Entrada> lista(Map<AlmacenBlockEntity.Clave, AlmacenBlockEntity.Cuenta> m, int extra) {
        List<TerminalMenu.Entrada> l = new ArrayList<>(m.size() + extra);
        for (var e : m.entrySet()) l.add(new TerminalMenu.Entrada(e.getKey().st, e.getValue().n, e.getValue().orden));
        return l;
    }

    public static TerminalDatosPacket de(int ventana, AlmacenBlockEntity be, boolean burla) {
        List<TerminalMenu.Entrada> l = lista(be.datos(), 1);
        if (burla) l.add(new TerminalMenu.Entrada(new net.minecraft.world.item.ItemStack(com.imcraft.profesiones.almacen.AlmacenRegistro.RATA.get()),
                1, Long.MAX_VALUE / 2));   // 5.14.4: la rata se asoma (la más reciente)
        byte cam = (byte) (!be.camara() ? 0 : be.encendida() ? 1 : 2);
        return new TerminalDatosPacket(ventana, be.usados(), (float) be.estadoActual(), be.ratas() > 0, l,
                be.usadosFrio(), be.capacidad(), be.capFrio(), cam, lista(be.frio(), 0), "");
    }

    /** 5.16.1: lo de toda la red (terminal de red y terminal de mano). */
    public static TerminalDatosPacket deRed(int ventana, net.minecraft.world.level.Level l, com.imcraft.profesiones.almacen.RedTubos.Red r, String aviso) {
        double usados = 0, usadosFrio = 0, estado = 100;
        long cap = 0, capFrio = 0;
        boolean ratas = false, camara = false, luz = false;
        for (AlmacenBlockEntity be : r.utiles(l)) {
            usados += be.usados();
            usadosFrio += be.usadosFrio();
            cap += be.capacidad();
            capFrio += be.capFrio();
            estado = Math.min(estado, be.estadoActual());
            ratas |= be.ratas() > 0;
            camara |= be.camara();
            luz |= be.camara() && be.encendida();
        }
        byte cam = (byte) (!camara ? 0 : luz ? 1 : 2);
        return new TerminalDatosPacket(ventana, usados, (float) estado, ratas, com.imcraft.profesiones.almacen.RedTubos.lista(l, r, false),
                usadosFrio, cap, capFrio, cam, com.imcraft.profesiones.almacen.RedTubos.lista(l, r, true), aviso);
    }

    private static List<TerminalMenu.Entrada> leer(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<TerminalMenu.Entrada> l = new ArrayList<>(n);
        for (int i = 0; i < n; i++) l.add(new TerminalMenu.Entrada(buf.readItem(), buf.readVarLong(), buf.readVarLong(), buf.readUtf()));
        return l;
    }

    private static void escribir(FriendlyByteBuf buf, List<TerminalMenu.Entrada> l) {
        buf.writeVarInt(l.size());
        for (TerminalMenu.Entrada e : l) {
            buf.writeItem(e.st());
            buf.writeVarLong(e.n());
            buf.writeVarLong(e.orden());
            buf.writeUtf(e.donde());
        }
    }

    public TerminalDatosPacket(FriendlyByteBuf buf) {
        this.ventana = buf.readVarInt();
        this.usados = buf.readDouble();
        this.estado = buf.readFloat();
        this.ratas = buf.readBoolean();
        this.lista = leer(buf);
        this.usadosFrio = buf.readDouble();
        this.capacidad = buf.readVarLong();
        this.capFrio = buf.readVarLong();
        this.camara = buf.readByte();
        this.frio = leer(buf);
        this.aviso = buf.readUtf();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(ventana);
        buf.writeDouble(usados);
        buf.writeFloat(estado);
        buf.writeBoolean(ratas);
        escribir(buf, lista);
        buf.writeDouble(usadosFrio);
        buf.writeVarLong(capacidad);
        buf.writeVarLong(capFrio);
        buf.writeByte(camara);
        escribir(buf, frio);
        buf.writeUtf(aviso);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.imcraft.profesiones.client.almacen.AlmacenClient.datos(this));
    }
}
