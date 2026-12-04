package com.imcraft.profesiones.mochila;

import com.imcraft.profesiones.data.Mochilas;
import com.imcraft.profesiones.data.Mochilas.Esp;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;

/**
 * Ventana de una mochila: sus espacios (los especiales en su propia fila) y el inventario del jugador.
 * La mochila puede estar en la mano, en la espalda (Curios) o en el piso (bloque).
 */
public class MochilaMenu extends AbstractContainerMenu {

    public static final byte MANO = 0, OTRA_MANO = 1, ESPALDA = 2, PISO = 3;

    public final byte fuente;
    @Nullable public final BlockPos pos;
    public final MochilaInventario inv;
    public final int[][] xy;
    public final int filas;
    private final ItemStack mochila;
    private final Player jugador;
    private final int bloqueada;

    /** Servidor. */
    private MochilaMenu(int id, Inventory pinv, byte fuente, @Nullable BlockPos pos, ItemStack mochila, MochilaInventario inv) {
        super(MochilaRegistro.MENU.get(), id);
        this.fuente = fuente;
        this.pos = pos;
        this.mochila = mochila;
        this.inv = inv;
        this.jugador = pinv.player;
        this.xy = posiciones(inv.layout());
        this.filas = filas(inv.layout());
        this.bloqueada = fuente == MANO ? pinv.selected : -1;
        armar(pinv);
    }

    /** Cliente. */
    public static MochilaMenu client(int id, Inventory pinv, FriendlyByteBuf buf) {
        byte fuente = buf.readByte();
        BlockPos pos = fuente == PISO ? buf.readBlockPos() : null;
        int n = buf.readVarInt();
        Mochilas.Espacio[] layout = new Mochilas.Espacio[n];
        for (int i = 0; i < n; i++) layout[i] = new Mochilas.Espacio(Esp.values()[buf.readByte()], buf.readUtf(40));
        return new MochilaMenu(id, pinv, fuente, pos, ItemStack.EMPTY, new MochilaInventario(null, layout, null));
    }

    // ------------------------------------------------------------------ acomodo

    /** Filas de 9; cada grupo de espacios (base, especiales, cada mejora) empieza en su propia fila. */
    public static int[][] posiciones(Mochilas.Espacio[] layout) {
        int[][] out = new int[layout.length][2];
        int fila = 0, col = 0;
        for (int i = 0; i < layout.length; i++) {
            if (i > 0 && (!layout[i].grupo().equals(layout[i - 1].grupo()) || col == 9)) {
                fila++;
                col = 0;
            }
            out[i][0] = 8 + col * 18;
            out[i][1] = 18 + fila * 18;
            col++;
        }
        return out;
    }

    public static int filas(Mochilas.Espacio[] layout) {
        int[][] p = posiciones(layout);
        return layout.length == 0 ? 1 : (p[layout.length - 1][1] - 18) / 18 + 1;
    }

    private void armar(Inventory pinv) {
        for (int i = 0; i < inv.getSlots(); i++) {
            final int k = i;
            addSlot(new SlotItemHandler(inv, i, xy[i][0], xy[i][1]) {
                @Override
                public void setChanged() {
                    super.setChanged();
                    if (!mochila.isEmpty()) inv.guardar();
                }
            });
        }
        int y0 = 18 + filas * 18 + 13;
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++)
                addSlot(new Slot(pinv, c + r * 9 + 9, 8 + c * 18, y0 + r * 18));
        for (int c = 0; c < 9; c++) {
            if (c == bloqueada) addSlot(new Slot(pinv, c, 8 + c * 18, y0 + 58) {
                @Override
                public boolean mayPickup(Player p) {
                    return false;
                }

                @Override
                public boolean mayPlace(ItemStack st) {
                    return false;
                }
            });
            else addSlot(new Slot(pinv, c, 8 + c * 18, y0 + 58));
        }
    }

    // ------------------------------------------------------------------ abrir

    /** Abre la mochila de la mano, de la espalda o del piso (servidor). */
    public static void abrir(ServerPlayer p, byte fuente, @Nullable BlockPos pos) {
        ItemStack st;
        Runnable alCambiar = null;
        if (fuente == MANO) st = p.getItemInHand(InteractionHand.MAIN_HAND);
        else if (fuente == OTRA_MANO) st = p.getItemInHand(InteractionHand.OFF_HAND);
        else if (fuente == ESPALDA) st = MochilaItem.puesta(p);
        else {
            if (pos == null || !(p.level().getBlockEntity(pos) instanceof MochilaBlockEntity be)) return;
            st = be.mochila();
            alCambiar = be::cambio;
        }
        if (!(st.getItem() instanceof MochilaItem)) {
            if (fuente == ESPALDA) p.displayClientMessage(Component.literal("No traes mochila puesta.").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        // 5.13.4: el doble fondo no se ve en una mochila tirada que no es tuya
        java.util.UUID dueno = MochilaItem.dueno(st);
        boolean ocultos = fuente != PISO || dueno == null || dueno.equals(p.getUUID());
        if (fuente == PISO && !MochilaItem.puedeSacar(st, p.getUUID())) {
            p.displayClientMessage(Component.literal("Tiene candado: rómpelo con una cizalla o una palanca.").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        MochilaInventario inv = new MochilaInventario(st, MochilaItem.layout(st, ocultos), alCambiar).quien(p.getUUID());
        final ItemStack mochila = st;
        NetworkHooks.openScreen(p, new SimpleMenuProvider((id, pinv, pl) -> new MochilaMenu(id, pinv, fuente, pos, mochila, inv),
                st.getHoverName()), buf -> {
            buf.writeByte(fuente);
            if (fuente == PISO) buf.writeBlockPos(pos);
            buf.writeVarInt(inv.getSlots());
            for (Mochilas.Espacio e : inv.layout()) {
                buf.writeByte(e.tipo().ordinal());
                buf.writeUtf(e.clave(), 40);
            }
        });
        p.level().playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 0.6f, 1.2f);
    }

    // ------------------------------------------------------------------ menú

    /** ¿Esta ventana es de esta mochila (la misma pila)? */
    public boolean es(ItemStack st) {
        return !mochila.isEmpty() && mochila == st;
    }

    @Override
    public boolean stillValid(Player p) {
        if (p.level().isClientSide) return true;
        return switch (fuente) {
            case MANO -> p.getItemInHand(InteractionHand.MAIN_HAND) == mochila;
            case OTRA_MANO -> p.getItemInHand(InteractionHand.OFF_HAND) == mochila;
            case ESPALDA -> MochilaItem.puesta(p) == mochila;
            default -> pos != null && p.level().getBlockEntity(pos) instanceof MochilaBlockEntity be && be.mochila() == mochila
                    && p.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64;
        };
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player p) {
        // No se vale cambiar la mochila abierta con las teclas de número
        if (type == ClickType.SWAP && ((fuente == MANO && button == bloqueada) || (fuente == OTRA_MANO && button == 40))) return;
        super.clicked(slot, button, type, p);
    }

    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        Slot s = slots.get(index);
        if (!s.hasItem()) return ItemStack.EMPTY;
        ItemStack st = s.getItem();
        ItemStack copia = st.copy();
        int n = inv.getSlots();
        if (index < n) {
            if (!moveItemStackTo(st, n, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            // primero a los espacios especiales que le tocan, luego a los normales
            boolean movido = false;
            for (int i = 0; i < n && !st.isEmpty(); i++)
                if (inv.tipo(i) != Esp.NORMAL && inv.isItemValid(i, st)) movido |= moveItemStackTo(st, i, i + 1, false);
            if (!st.isEmpty()) movido |= moveItemStackTo(st, 0, n, false);
            if (!movido) return ItemStack.EMPTY;
        }
        if (st.isEmpty()) s.set(ItemStack.EMPTY);
        else s.setChanged();
        return copia;
    }

    @Override
    public void removed(Player p) {
        super.removed(p);
        if (!p.level().isClientSide && !mochila.isEmpty()) inv.guardar();
    }
}
