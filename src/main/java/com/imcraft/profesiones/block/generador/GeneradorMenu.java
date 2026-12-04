package com.imcraft.profesiones.block.generador;

import com.imcraft.profesiones.block.ModBlocks;
import com.imcraft.profesiones.network.GeneradorInfoPacket;
import com.imcraft.profesiones.network.Network;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Ventana del generador armado (5.15.2b). Solo tiene los espacios del jugador; las casillas las dibuja la pantalla con
 * los datos de {@link #datos} y al darles clic manda {@code GeneradorAccionPacket} (con lo que traigas en el cursor).
 */
public class GeneradorMenu extends AbstractContainerMenu {

    public static final int ANCHO = 256, ALTO = 252, PANEL_X = 8, PANEL_Y = 46, PANEL_W = 240, PANEL_H = 100, INV_X = 48, INV_Y = 170, BARRA_Y = 228;
    public static final byte CASILLA = 0, COMBUSTIBLE = 1, ARRANCAR = 2, PARO = 3, RESTABLECER = 4;
    /** Índices de los datos (todos caben en un short). */
    public static final int D_NIVEL = 0, D_VIDA = 9, D_COMB = 18, D_CAP = 19, D_TIPO = 20, D_TEMP = 21, D_DADO = 22, D_POT = 23, D_PIDE = 24,
            D_FLAGS = 25, D_HORAS = 26, D_MIN = 27, D_MOTOR_LO = 28, D_MOTOR_HI = 29, TOTAL = 30;

    public final BlockPos pos;
    public final ContainerData datos;

    public GeneradorMenu(int id, Inventory pinv, BlockPos pos, ContainerData datos) {
        super(ModBlocks.GENERADOR_MENU.get(), id);
        this.pos = pos;
        this.datos = datos;
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++)
                addSlot(new Slot(pinv, c + r * 9 + 9, INV_X + c * 18, INV_Y + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(pinv, c, INV_X + c * 18, BARRA_Y));
        addDataSlots(datos);
    }

    public static GeneradorMenu client(int id, Inventory pinv, FriendlyByteBuf buf) {
        return new GeneradorMenu(id, pinv, buf.readBlockPos(), new SimpleContainerData(TOTAL));
    }

    public static void abrir(ServerPlayer p, GeneradorBlockEntity be) {
        BlockPos pos = be.getBlockPos();
        NetworkHooks.openScreen(p, new SimpleMenuProvider((id, pinv, pl) -> new GeneradorMenu(id, pinv, pos, servidor(be)),
                Component.literal("Generador armado")), buf -> buf.writeBlockPos(pos));
    }

    /** Lee en vivo del generador. */
    private static ContainerData servidor(GeneradorBlockEntity be) {
        return new ContainerData() {
            @Override
            public int get(int i) {
                if (i < D_VIDA) return be.nivel[i];
                if (i < D_COMB) return be.vida[i - D_VIDA];
                int motor = be.motorVR.isEmpty() ? -1 : BuiltInRegistries.ITEM.getId(ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation(be.motorVR)));
                return switch (i) {
                    case D_COMB -> (int) Math.round(be.combustible / 100);
                    case D_CAP -> be.capacidad() / 1000;
                    case D_TIPO -> tipo(be.tipoComb.isEmpty() ? be.combustibleMotor() : be.tipoComb) + (be.bio > be.combustible / 2 && be.bio > 0 ? 1 : 0);
                    case D_TEMP -> (int) Math.round(be.temp);
                    case D_DADO -> (int) Math.round(be.dado * 10);
                    case D_POT -> (int) Math.round(be.potencia() * 10);
                    case D_PIDE -> (int) Math.round(be.pedidoUltimo * 10);
                    case D_FLAGS -> (be.encendido ? 1 : 0) | (be.disyuntor ? 2 : 0) | (be.recalentado ? 4 : 0) | (be.auto ? 8 : 0)
                            | (be.tipoComb.isEmpty() ? 0 : 16);
                    case D_HORAS -> (int) Math.min(30000, be.segundos / 3600);
                    case D_MIN -> (int) (be.segundos / 60 % 60);
                    case D_MOTOR_LO -> motor < 0 ? -1 : motor & 0x7FFF;
                    case D_MOTOR_HI -> motor < 0 ? 0 : motor >>> 15;
                    default -> 0;
                };
            }

            @Override
            public void set(int i, int v) {}

            @Override
            public int getCount() {
                return TOTAL;
            }
        };
    }

    private static int tipo(String t) {
        return t.equals("gasolina") ? 1 : t.equals("diesel") ? 2 : 0;
    }

    // ------------------------------------------------------------------ lo que lee la pantalla

    public int nivel(Casilla c) {
        return datos.get(D_NIVEL + c.ordinal());
    }

    public int vida(Casilla c) {
        return datos.get(D_VIDA + c.ordinal());
    }

    public boolean flag(int f) {
        return (datos.get(D_FLAGS) & f) != 0;
    }

    /** Objeto que se ve en la casilla (lo último puesto) o vacío. */
    public ItemStack pieza(Casilla c) {
        int n = nivel(c);
        if (n == 0) return ItemStack.EMPTY;
        if (c == Casilla.MOTOR && n == 1) {
            int lo = datos.get(D_MOTOR_LO);
            if (lo < 0) return ItemStack.EMPTY;
            Item it = BuiltInRegistries.ITEM.byId(lo | (datos.get(D_MOTOR_HI) << 15));
            return new ItemStack(it);
        }
        Item it = ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("imcraftprof", c.piezas[n - 1]));
        return it == null ? ItemStack.EMPTY : new ItemStack(it);
    }

    // ------------------------------------------------------------------ acciones (servidor)

    public void accion(ServerPlayer p, byte tipo, int valor, boolean shift) {
        if (!(p.level().getBlockEntity(pos) instanceof GeneradorBlockEntity be) || !(p.level() instanceof ServerLevel l)) return;
        String r;
        ItemStack cursor = getCarried();
        switch (tipo) {
            case CASILLA -> {
                if (valor < 0 || valor >= Casilla.values().length) return;
                Casilla c = Casilla.values()[valor];
                if (cursor.isEmpty()) {
                    if (be.encendido) r = "Apágalo antes de meterle mano.";
                    else if (be.nivel(c) == 0) r = c.nombre + ": vacía.";
                    else {
                        ItemStack st = be.sacarPieza(c);
                        setCarried(st);
                        be.sync();
                        l.playSound(null, pos, net.minecraft.sounds.SoundEvents.IRON_TRAPDOOR_OPEN, net.minecraft.sounds.SoundSource.BLOCKS, 0.8F, 1.1F);
                        r = "Quitaste: " + st.getHoverName().getString() + ".";
                    }
                } else if (cursor.is(com.imcraft.profesiones.item.ModItems.ALAMBRE_COBRE.get())
                        || "imcraftprof:refacciones".equals(String.valueOf(ForgeRegistries.ITEMS.getKey(cursor.getItem())))) {
                    r = be.reparar(p, cursor, cursor.is(com.imcraft.profesiones.item.ModItems.ALAMBRE_COBRE.get()), c);
                } else {
                    int[] d = be.destino(cursor);
                    if (d == null || d[0] != valor) r = "Eso no va en " + c.nombre.toLowerCase() + (d != null ? " (va en " + Casilla.values()[d[0]].nombre.toLowerCase() + ")." : ".");
                    else r = be.poner(p, cursor);
                }
            }
            case COMBUSTIBLE -> {
                if (cursor.isEmpty()) r = "Toma un bidón de gasolina o una garrafa de diésel y dale clic aquí (Shift = sacar).";
                else {
                    r = GeneradorBlock.combustible(p, be, cursor, this::setCarried, shift);
                    if (r == null) r = "Eso no es combustible.";
                }
            }
            case ARRANCAR -> {
                r = be.arrancar(l, p);
                if (r == null) r = "¡Arrancó!";
            }
            case PARO -> {
                if (be.encendido) {
                    be.apagar(l, null);
                    r = "Paro de emergencia: apagado.";
                } else r = "Ya está apagado.";
            }
            case RESTABLECER -> {
                if (be.disyuntor) {
                    be.restablecer();
                    l.playSound(null, pos, net.minecraft.sounds.SoundEvents.LEVER_CLICK, net.minecraft.sounds.SoundSource.BLOCKS, 1F, 1.2F);
                    r = "Restableciste el disyuntor.";
                } else r = "El disyuntor está bien.";
            }
            default -> r = null;
        }
        broadcastChanges();
        if (r != null) Network.sendTo(p, new GeneradorInfoPacket(r));
    }

    @Override
    public ItemStack quickMoveStack(Player p, int i) {
        // Shift + clic en tu inventario: pasa entre la barra y el inventario
        Slot s = slots.get(i);
        if (!s.hasItem()) return ItemStack.EMPTY;
        ItemStack st = s.getItem(), antes = st.copy();
        if (i < 27) {
            if (!moveItemStackTo(st, 27, 36, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(st, 0, 27, false)) return ItemStack.EMPTY;
        if (st.isEmpty()) s.set(ItemStack.EMPTY);
        else s.setChanged();
        return antes;
    }

    @Override
    public boolean stillValid(Player p) {
        return p.level().getBlockEntity(pos) instanceof GeneradorBlockEntity && p.distanceToSqr(pos.getCenter()) < 64;
    }
}
