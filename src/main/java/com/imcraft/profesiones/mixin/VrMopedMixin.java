package com.imcraft.profesiones.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** Igual que {@link VrLandVehicleMixin}, para la moto (cajuela). */
@Pseudo
@Mixin(targets = "com.mrcrayfish.vehicle.entity.vehicle.MopedEntity", remap = false)
public abstract class VrMopedMixin {
    private float openProgress;
    private float prevOpenProgress;
}
