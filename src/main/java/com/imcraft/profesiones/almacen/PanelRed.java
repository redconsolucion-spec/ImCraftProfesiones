package com.imcraft.profesiones.almacen;

import com.imcraft.profesiones.network.Network;
import com.imcraft.profesiones.network.RedPanelPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 5.17: el panel de la red al lado de una mesa (o de la fragua, 5.18) pegada a un tubo. Lado del servidor: manda la
 * lista cuando cambia y hace lo que pide el jugador (sacar al inventario, a la cuadrícula/fragua, o meter lo de la mano).
 */
public final class PanelRed {

    /** Lo implementan las ventanas que tienen el panel. */
    public interface ConRed {
        PanelRed panelRed();

        /** Pone lo sacado en la cuadrícula (mesa) o en los espacios de la fragua; lo que sobra se queda en {@code st}. */
        void aDestino(ItemStack st);

        int ventana();
    }

    public static final byte AL_INVENTARIO = 0, A_DESTINO = 1, METER = 2;

    private final BlockPos pos;
    private long enviada = Long.MIN_VALUE, ultimo, revisado = Long.MIN_VALUE;
    private boolean conectado;

    public PanelRed(BlockPos pos) {
        this.pos = pos;
    }

    @Nullable
    public RedTubos.Red red(ServerLevel l) {
        return conectado ? RedTubos.de(l, pos) : null;
    }

    public boolean conectado() {
        return conectado;
    }

    /** Lo llama la ventana en cada broadcastChanges. */
    public void tick(ServerPlayer p, int ventana) {
        ServerLevel l = p.serverLevel();
        long t = l.getGameTime();
        if (t - revisado >= 20) {
            revisado = t;
            conectado = RedTubos.conectado(l, pos);
        }
        if (!conectado) {
            if (enviada != -1) {
                enviada = -1;
                Network.sendTo(p, new RedPanelPacket(ventana, false, "", List.of()));
            }
            return;
        }
        RedTubos.Red r = RedTubos.de(l, pos);
        String av = !r.puede(p) ? "Red de otra persona" : !r.conFuerza() ? "Sin presión" : !r.alAlcance(pos) ? "Fuera del alcance" : "";
        long v = r.version(l) * 31 + av.hashCode();
        if (v == enviada || (enviada != Long.MIN_VALUE && enviada != -1 && t - ultimo < 4)) return;
        enviada = v;
        ultimo = t;
        boolean ok = av.isEmpty();
        Network.sendTo(p, new RedPanelPacket(ventana, true, av, ok ? RedTubos.lista(l, r, false) : List.of()));
    }

    private boolean listo(ServerPlayer p, RedTubos.Red r) {
        if (r.puede(p) && r.conFuerza() && r.alAlcance(pos)) return true;
        p.displayClientMessage(Component.literal(!r.puede(p) ? "Esta red es de otra persona." : "Sin presión en la red.")
                .withStyle(ChatFormatting.RED), true);
        return false;
    }

    /** Lo que pidió el jugador desde el panel. */
    public void accion(ServerPlayer p, ConRed menu, ItemStack cual, byte modo, ItemStack mano, java.util.function.Consumer<ItemStack> ponerMano) {
        ServerLevel l = p.serverLevel();
        RedTubos.Red r = red(l);
        if (r == null || !listo(p, r)) return;
        if (modo == METER) {
            if (mano.isEmpty()) return;
            RedTubos.Metido m = RedTubos.meter(l, r, mano, mano.getCount(), null);
            if (m.n() > 0) {
                if (m.a() != null) RedTubos.viaje(l, r, pos, m.a(), mano);
                mano.shrink((int) m.n());
                ponerMano.accept(mano.isEmpty() ? ItemStack.EMPTY : mano);
            }
            if (!m.aviso().isEmpty()) p.displayClientMessage(Component.literal(m.aviso()).withStyle(ChatFormatting.GOLD), true);
            enviada = Long.MIN_VALUE;
            return;
        }
        if (cual.isEmpty()) return;
        RedTubos.Sacado s = RedTubos.sacar(l, r, cual, cual.getMaxStackSize(), false);
        ItemStack st = s.st();
        if (st.isEmpty()) return;
        if (s.de() != null) RedTubos.viaje(l, r, s.de(), pos, st);
        if (modo == A_DESTINO) menu.aDestino(st);
        if (!st.isEmpty()) p.getInventory().add(st);
        if (!st.isEmpty()) {   // no cupo: regresa a la red
            RedTubos.meter(l, r, st, st.getCount(), null);
            p.displayClientMessage(Component.literal("Tu inventario está lleno.").withStyle(ChatFormatting.GRAY), true);
        }
        enviada = Long.MIN_VALUE;
    }

    /** Devuelve a la red lo que se pueda de {@code st} (al cerrar la mesa: lo de la cuadrícula). */
    public void devolver(ServerPlayer p, ItemStack st) {
        ServerLevel l = p.serverLevel();
        conectado = RedTubos.conectado(l, pos);
        RedTubos.Red r = red(l);
        if (r == null || st.isEmpty() || !r.puede(p) || !r.conFuerza() || !r.alAlcance(pos)) return;
        RedTubos.Metido m = RedTubos.meter(l, r, st, st.getCount(), null);
        if (m.n() > 0) {
            if (m.a() != null) RedTubos.viaje(l, r, pos, m.a(), st);
            st.shrink((int) m.n());
        }
    }
}
