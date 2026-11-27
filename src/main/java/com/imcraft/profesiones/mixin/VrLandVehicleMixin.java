package com.imcraft.profesiones.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * Vehicle Restored usa en el servidor campos marcados como "solo cliente" y un servidor dedicado
 * truena en cuanto un vehículo de tierra se mueve (NoSuchFieldError: frontWheelRotation).
 * Solo se aplica en servidor dedicado: devuelve esos campos para que el vehículo funcione.
 */
@Pseudo
@Mixin(targets = "com.mrcrayfish.vehicle.entity.LandVehicleEntity", remap = false)
public abstract class VrLandVehicleMixin {
    public float frontWheelRotation;
    public float prevFrontWheelRotation;
    public float rearWheelRotation;
    public float prevRearWheelRotation;
}
