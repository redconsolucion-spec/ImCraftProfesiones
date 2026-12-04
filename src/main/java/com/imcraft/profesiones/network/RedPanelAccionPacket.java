package com.imcraft.profesiones.network;

import com.imcraft.profesiones.almacen.PanelRed;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** 5.17: cliente -> servidor: sacar de la red (al inventario o a la cuadrícula/fragua) o meter lo de la mano, desde el panel. */
public final class RedPanelAccionPacket {

    private final int ventana;
    private final ItemStack cual;
    private final byte modo;

    public RedPanelAccionPacket(int ventana, ItemStack cual, byte modo) {
        this.ventana = ventana;
        this.cual = cual;
        this.modo = modo;
    }

    public RedPanelAccionPacket(FriendlyByteBuf buf) {
        ventana = buf.readVarInt();
        cual = buf.readItem();
        modo = buf.readByte();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(ventana);
        buf.writeItem(cual);
        buf.writeByte(modo);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer p = ctx.get().getSender();
        if (p == null || !(p.containerMenu instanceof PanelRed.ConRed m) || p.containerMenu.containerId != ventana || !p.containerMenu.stillValid(p)) return;
        var menu = p.containerMenu;
        m.panelRed().accion(p, m, cual, modo, menu.getCarried(), menu::setCarried);
    }
}
