package com.imcraft.profesiones.mixin;

import com.imcraft.profesiones.server.Esmero;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 5.19.3: marca el Mayúsculas + clic en el resultado de una cuadrícula de fabricar (esmero y fallas con ese clic). */
@Mixin(AbstractContainerMenu.class)
public abstract class ClicRapidoMixin {

    @Inject(method = "clicked", at = @At("HEAD"))
    private void imcraft$empieza(int slot, int boton, ClickType tipo, Player p, CallbackInfo ci) {
        if (slot == 0 && tipo == ClickType.QUICK_MOVE && p instanceof ServerPlayer
                && ((Object) this instanceof CraftingMenu || (Object) this instanceof InventoryMenu)) Esmero.clic(p, true);
    }

    @Inject(method = "clicked", at = @At("RETURN"))
    private void imcraft$termina(int slot, int boton, ClickType tipo, Player p, CallbackInfo ci) {
        if (p instanceof ServerPlayer) Esmero.clic(p, false);
    }
}
