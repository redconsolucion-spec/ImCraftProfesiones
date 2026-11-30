package com.imcraft.profesiones.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * Los vehículos de Vehicle Restored no dicen que se pueda chocar con ellos (Entity.canBeCollidedWith = false), así
 * que jugadores, zombies y otros autos los atraviesan. Aquí son sólidos, como una lancha: no se atraviesan, se puede
 * subir al techo, sirven de barricada y chocan entre sí. Quien va subido no choca con su propio vehículo.
 * Limitación de Minecraft: la caja de choque es un cuadro que no gira con el auto.
 */
@Pseudo
@Mixin(targets = "com.mrcrayfish.vehicle.entity.VehicleEntity")
public abstract class VrColisionMixin extends Entity {

    protected VrColisionMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Override
    public boolean canBeCollidedWith() {
        return this.isAlive();
    }
}
