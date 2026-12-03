package com.imcraft.profesiones.mixin;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 5.10.1: saber en qué mesa está la cuadrícula (el molino muele según sus mejoras y su tiempo de giro). */
@Mixin(TransientCraftingContainer.class)
public interface CraftingMenuAccessor {
    @Accessor("menu")
    AbstractContainerMenu imcraft$menu();
}
