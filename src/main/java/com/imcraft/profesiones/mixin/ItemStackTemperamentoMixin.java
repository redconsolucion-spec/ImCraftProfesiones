package com.imcraft.profesiones.mixin;

import com.imcraft.profesiones.server.Temperamentos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Promesa (4.21.5): su vida oculta reemplaza al desgaste normal (1 uso por golpe; al llegar a 0 se rompe y deja restos). */
@Mixin(ItemStack.class)
public abstract class ItemStackTemperamentoMixin {

    @Inject(method = "hurt(ILnet/minecraft/util/RandomSource;Lnet/minecraft/server/level/ServerPlayer;)Z", at = @At("HEAD"), cancellable = true)
    private void imcraft$promesa(int cantidad, RandomSource r, ServerPlayer p, CallbackInfoReturnable<Boolean> cir) {
        Boolean roto = Temperamentos.alGastar((ItemStack) (Object) this, cantidad, p);
        if (roto != null) cir.setReturnValue(roto);
    }
}
