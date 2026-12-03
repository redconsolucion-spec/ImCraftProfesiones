package com.imcraft.profesiones.mixin;

import com.imcraft.profesiones.server.Tiro;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 5.1: el anzuelo y la vara de la caña cambian la picada, como niveles de Atracción. */
@Mixin(EnchantmentHelper.class)
public abstract class CanaPicadaMixin {

    @Inject(method = "getFishingSpeedBonus", at = @At("RETURN"), cancellable = true)
    private static void imcraft$picada(ItemStack st, CallbackInfoReturnable<Integer> cir) {
        int b = Tiro.picada(st);
        if (b != 0) cir.setReturnValue(Math.max(0, cir.getReturnValue() + b));
    }
}
