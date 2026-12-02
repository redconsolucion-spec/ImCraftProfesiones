package com.imcraft.profesiones.mixin;

import com.imcraft.profesiones.server.Componentes;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Desgaste por componentes (4.21): el mango y su madera cambian cuánto se gasta la herramienta. */
@Mixin(ItemStack.class)
public abstract class ItemStackDesgasteMixin {

    @ModifyVariable(method = "hurt", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int imcraft$desgaste(int cantidad) {
        return Componentes.ajustarDesgaste((ItemStack) (Object) this, cantidad);
    }
}
