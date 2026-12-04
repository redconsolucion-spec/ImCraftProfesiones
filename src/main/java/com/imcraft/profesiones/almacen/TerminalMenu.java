package com.imcraft.profesiones.almacen;

import com.imcraft.profesiones.network.Network;
import com.imcraft.profesiones.network.TerminalDatosPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkHooks;

import java.util.ArrayList;
import java.util.List;

/**
 * Ventana de la terminal de acceso directo (5.14.0). Solo tiene los espacios del jugador: lo del contenedor lo manda el
 * servidor como lista ({@link TerminalDatosPacket}) y la pantalla pide sacar o meter con {@code TerminalAccionPacket}.
 */
public class TerminalMenu extends AbstractContainerMenu {

    /** Acomodo de la ventana (también lo usa la pantalla). */
    public static final int ANCHO = 186, ALTO = 250, REJ_X = 8, REJ_Y = 64, COLS = 9, FILAS = 5, INV_Y = 168, BARRA_Y = 226;
    public static final byte SACAR = 0, METER_MANO = 1;
    public static final byte PILA = 0, MEDIA = 1, AL_INVENTARIO = 2, UNO = 3;

    public final BlockPos pos, terminal;
    public final AlmacenRegistro.Tamano tamano;
    private final Player jugador;
    private int enviada = Integer.MIN_VALUE;
    private long ultimoEnvio;

    // ------------------------------------------------------------------ lo que ve el cliente
    public record Entrada(ItemStack st, long n, long orden) {}

    public List<Entrada> lista = new ArrayList<>();
    public double usados;
    public float estado = 100;
    public int cambios;

    public TerminalMenu(int id, Inventory pinv, BlockPos pos, BlockPos terminal, AlmacenRegistro.Tamano tamano) {
        super(AlmacenRegistro.MENU.get(), id);
        this.pos = pos;
        this.terminal = terminal;
        this.tamano = tamano;
        this.jugador = pinv.player;
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++)
                addSlot(new Slot(pinv, c + r * 9 + 9, REJ_X + c * 18, INV_Y + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(pinv, c, REJ_X + c * 18, BARRA_Y));
    }

    public static TerminalMenu client(int id, Inventory pinv, FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos(), term = buf.readBlockPos();
        return new TerminalMenu(id, pinv, pos, term, AlmacenRegistro.Tamano.values()[buf.readByte()]);
    }

    public static void abrir(ServerPlayer p, BlockPos pos, BlockPos terminal) {
        if (!(p.level().getBlockEntity(pos) instanceof AlmacenBlockEntity be)) return;
        AlmacenRegistro.Tamano t = be.tamano();
        NetworkHooks.openScreen(p, new SimpleMenuProvider((id, pinv, pl) -> new TerminalMenu(id, pinv, pos, terminal, t),
                Component.literal(t.nombre)), buf -> {
            buf.writeBlockPos(pos);
            buf.writeBlockPos(terminal);
            buf.writeByte(t.ordinal());
        });
    }

    private AlmacenBlockEntity be() {
        return jugador.level().getBlockEntity(pos) instanceof AlmacenBlockEntity be ? be : null;
    }

    @Override
    public boolean stillValid(Player p) {
        if (p.level().isClientSide) return true;
        return be() != null && be().puede(p) && !be().atorado() && p.level().getBlockState(terminal).getBlock() instanceof TerminalBlock
                && p.distanceToSqr(terminal.getX() + 0.5, terminal.getY() + 0.5, terminal.getZ() + 0.5) <= 64;
    }

    /** Cada tick: si cambió el contenedor, manda la lista (a lo más cada 4 ticks). */
    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (!(jugador instanceof ServerPlayer sp)) return;
        AlmacenBlockEntity be = be();
        if (be == null || be.version() == enviada) return;
        long t = sp.level().getGameTime();
        if (enviada != Integer.MIN_VALUE && t - ultimoEnvio < 4) return;
        enviada = be.version();
        ultimoEnvio = t;
        Network.sendTo(sp, TerminalDatosPacket.de(containerId, be));
    }

    // ------------------------------------------------------------------ acciones (servidor)

    public void accion(ServerPlayer p, byte tipo, ItemStack cual, byte modo) {
        AlmacenBlockEntity be = be();
        if (be == null) return;
        ItemStack mano = getCarried();
        if (tipo == METER_MANO || (tipo == SACAR && !mano.isEmpty() && !ItemStack.isSameItemSameTags(mano, cual))) {
            if (mano.isEmpty()) return;
            int quiero = modo == MEDIA || modo == UNO ? 1 : mano.getCount();
            long k = be.meter(mano, quiero, false);
            if (k > 0) mano.shrink((int) k);
            else p.displayClientMessage(Component.literal("Ya no cabe en el contenedor.").withStyle(net.minecraft.ChatFormatting.RED), true);
            setCarried(mano.isEmpty() ? ItemStack.EMPTY : mano);
            broadcastChanges();
            return;
        }
        if (tipo != SACAR || cual.isEmpty()) return;
        long hay = be.cuantos(cual);
        if (hay <= 0) return;
        int max = cual.getMaxStackSize();
        if (modo == AL_INVENTARIO) {
            ItemStack sacado = be.sacar(cual, Math.min(max, hay), false);
            if (sacado.isEmpty()) return;
            int antes = sacado.getCount();
            p.getInventory().add(sacado);
            if (!sacado.isEmpty()) be.meter(sacado, sacado.getCount(), false);   // lo que no cupo regresa
            if (sacado.getCount() == antes)
                p.displayClientMessage(Component.literal("Tu inventario está lleno.").withStyle(net.minecraft.ChatFormatting.GRAY), true);
            broadcastChanges();
            return;
        }
        int ya = mano.isEmpty() ? 0 : mano.getCount();
        int quiero = switch (modo) {
            case MEDIA -> (int) Math.max(1, (Math.min(max, hay) + 1) / 2);
            case UNO -> 1;
            default -> max;
        };
        quiero = Math.min(quiero, max - ya);
        if (quiero <= 0) return;
        ItemStack sacado = be.sacar(cual, quiero, false);
        if (sacado.isEmpty()) return;
        if (mano.isEmpty()) setCarried(sacado);
        else mano.grow(sacado.getCount());
        broadcastChanges();
    }

    /** Shift + clic en tu inventario: lo mete al contenedor. */
    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        if (p.level().isClientSide) return ItemStack.EMPTY;
        Slot s = slots.get(index);
        if (!s.hasItem()) return ItemStack.EMPTY;
        AlmacenBlockEntity be = be();
        if (be == null) return ItemStack.EMPTY;
        ItemStack st = s.getItem();
        long k = be.meter(st, st.getCount(), false);
        if (k <= 0) {
            p.displayClientMessage(Component.literal("Ya no cabe en el contenedor.").withStyle(net.minecraft.ChatFormatting.RED), true);
            return ItemStack.EMPTY;
        }
        st.shrink((int) k);
        s.set(st.isEmpty() ? ItemStack.EMPTY : st);
        s.setChanged();
        return ItemStack.EMPTY;
    }

    /** Cliente: llegó la lista. */
    public void recibir(List<Entrada> l, double usados, float estado) {
        this.lista = l;
        this.usados = usados;
        this.estado = estado;
        this.cambios++;
    }
}
