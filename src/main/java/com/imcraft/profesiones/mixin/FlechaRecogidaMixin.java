package com.imcraft.profesiones.mixin;

import com.imcraft.profesiones.server.Tiro;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 5.0: la flecha recogida conserva sus componentes (punta, astil y plumas), guardados al dispararla (Tiro.onFlecha). */
@Mixin(Arrow.class)
public abstract class FlechaRecogidaMixin {

    @Inject(method = "getPickupItem", at = @At("RETURN"), cancellable = true)
    private void imcraft$componentes(CallbackInfoReturnable<ItemStack> cir) {
        CompoundTag t = ((Entity) (Object) this).getPersistentData().getCompound(Tiro.TAG);
        ItemStack st = cir.getReturnValue();
        if (t.isEmpty() || !st.is(Items.ARROW)) return;
        ItemStack out = st.copy();
        out.getOrCreateTag().put(Tiro.TAG, t.copy());
        cir.setReturnValue(out);
    }
}
