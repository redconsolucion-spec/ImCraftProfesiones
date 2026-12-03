package com.imcraft.profesiones.mixin;

import com.imcraft.profesiones.server.Comida;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** 5.3.1: horno, ahumador y alto horno: lo cocinado hereda lo pasado de lo crudo (no sale fresco). */
@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class HornoComidaMixin {

    @Unique
    private static ItemStack imcraft$entrada = ItemStack.EMPTY;
    @Unique
    private static int imcraft$salida;

    @Inject(method = "serverTick", at = @At("HEAD"))
    private static void imcraft$antes(Level level, BlockPos pos, BlockState state, AbstractFurnaceBlockEntity be, CallbackInfo ci) {
        imcraft$entrada = be.getItem(0).copy();
        imcraft$salida = be.getItem(2).getCount();
    }

    @Inject(method = "serverTick", at = @At("TAIL"))
    private static void imcraft$despues(Level level, BlockPos pos, BlockState state, AbstractFurnaceBlockEntity be, CallbackInfo ci) {
        ItemStack out = be.getItem(2);
        if (level instanceof ServerLevel sl && !out.isEmpty() && out.getCount() > imcraft$salida && !imcraft$entrada.isEmpty())
            Comida.heredar(sl, out, List.of(imcraft$entrada));
        imcraft$entrada = ItemStack.EMPTY;
    }
}
