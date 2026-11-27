package com.imcraft.profesiones.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** Igual que {@link VrLandVehicleMixin}: campos "solo cliente" que Vehicle Restored usa también en el servidor. */
@Pseudo
@Mixin(targets = "com.mrcrayfish.vehicle.entity.PoweredVehicleEntity", remap = false)
public abstract class VrPoweredVehicleMixin {
    public float prevRenderWheelAngle;
    public float renderWheelAngle;
    public float targetWheelAngle;
    public int prevWheelieCount;
    public int wheelieCount;
}
