package com.imcraft.profesiones.mixin;

import com.imcraft.profesiones.world.Variety;
import mcjty.lostcities.varia.ChunkCoord;
import mcjty.lostcities.worldgen.lost.cityassets.CityStyle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Random;

/**
 * Lost Cities (CityStyle.getRandomBuilding, revisado en 1.20-7.5.9): el edificio de un chunk no se repite con el de
 * sus vecinos (ver world/Variety). Si el método no existe, no se aplica (require = 0).
 */
@Pseudo
@Mixin(targets = "mcjty.lostcities.worldgen.lost.cityassets.CityStyle", remap = false)
public abstract class LostCitiesStyleMixin {

    @Inject(method = "getRandomBuilding", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private void imcraft$variety(Random random, ChunkCoord coord, CallbackInfoReturnable<String> cir) {
        if (Variety.inside() || cir.getReturnValue() == null) return;
        String s = Variety.pick((CityStyle) (Object) this, coord);
        if (s != null) cir.setReturnValue(s);
    }
}
