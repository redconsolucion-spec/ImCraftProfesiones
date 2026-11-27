package com.imcraft.profesiones.mixin;

import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Vehicle Restored 2.0 lee y escribe en el servidor campos marcados como "solo cliente" (giro de llantas,
 * ángulo del volante...). En un servidor dedicado esos campos no existen y el servidor truena en cuanto
 * un vehículo se mueve (NoSuchFieldError: frontWheelRotation). Solo en servidor dedicado: cada lectura
 * devuelve 0 y cada escritura se ignora; son datos de dibujo, al servidor no le importan.
 */
@Pseudo
@Mixin(targets = {
        "com.mrcrayfish.vehicle.entity.VehicleEntity",
        "com.mrcrayfish.vehicle.entity.PoweredVehicleEntity",
        "com.mrcrayfish.vehicle.entity.LandVehicleEntity",
        "com.mrcrayfish.vehicle.entity.MotorcycleEntity",
        "com.mrcrayfish.vehicle.entity.PlaneEntity",
        "com.mrcrayfish.vehicle.entity.HelicopterEntity",
        "com.mrcrayfish.vehicle.entity.BoatEntity",
        "com.mrcrayfish.vehicle.entity.vehicle.MopedEntity",
        "com.mrcrayfish.vehicle.entity.vehicle.QuadBikeEntity"
}, remap = false)
public abstract class VrServerFieldsMixin {

    @Redirect(method = "*", at = @At(value = "FIELD", target = "frontWheelRotation:F", opcode = Opcodes.GETFIELD), remap = false, require = 0)
    private float imcraft$get_frontWheelRotation(@Coerce Object self) {
        return 0;
    }

    @Redirect(method = "*", at = @At(value = "FIELD", target = "frontWheelRotation:F", opcode = Opcodes.PUTFIELD), remap = false, require = 0)
    private void imcraft$set_frontWheelRotation(@Coerce Object self, float value) {
    }

    @Redirect(method = "*", at = @At(value = "FIELD", target = "prevFrontWheelRotation:F", opcode = Opcodes.GETFIELD), remap = false, require = 0)
    private float imcraft$get_prevFrontWheelRotation(@Coerce Object self) {
        return 0;
    }

    @Redirect(method = "*", at = @At(value = "FIELD", target = "prevFrontWheelRotation:F", opcode = Opcodes.PUTFIELD), remap = false, require = 0)
    private void imcraft$set_prevFrontWheelRotation(@Coerce Object self, float value) {
    }

    @Redirect(method = "*", at = @At(value = "FIELD", target = "rearWheelRotation:F", opcode = Opcodes.GETFIELD), remap = false, require = 0)
    private float imcraft$get_rearWheelRotation(@Coerce Object self) {
        return 0;
    }

    @Redirect(method = "*", at = @At(value = "FIELD", target = "rearWheelRotation:F", opcode = Opcodes.PUTFIELD), remap = false, require = 0)
    private void imcraft$set_rearWheelRotation(@Coerce Object self, float value) {
    }

    @Redirect(method = "*", at = @At(value = "FIELD", target = "prevRearWheelRotation:F", opcode = Opcodes.GETFIELD), remap = false, require = 0)
    private float imcraft$get_prevRearWheelRotation(@Coerce Object self) {
        return 0;
    }

    @Redirect(method = "*", at = @At(value = "FIELD", target = "prevRearWheelRotation:F", opcode = Opcodes.PUTFIELD), remap = false, require = 0)
    private void imcraft$set_prevRearWheelRotation(@Coerce Object self, float value) {
    }

    @Redirect(method = "*", at = @At(value = "FIELD", target = "prevRenderWheelAngle:F", opcode = Opcodes.GETFIELD), remap = false, require = 0)
    private float imcraft$get_prevRenderWheelAngle(@Coerce Object self) {
        return 0;
    }

    @Redirect(method = "*", at = @At(value = "FIELD", target = "prevRenderWheelAngle:F", opcode = Opcodes.PUTFIELD), remap = false, require = 0)
    private void imcraft$set_prevRenderWheelAngle(@Coerce Object self, float value) {
    }

    @Redirect(method = "*", at = @At(value = "FIELD", target = "renderWheelAngle:F", opcode = Opcodes.GETFIELD), remap = false, require = 0)
    private float imcraft$get_renderWheelAngle(@Coerce Object self) {
        return 0;
    }

    @Redirect(method = "*", at = @At(value = "FIELD", target = "renderWheelAngle:F", opcode = Opcodes.PUTFIELD), remap = false, require = 0)
    private void imcraft$set_renderWheelAngle(@Coerce Object self, float value) {
    }

    @Redirect(method = "*", at = @At(value = "FIELD", target = "targetWheelAngle:F", opcode = Opcodes.GETFIELD), remap = false, require = 0)
    private float imcraft$get_targetWheelAngle(@Coerce Object self) {
        return 0;
    }

    @Redirect(method = "*", at = @At(value = "FIELD", target = "targetWheelAngle:F", opcode = Opcodes.PUTFIELD), remap = false, require = 0)
    private void imcraft$set_targetWheelAngle(@Coerce Object self, float value) {
    }

    @Redirect(method = "*", at = @At(value = "FIELD", target = "prevWheelieCount:I", opcode = Opcodes.GETFIELD), remap = false, require = 0)
    private int imcraft$get_prevWheelieCount(@Coerce Object self) {
        return 0;
    }

    @Redirect(method = "*", at = @At(value = "FIELD", target = "prevWheelieCount:I", opcode = Opcodes.PUTFIELD), remap = false, require = 0)
    private void imcraft$set_prevWheelieCount(@Coerce Object self, int value) {
    }

    @Redirect(method = "*", at = @At(value = "FIELD", target = "wheelieCount:I", opcode = Opcodes.GETFIELD), remap = false, require = 0)
    private int imcraft$get_wheelieCount(@Coerce Object self) {
        return 0;
    }

    @Redirect(method = "*", at = @At(value = "FIELD", target = "wheelieCount:I", opcode = Opcodes.PUTFIELD), remap = false, require = 0)
    private void imcraft$set_wheelieCount(@Coerce Object self, int value) {
    }

    @Redirect(method = "*", at = @At(value = "FIELD", target = "openProgress:F", opcode = Opcodes.GETFIELD), remap = false, require = 0)
    private float imcraft$get_openProgress(@Coerce Object self) {
        return 0;
    }

    @Redirect(method = "*", at = @At(value = "FIELD", target = "openProgress:F", opcode = Opcodes.PUTFIELD), remap = false, require = 0)
    private void imcraft$set_openProgress(@Coerce Object self, float value) {
    }

    @Redirect(method = "*", at = @At(value = "FIELD", target = "prevOpenProgress:F", opcode = Opcodes.GETFIELD), remap = false, require = 0)
    private float imcraft$get_prevOpenProgress(@Coerce Object self) {
        return 0;
    }

    @Redirect(method = "*", at = @At(value = "FIELD", target = "prevOpenProgress:F", opcode = Opcodes.PUTFIELD), remap = false, require = 0)
    private void imcraft$set_prevOpenProgress(@Coerce Object self, float value) {
    }
}
