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
    public static final byte SACAR = 0, METER_MANO = 1, SECCION = 2;
    public static final byte PILA = 0, MEDIA = 1, AL_INVENTARIO = 2, UNO = 3;

    public final BlockPos pos, terminal;
    public final AlmacenRegistro.Tamano tamano;
    private final Player jugador;
    private int enviada = Integer.MIN_VALUE;
    private long ultimoEnvio;
    /** 5.14.4 (servidor): la rata se asoma en la lista, de burla; se va al querer sacarla. */
    private boolean burla, reenviar;
    /** 5.14.5 (servidor): la pestaña abierta es la del congelador. */
    private boolean enFrio;

    // ------------------------------------------------------------------ lo que ve el cliente
    /** 5.16.1: {@code donde} = en qué contenedores está (terminal de red), una línea por contenedor. */
    public record Entrada(ItemStack st, long n, long orden, String donde) {
        public Entrada(ItemStack st, long n, long orden) {
            this(st, n, orden, "");
        }
    }

    public List<Entrada> lista = new ArrayList<>();
    public double usados;
    public float estado = 100;
    public boolean ratas;
    // 5.14.5: apartado del congelador y estado de la cámara (0 sin cámara, 1 encendida, 2 sin luz)
    public List<Entrada> listaFrio = new ArrayList<>();
    public double usadosFrio;
    public long capacidad, capFrio;
    public byte camara;
    public int cambios;
    /** 5.16.1: aviso de la red (sin presión, congelador lleno…), arriba de la rejilla. */
    public String aviso = "";

    public TerminalMenu(int id, Inventory pinv, BlockPos pos, BlockPos terminal, AlmacenRegistro.Tamano tamano) {
        this(AlmacenRegistro.MENU.get(), id, pinv, pos, terminal, tamano);
    }

    /** 5.16.1: también para la terminal de red ({@link RedMenu}). */
    protected TerminalMenu(net.minecraft.world.inventory.MenuType<?> tipo, int id, Inventory pinv, BlockPos pos, BlockPos terminal, AlmacenRegistro.Tamano tamano) {
        super(tipo, id);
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
        if (be == null) return;
        long t = sp.level().getGameTime();
        // 5.14.4: con ratas adentro, a veces se asoma una en la lista (al abrir o cada ~10 s)
        if (be.ratas() > 0 && !burla && (enviada == Integer.MIN_VALUE ? sp.getRandom().nextDouble() < 0.35
                : t % 200 == 0 && sp.getRandom().nextDouble() < 0.12)) {
            burla = true;
            reenviar = true;
        }
        if (burla && be.ratas() <= 0) {
            burla = false;
            reenviar = true;
        }
        if (be.version() == enviada && !reenviar) return;
        if (enviada != Integer.MIN_VALUE && t - ultimoEnvio < 4) return;
        enviada = be.version();
        ultimoEnvio = t;
        reenviar = false;
        Network.sendTo(sp, TerminalDatosPacket.de(containerId, be, burla));
    }

    // ------------------------------------------------------------------ acciones (servidor)

    public void accion(ServerPlayer p, byte tipo, ItemStack cual, byte modo) {
        AlmacenBlockEntity be = be();
        if (be == null) return;
        if (tipo == SECCION) {   // 5.14.5: cambió de pestaña
            enFrio = modo == 1 && be.congelador();
            return;
        }
        if (enFrio && !be.congelador()) enFrio = false;
        boolean f = enFrio;
        if (cual.is(AlmacenRegistro.RATA.get())) {   // 5.14.4: la rata de burla se escapa (y a veces muerde)
            if (burla) {
                burla = false;
                reenviar = true;
                Ratas.chillido(p.level(), pos, true);
                p.displayClientMessage(net.minecraft.network.chat.Component.literal("¡La rata se escapó al fondo!")
                        .withStyle(net.minecraft.ChatFormatting.GOLD), true);
                Ratas.morder(p, 0.25);
                broadcastChanges();
            }
            return;
        }
        ItemStack mano = getCarried();
        if (tipo == SACAR && be.ratas() > 0) Ratas.morder(p, 0.03);   // meter la mano con ratas adentro
        if (tipo == SACAR && cual.is(AlmacenRegistro.RATA_MUERTA.get())) Ratas.agarrarMuerta(p);
        if (tipo == METER_MANO || (tipo == SACAR && !mano.isEmpty() && !ItemStack.isSameItemSameTags(mano, cual))) {
            if (mano.isEmpty()) return;
            int quiero = modo == MEDIA || modo == UNO ? 1 : mano.getCount();
            long k = be.meter(f, mano, quiero, false);
            if (k > 0) mano.shrink((int) k);
            else p.displayClientMessage(Component.literal(f ? "Ya no cabe en el congelador." : "Ya no cabe en el contenedor.").withStyle(net.minecraft.ChatFormatting.RED), true);
            setCarried(mano.isEmpty() ? ItemStack.EMPTY : mano);
            broadcastChanges();
            return;
        }
        if (tipo != SACAR || cual.isEmpty()) return;
        long hay = be.cuantos(f, cual);
        if (hay <= 0) return;
        int max = cual.getMaxStackSize();
        if (modo == AL_INVENTARIO) {
            ItemStack sacado = be.sacar(f, cual, Math.min(max, hay), false);
            if (sacado.isEmpty()) return;
            int antes = sacado.getCount();
            p.getInventory().add(sacado);
            if (!sacado.isEmpty()) be.meter(f, sacado, sacado.getCount(), false);   // lo que no cupo regresa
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
        ItemStack sacado = be.sacar(f, cual, quiero, false);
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
        boolean f = enFrio && be.congelador();
        long k = be.meter(f, st, st.getCount(), false);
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
    public void recibir(TerminalDatosPacket d) {
        this.lista = d.lista;
        this.usados = d.usados;
        this.estado = d.estado;
        this.ratas = d.ratas;
        this.listaFrio = d.frio;
        this.usadosFrio = d.usadosFrio;
        this.capacidad = d.capacidad;
        this.capFrio = d.capFrio;
        this.camara = d.camara;
        this.aviso = d.aviso;
        this.cambios++;
    }
}
