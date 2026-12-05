package com.imcraft.profesiones.mixin;

import com.imcraft.profesiones.server.Componentes;
import com.imcraft.profesiones.server.Rareza;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Al fabricar (4.21): calidad del mango tallado, maestría y rareza. Va aquí y no en ItemCraftedEvent porque con clic + mayúsculas
 * el evento llega cuando el objeto ya se movió al inventario; onCraftedBy se llama antes.
 */
@Mixin(Item.class)
public abstract class ItemFabricadoMixin {

    @Inject(method = "onCraftedBy", at = @At("HEAD"))
    private void imcraft$fabricado(ItemStack st, Level level, Player p, CallbackInfo ci) {
        if (level == null || level.isClientSide || !(p instanceof ServerPlayer sp) || st.isEmpty()) return;
        com.imcraft.profesiones.server.MolerRecipe.alFabricar(st, sp); // 5.10.1: el molino gira la tanda
        com.imcraft.profesiones.server.Enlatar.alFabricar(st, sp); // 5.8: sellar (edad, falla, botulismo) o abrir
        if (st.getItem() instanceof com.imcraft.profesiones.item.EnlatadoItem) return;
        com.imcraft.profesiones.server.Comida.alFabricar(st, sp);
        if (com.imcraft.profesiones.server.Alma.alFabricarArreglo(st, sp)) return;
        Componentes.alFabricar(st, sp);
        com.imcraft.profesiones.server.Esmero.alFabricar(st, sp); // 5.19.3: Mayúsculas + clic con niveles: no falla, +1 calidad
        Rareza.alFabricar(st, sp);
    }
}
