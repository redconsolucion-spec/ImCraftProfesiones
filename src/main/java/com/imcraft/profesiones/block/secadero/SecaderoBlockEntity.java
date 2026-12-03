package com.imcraft.profesiones.block.secadero;

import com.imcraft.profesiones.block.ModBlocks;
import com.imcraft.profesiones.config.KitConfig;
import com.imcraft.profesiones.server.Comida;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** 4 lugares; cada uno avanza con sol directo (de día, sin lluvia y viendo el cielo); la lluvia lo atrasa. */
public class SecaderoBlockEntity extends BlockEntity {

    public static final int LUGARES = 4, POR_LUGAR = 8;
    private final NonNullList<ItemStack> items = NonNullList.withSize(LUGARES, ItemStack.EMPTY);
    private final int[] progreso = new int[LUGARES];

    public SecaderoBlockEntity(BlockPos pos, BlockState st) {
        super(ModBlocks.SECADERO_BE.get(), pos, st);
    }

    public NonNullList<ItemStack> items() {
        return items;
    }

    void usar(Player p) {
        if (!(level instanceof ServerLevel sl)) return;
        ItemStack mano = p.getMainHandItem();
        if (mano.isEmpty()) {
            boolean algo = false;
            for (int i = 0; i < LUGARES; i++) {
                if (items.get(i).isEmpty()) continue;
                ItemStack x = items.get(i);
                if (!p.getInventory().add(x)) p.drop(x, false);
                items.set(i, ItemStack.EMPTY);
                progreso[i] = 0;
                algo = true;
            }
            if (algo) cambio();
            return;
        }
        if (!Comida.secable(sl, mano)) {
            p.displayClientMessage(Component.literal(Comida.seca(mano) ? "Eso ya está seco." : "Eso no se pone a secar.")
                    .withStyle(ChatFormatting.GRAY), true);
            return;
        }
        for (int i = 0; i < LUGARES; i++) {
            if (!items.get(i).isEmpty()) continue;
            int n = Math.min(POR_LUGAR, mano.getCount());
            items.set(i, mano.split(n));
            progreso[i] = 0;
            cambio();
            p.displayClientMessage(Component.literal("Lo pones a secar al sol.").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        p.displayClientMessage(Component.literal("Ya no cabe más.").withStyle(ChatFormatting.GRAY), true);
    }

    void soltar() {
        if (level == null) return;
        for (ItemStack x : items) if (!x.isEmpty()) Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), x);
        items.clear();
    }

    void tick() {
        if (!(level instanceof ServerLevel sl) || sl.getGameTime() % 20 != 0) return;
        BlockPos arriba = worldPosition.above();
        boolean lluvia = sl.isRainingAt(arriba);
        boolean sol = !lluvia && sl.isDay() && sl.canSeeSky(arriba);
        if (!sol && !lluvia) return;
        int meta = Math.max(20, KitConfig.settings().comida_secado_ticks);
        boolean cambio = false;
        List<ItemStack> sobras = new ArrayList<>();
        for (int i = 0; i < LUGARES; i++) {
            ItemStack x = items.get(i);
            if (x.isEmpty() || Comida.seca(x)) continue;
            progreso[i] = Math.max(0, progreso[i] + (sol ? 20 : -40));
            if (progreso[i] >= meta) {
                items.set(i, Comida.secar(sl, x, sobras));
                progreso[i] = 0;
                cambio = true;
            }
        }
        for (ItemStack s : sobras) Containers.dropItemStack(sl, worldPosition.getX(), worldPosition.getY() + 0.6, worldPosition.getZ(), s);
        if (cambio) cambio();
        else setChanged();
    }

    private void cambio() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    protected void saveAdditional(CompoundTag t) {
        super.saveAdditional(t);
        ContainerHelper.saveAllItems(t, items);
        t.putIntArray("progreso", progreso);
    }

    @Override
    public void load(CompoundTag t) {
        super.load(t);
        items.clear();
        ContainerHelper.loadAllItems(t, items);
        int[] pr = t.getIntArray("progreso");
        for (int i = 0; i < LUGARES && i < pr.length; i++) progreso[i] = pr[i];
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag t = new CompoundTag();
        ContainerHelper.saveAllItems(t, items, true);
        return t;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
