package com.imcraft.profesiones.mixin;

import com.imcraft.profesiones.server.Tiro;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 5.2: la ballesta con más tensión tarda más en cargar (y la floja, menos). */
@Mixin(CrossbowItem.class)
public abstract class BallestaCargaMixin {

    @Inject(method = "getChargeDuration", at = @At("RETURN"), cancellable = true)
    private static void imcraft$carga(ItemStack st, CallbackInfoReturnable<Integer> cir) {
        CompoundTag t = Tiro.datos(st);
        if (t == null || !"ballesta".equals(t.getString("tipo"))) return;
        cir.setReturnValue(Math.max(5, (int) Math.round(cir.getReturnValue() * Tiro.tension(t))));
    }
}
