package com.imcraft.profesiones.mixin;

import com.imcraft.profesiones.world.CitySizes;
import mcjty.lostcities.config.LostCityProfile;
import mcjty.lostcities.varia.ChunkCoord;
import mcjty.lostcities.worldgen.lost.cityassets.CityStyle;
import mcjty.lostcities.worldgen.IDimensionInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Enganches en Lost Cities (mcjty.lostcities.worldgen.lost.City, revisado en 1.20-7.5.9):
 * <ul>
 *   <li>isCityCenter: un centro solo vale si no hay otro centro más "fuerte" a menos de ciudad_separacion bloques,
 *       así las ciudades no se empalman.</li>
 *   <li>getCityStyle (por chunk): el estilo según la ciudad DUEÑA del chunk (el centro más cercano que lo alcanza)
 *       y su radio: pueblo / ciudad / metrópoli. Así una ciudad entera tiene un solo estilo, sin mezclas.</li>
 * </ul>
 * Si Lost Cities cambia y estos métodos no existen, los enganches simplemente no se aplican (require = 0).
 */
@Pseudo
@Mixin(targets = "mcjty.lostcities.worldgen.lost.City", remap = false)
public abstract class LostCitiesCityMixin {

    @Inject(method = "isCityCenter", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private static void imcraft$separate(ChunkCoord coord, IDimensionInfo provider, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() || CitySizes.raw()) return;
        if (!CitySizes.keepCenter(coord, provider)) cir.setReturnValue(false);
    }

    @Inject(method = "getCityRadius", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private static void imcraft$radius(ChunkCoord coord, IDimensionInfo provider, CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(CitySizes.radius(coord, provider, cir.getReturnValueF()));
    }

    @Inject(method = "getCityStyle", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private static void imcraft$style(ChunkCoord coord, IDimensionInfo provider, LostCityProfile profile,
                                      CallbackInfoReturnable<CityStyle> cir) {
        CityStyle s = CitySizes.chunkStyle(coord, provider);
        if (s != null) cir.setReturnValue(s);
    }
}
