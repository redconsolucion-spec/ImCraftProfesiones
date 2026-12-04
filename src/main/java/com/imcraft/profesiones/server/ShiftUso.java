package com.imcraft.profesiones.server;

import com.imcraft.profesiones.ImcraftProfesiones;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Agachado y con algo en la mano, Minecraft no llama al clic del bloque. En los aparatos de energía y combustible sí
 * hace falta (Shift + llave, Shift + garrafa o bidón para sacar): aquí se le permite (5.15.3c; arregla 5.15.1-5.15.3).
 */
@Mod.EventBusSubscriber(modid = ImcraftProfesiones.MODID)
public final class ShiftUso {

    private ShiftUso() {}

    @SubscribeEvent
    public static void onClic(PlayerInteractEvent.RightClickBlock e) {
        if (!e.getEntity().isShiftKeyDown() || e.getItemStack().isEmpty()) return;
        Block b = e.getLevel().getBlockState(e.getPos()).getBlock();
        if (b instanceof com.imcraft.profesiones.block.energia.EnergiaBlock || b instanceof com.imcraft.profesiones.block.generador.GeneradorBlock
                || b instanceof com.imcraft.profesiones.block.aceite.DepositoBlock || b instanceof com.imcraft.profesiones.block.aceite.RuedaBlock
                || b instanceof com.imcraft.profesiones.block.aceite.PlantaBlock || b instanceof com.imcraft.profesiones.block.fuente.FuenteBlock)
            e.setUseBlock(Event.Result.ALLOW);
    }
}
