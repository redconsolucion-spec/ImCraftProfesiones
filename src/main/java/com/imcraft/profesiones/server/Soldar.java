package com.imcraft.profesiones.server;

import com.imcraft.profesiones.block.mesa.MesaBlockEntity;
import com.imcraft.profesiones.item.ElectrodoItem;
import com.imcraft.profesiones.item.MejoraItem;
import com.imcraft.profesiones.item.ModItems;
import com.imcraft.profesiones.item.TanqueItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Soldar en la mesa de soldadura: hace falta una soldadora en el espacio 0.
 *  - Inverter: corriente (red o generador) y 1 electrodo por pieza; mojados se pegan.
 *  - Oxiacetileno: 1 unidad de oxígeno y 1 de acetileno y 1 varilla de aporte por pieza; sin corriente.
 */
public final class Soldar {

    private static String tipo(MesaBlockEntity be) {
        if (be.activa(0) instanceof MejoraItem mi) return mi.mejora.especial();
        return "";
    }

    /** Unidades de corriente por soldadura con la inverter. */
    public static final int GASTO_INVERTER = 5;

    /** Lo que no necesita soldar aunque se haga en esta mesa. */
    private static boolean sinSoldar(ItemStack result) {
        return result.is(ModItems.ELECTRODOS.get());
    }

    /** Por qué no puedes soldar ahora, o null. */
    @Nullable
    public static String problema(ServerPlayer p, MesaBlockEntity be, ItemStack result) {
        if (sinSoldar(result) || p.getAbilities().instabuild) return null;
        String t = tipo(be);
        if (t.equals("electrica")) {
            if (!Energia.hay(p.serverLevel(), be.getBlockPos(), com.imcraft.profesiones.config.KitConfig.settings().energia_inversor)) return "Sin corriente: red, generador o baterías/fuente casera a 12 bloques.";
            if (buscar(p.getInventory(), ModItems.ELECTRODOS.get(), false) < 0) return "Te faltan electrodos.";
            return null;
        }
        if (t.equals("gas")) {
            if (tanque(p.getInventory(), "oxigeno") < 0) return "Te falta un tanque de oxígeno.";
            if (tanque(p.getInventory(), "acetileno") < 0) return "Te falta un tanque de acetileno.";
            if (buscar(p.getInventory(), ModItems.VARILLA_DELGADA.get(), false) < 0) return "Te falta varilla de aporte (varilla delgada).";
            return null;
        }
        return "Pon una soldadora en la mesa: inverter o equipo de oxiacetileno.";
    }

    /** Gasta lo de la soldadura al fabricar; el cordón puede salir mal. */
    public static void gastar(ServerPlayer p, MesaBlockEntity be, ItemStack hecho) {
        if (sinSoldar(hecho) || p.getAbilities().instabuild) return;
        Inventory inv = p.getInventory();
        String t = tipo(be);
        boolean malCordon = false;
        if (t.equals("electrica")) {
            Energia.gastar(p.serverLevel(), be.getBlockPos(), com.imcraft.profesiones.config.KitConfig.settings().energia_inversor);
            int i = buscar(inv, ModItems.ELECTRODOS.get(), true);
            if (i < 0) i = buscar(inv, ModItems.ELECTRODOS.get(), false);
            if (i >= 0) {
                ItemStack el = inv.getItem(i);
                boolean mojado = ElectrodoItem.mojado(el);
                el.shrink(1);
                if (mojado && p.getRandom().nextFloat() < 0.3F) {
                    int j = buscar(inv, ModItems.ELECTRODOS.get(), false);
                    if (j >= 0) inv.getItem(j).shrink(1);
                    malCordon = true;
                    p.displayClientMessage(Component.literal("El electrodo mojado se pegó: se te fue otro y el cordón salió feo.")
                            .withStyle(ChatFormatting.GOLD), true);
                }
            }
        } else if (t.equals("gas")) {
            int o = tanque(inv, "oxigeno"), a = tanque(inv, "acetileno");
            if (o >= 0) inv.setItem(o, TanqueItem.gastar(inv.getItem(o), 1));
            if (a >= 0) inv.setItem(a, TanqueItem.gastar(inv.getItem(a), 1));
            int v = buscar(inv, ModItems.VARILLA_DELGADA.get(), false);
            if (v >= 0) inv.getItem(v).shrink(1);
            // El gas suelda peor el acero grueso
            if (p.getRandom().nextFloat() < 0.15F) malCordon = true;
        }
        if (malCordon && hecho.isDamageableItem()) {
            hecho.setDamageValue(Math.min(hecho.getMaxDamage() - 1, Math.max(hecho.getDamageValue(), hecho.getMaxDamage() / 4)));
        }
        ruidoYChispas(p, be.getBlockPos(), t.equals("gas"));
    }

    /** Ruido, luz y chispas: atraen zombies y pueden prender lo que arde cerca. */
    static void ruidoYChispas(ServerPlayer p, BlockPos pos, boolean gas) {
        ServerLevel lvl = p.serverLevel();
        lvl.playSound(null, pos, gas ? SoundEvents.FIRECHARGE_USE : SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, 1.0F, gas ? 1.4F : 0.6F);
        lvl.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5,
                20, 0.3, 0.2, 0.3, 0.15);
        Sintomas.atraer(p, 24);
        if (p.getRandom().nextFloat() < 0.03F) {
            for (int k = 0; k < 8; k++) {
                BlockPos b = pos.offset(p.getRandom().nextInt(5) - 2, p.getRandom().nextInt(2), p.getRandom().nextInt(5) - 2);
                BlockState st = lvl.getBlockState(b);
                BlockPos arriba = b.above();
                if (st.isFlammable(lvl, b, net.minecraft.core.Direction.UP) && lvl.isEmptyBlock(arriba)) {
                    lvl.setBlockAndUpdate(arriba, BaseFireBlock.getState(lvl, arriba));
                    p.displayClientMessage(Component.literal("¡Una chispa prendió algo cerca!").withStyle(ChatFormatting.RED), true);
                    break;
                }
            }
        }
    }

    /** Índice del objeto en el inventario (seco = solo electrodos secos), o -1. */
    private static int buscar(Inventory inv, net.minecraft.world.item.Item item, boolean seco) {
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (!st.is(item)) continue;
            if (seco && ElectrodoItem.mojado(st)) continue;
            return i;
        }
        return -1;
    }

    private static int tanque(Inventory inv, String gas) {
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).getItem() instanceof TanqueItem t && t.gas.equals(gas)) return i;
        }
        return -1;
    }

    private Soldar() {}
}
