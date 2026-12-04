package com.imcraft.profesiones.almacen;

import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.network.Network;
import com.imcraft.profesiones.network.TerminalDatosPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * 5.16.1: ventana de la terminal de red (y de la terminal de mano, 5.18): la misma de la terminal de acceso directo,
 * pero con todo lo de los contenedores al alcance de la red. Al pasar el ratón dice en qué contenedores está. Sacar
 * tarda según los tubos hasta el contenedor (más con solo el fuelle); meter usa el reparto automático (con luz).
 */
public class RedMenu extends TerminalMenu {

    private final boolean mano;
    private final Player quien;
    private long enviada = Long.MIN_VALUE, ultimoEnvio;
    private boolean enFrio;
    private String avisoTemp = "";
    private long avisoHasta;

    private record Pendiente(long cuando, ItemStack st, boolean cursor) {}

    private final List<Pendiente> pendientes = new ArrayList<>();

    public RedMenu(int id, Inventory pinv, BlockPos terminal, boolean mano) {
        super(AlmacenRegistro.RED_MENU.get(), id, pinv, terminal, terminal, AlmacenRegistro.Tamano.INDUSTRIAL);
        this.mano = mano;
        this.quien = pinv.player;
    }

    public static RedMenu client(int id, Inventory pinv, FriendlyByteBuf buf) {
        return new RedMenu(id, pinv, buf.readBlockPos(), buf.readBoolean());
    }

    /** Abre la red de la terminal en {@code terminal} (con la terminal de mano si {@code mano}). */
    public static void abrir(ServerPlayer p, BlockPos terminal, boolean mano) {
        RedTubos.Red r = RedTubos.de(p.serverLevel(), terminal);
        if (!r.puede(p)) {
            p.displayClientMessage(Component.literal("Esta red es de otra persona.").withStyle(ChatFormatting.RED), true);
            return;
        }
        for (AlmacenBlockEntity be : r.utiles(p.level())) be.revisar();
        NetworkHooks.openScreen(p, new SimpleMenuProvider((id, pinv, pl) -> new RedMenu(id, pinv, terminal, mano),
                Component.literal(mano ? "Terminal de mano" : "Terminal de red")), buf -> {
            buf.writeBlockPos(terminal);
            buf.writeBoolean(mano);
        });
    }

    @Nullable
    private RedTubos.Red red() {
        return quien.level() instanceof ServerLevel sl ? RedTubos.de(sl, pos) : null;
    }

    @Override
    public boolean stillValid(Player p) {
        if (p.level().isClientSide) return true;
        if (!(p.level().getBlockState(pos).getBlock() instanceof TerminalRedBlock)) return false;
        if (mano) {
            boolean trae = p.getMainHandItem().getItem() instanceof TerminalManoItem || p.getOffhandItem().getItem() instanceof TerminalManoItem;
            int d = KitConfig.settings().terminal_mano_distancia;
            return trae && p.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= (double) d * d;
        }
        return p.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64;
    }

    private String aviso(RedTubos.Red r, long t) {
        if (t < avisoHasta && !avisoTemp.isEmpty()) return avisoTemp;
        if (!r.puede(quien)) return "Esta red es de otra persona.";
        if (r.motores.isEmpty()) return "La red no tiene compresor ni fuelle.";
        if (!r.conFuerza()) return "Sin presión: prende el compresor o pedalea el fuelle.";
        if (!r.luz) return "Solo el fuelle: despacio y sin reparto.";
        return "";
    }

    private void avisar(ServerPlayer p, String s) {
        if (s.isEmpty()) return;
        avisoTemp = s;
        avisoHasta = p.level().getGameTime() + 60;
        p.displayClientMessage(Component.literal(s).withStyle(ChatFormatting.GOLD), true);
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (!(quien instanceof ServerPlayer sp)) return;
        RedTubos.Red r = red();
        if (r == null) return;
        long t = sp.level().getGameTime();
        entregar(sp, t, false);
        String av = aviso(r, t);
        long v = r.version(sp.level()) * 31 + av.hashCode();
        if (v == enviada) return;
        if (enviada != Long.MIN_VALUE && t - ultimoEnvio < 4) return;
        enviada = v;
        ultimoEnvio = t;
        Network.sendTo(sp, TerminalDatosPacket.deRed(containerId, sp.level(), r, av));
    }

    /** Lo que ya llegó por los tubos: a la mano (si se pidió así y cabe), al inventario o al piso. */
    private void entregar(ServerPlayer p, long t, boolean todo) {
        for (Iterator<Pendiente> it = pendientes.iterator(); it.hasNext(); ) {
            Pendiente x = it.next();
            if (!todo && x.cuando > t) continue;
            it.remove();
            ItemStack st = x.st;
            ItemStack m = getCarried();
            if (x.cursor && !todo) {
                if (m.isEmpty()) {
                    setCarried(st);
                    continue;
                }
                if (ItemStack.isSameItemSameTags(m, st) && m.getCount() < m.getMaxStackSize()) {
                    int k = Math.min(st.getCount(), m.getMaxStackSize() - m.getCount());
                    m.grow(k);
                    st.shrink(k);
                }
            }
            if (!st.isEmpty()) p.getInventory().add(st);
            if (!st.isEmpty()) p.drop(st, false);
            p.level().playSound(null, pos, net.minecraft.sounds.SoundEvents.ITEM_PICKUP, net.minecraft.sounds.SoundSource.BLOCKS, 0.3F, 0.7F);
        }
    }

    @Override
    public void removed(Player p) {
        if (p instanceof ServerPlayer sp) entregar(sp, Long.MAX_VALUE, true);
        super.removed(p);
    }

    // ------------------------------------------------------------------ acciones (servidor)

    @Override
    public void accion(ServerPlayer p, byte tipo, ItemStack cual, byte modo) {
        RedTubos.Red r = red();
        if (r == null) return;
        if (tipo == SECCION) {
            enFrio = modo == 1;
            return;
        }
        if (!r.puede(p)) return;
        if (!r.conFuerza()) {
            avisar(p, "Sin presión: la red no mueve nada.");
            return;
        }
        if (cual.is(AlmacenRegistro.RATA.get())) return;
        ServerLevel sl = p.serverLevel();
        ItemStack m = getCarried();
        if (tipo == METER_MANO || (tipo == SACAR && !m.isEmpty() && !ItemStack.isSameItemSameTags(m, cual))) {
            if (m.isEmpty()) return;
            int quiero = modo == MEDIA || modo == UNO ? 1 : m.getCount();
            RedTubos.Metido k = RedTubos.meter(sl, r, m, quiero, enFrio ? Boolean.TRUE : null);
            if (k.n() > 0) {
                if (k.a() != null) RedTubos.viaje(sl, r, pos, k.a(), m);
                m.shrink((int) k.n());
            }
            avisar(p, k.aviso());
            setCarried(m.isEmpty() ? ItemStack.EMPTY : m);
            enviada = Long.MIN_VALUE;
            return;
        }
        if (tipo != SACAR || cual.isEmpty()) return;
        long hay = RedTubos.cuantos(sl, r, cual, enFrio);
        if (hay <= 0) return;
        int max = cual.getMaxStackSize();
        int quiero = switch (modo) {
            case MEDIA -> (int) Math.max(1, (Math.min(max, hay) + 1) / 2);
            case UNO -> 1;
            default -> max;
        };
        RedTubos.Sacado s = RedTubos.sacar(sl, r, cual, quiero, enFrio);
        if (s.st().isEmpty()) return;
        int ticks = s.de() != null ? RedTubos.viaje(sl, r, s.de(), pos, s.st()) : 4;
        pendientes.add(new Pendiente(sl.getGameTime() + ticks, s.st(), modo != AL_INVENTARIO));
        if (ticks > 30) p.displayClientMessage(Component.literal("Viene por los tubos… (" + Math.round(ticks / 20.0) + " s)")
                .withStyle(ChatFormatting.GRAY), true);
        enviada = Long.MIN_VALUE;
    }

    /** Shift + clic en tu inventario: a la red (con reparto). */
    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        if (!(p instanceof ServerPlayer sp)) return ItemStack.EMPTY;
        Slot s = slots.get(index);
        if (!s.hasItem()) return ItemStack.EMPTY;
        RedTubos.Red r = red();
        if (r == null || !r.puede(p)) return ItemStack.EMPTY;
        if (!r.conFuerza()) {
            avisar(sp, "Sin presión: la red no mueve nada.");
            return ItemStack.EMPTY;
        }
        ItemStack st = s.getItem();
        RedTubos.Metido k = RedTubos.meter(sp.serverLevel(), r, st, st.getCount(), enFrio ? Boolean.TRUE : null);
        avisar(sp, k.aviso());
        if (k.n() <= 0) return ItemStack.EMPTY;
        if (k.a() != null) RedTubos.viaje(sp.serverLevel(), r, pos, k.a(), st);
        st.shrink((int) k.n());
        s.set(st.isEmpty() ? ItemStack.EMPTY : st);
        s.setChanged();
        enviada = Long.MIN_VALUE;
        return ItemStack.EMPTY;
    }
}
