package com.imcraft.profesiones.block.carbonera;

import com.imcraft.profesiones.block.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class CarboneraBlockEntity extends BlockEntity {

    public static final int MAX = 64;
    /** Tiempo por tronco (ticks): 64 troncos ≈ 8.5 min. */
    public static final int TICKS_TRONCO = 160;

    public int lena = 0, carbon = 0, progreso = 0, ceniza = 0;
    /** Probabilidad de que cada tronco salga ceniza (lo que sabía quien la prendió). */
    public float falla = 0;

    public CarboneraBlockEntity(BlockPos pos, BlockState st) {
        super(ModBlocks.CARBONERA_BE.get(), pos, st);
    }

    void cambio() {
        setChanged();
        if (level == null) return;
        BlockState st = getBlockState();
        int e = st.getValue(CarboneraBlock.ESTADO);
        if (e <= 1) e = lena > 0 ? 1 : 0;
        level.setBlock(worldPosition, st.setValue(CarboneraBlock.ESTADO, e), 3);
    }

    void prender(Player p) {
        progreso = 0;
        falla = 0;
        if (p instanceof net.minecraft.server.level.ServerPlayer sp) {
            double f = com.imcraft.profesiones.server.Conocimiento.falla(sp, new ItemStack(Items.CHARCOAL));
            com.imcraft.profesiones.server.Conocimiento.intento(sp, "carbon", f);
            falla = (float) f;
            if (f > 0) sp.displayClientMessage(Component.literal("No sabes bien cómo: mucho se puede hacer ceniza (" + Math.round(f * 100) + " %).")
                    .withStyle(ChatFormatting.GOLD), false);
        }
        setChanged();
        if (level != null) level.setBlock(worldPosition, getBlockState().setValue(CarboneraBlock.ESTADO, 2).setValue(CarboneraBlock.HUMO, true), 3);
    }

    String estadoTexto() {
        int e = getBlockState().getValue(CarboneraBlock.ESTADO);
        return switch (e) {
            case 0 -> "Carbonera vacía: mete troncos (hasta " + MAX + ") y préndela con encendedor.";
            case 1 -> "Leña: " + lena + ". Préndela con encendedor.";
            case 2 -> "Quemando: " + (progreso * 100 / Math.max(1, lena * TICKS_TRONCO)) + " %" + (!getBlockState().getValue(CarboneraBlock.HUMO)
                    ? " (apagada por la lluvia)" : "");
            default -> "Lista: " + carbon + " de carbón. Sácalo con la mano vacía.";
        };
    }

    public static void tick(Level lvl, BlockPos pos, BlockState st, CarboneraBlockEntity be) {
        if (st.getValue(CarboneraBlock.ESTADO) != 2) return;
        boolean lluvia = lvl.isRainingAt(pos.above());
        if (st.getValue(CarboneraBlock.HUMO) == lluvia) {
            lvl.setBlock(pos, st.setValue(CarboneraBlock.HUMO, !lluvia), 3);
            if (lluvia) lvl.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.7F, 1F);
        }
        if (lluvia) return;
        be.progreso++;
        if (be.progreso % 100 == 0) be.setChanged();
        if (be.progreso < be.lena * TICKS_TRONCO) return;
        // 1 a 2 de carbón por tronco (más que el horno, que gasta combustible)
        int c = 0, ce = 0;
        for (int i = 0; i < be.lena; i++) {
            if (lvl.random.nextFloat() < be.falla) ce += 1 + lvl.random.nextInt(2);
            else c += lvl.random.nextFloat() < 0.5F ? 2 : 1;
        }
        be.carbon = c;
        be.ceniza = ce;
        be.lena = 0;
        be.progreso = 0;
        be.setChanged();
        lvl.setBlock(pos, st.setValue(CarboneraBlock.ESTADO, 3).setValue(CarboneraBlock.HUMO, false), 3);
        lvl.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1F, 0.6F);
    }

    void sacar(Player p) {
        int c = carbon;
        while (c > 0) {
            int n = Math.min(64, c);
            ItemStack st = new ItemStack(Items.CHARCOAL, n);
            if (!p.getInventory().add(st)) p.drop(st, false);
            c -= n;
        }
        int cz = Math.max(1, carbon / 8) + ceniza;
        while (cz > 0) {
            ItemStack ceni = new ItemStack(com.imcraft.profesiones.item.ModItems.CENIZA.get(), Math.min(64, cz));
            if (!p.getInventory().add(ceni)) p.drop(ceni, false);
            cz -= 64;
        }
        p.displayClientMessage(Component.literal("Sacaste " + carbon + " de carbón vegetal" + (ceniza > 0 ? " y mucha ceniza (" + ceniza
                + "): no salió todo bien." : " y algo de ceniza.")).withStyle(ceniza > carbon ? ChatFormatting.GOLD : ChatFormatting.GREEN), true);
        ceniza = 0;
        carbon = 0;
        setChanged();
        if (level != null) level.setBlock(worldPosition, getBlockState().setValue(CarboneraBlock.ESTADO, 0).setValue(CarboneraBlock.HUMO, false), 3);
    }

    /** Al romperla: si estaba prendida se pierde todo; si no, regresa la leña o el carbón. */
    void soltar() {
        if (level == null) return;
        int e = getBlockState().getValue(CarboneraBlock.ESTADO);
        if (e == 1) Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5,
                new ItemStack(Items.OAK_LOG, lena));
        if (e == 3) Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5,
                new ItemStack(Items.CHARCOAL, Math.min(64, carbon)));
    }

    @Override
    protected void saveAdditional(CompoundTag t) {
        super.saveAdditional(t);
        t.putInt("lena", lena);
        t.putInt("carbon", carbon);
        t.putInt("progreso", progreso);
        t.putInt("ceniza", ceniza);
        t.putFloat("falla", falla);
    }

    @Override
    public void load(CompoundTag t) {
        super.load(t);
        lena = t.getInt("lena");
        carbon = t.getInt("carbon");
        progreso = t.getInt("progreso");
        ceniza = t.getInt("ceniza");
        falla = t.getFloat("falla");
    }
}
