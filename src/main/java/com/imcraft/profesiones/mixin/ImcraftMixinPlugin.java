package com.imcraft.profesiones.mixin;

import net.minecraftforge.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/** Los mixins de Lost Cities, Vehicle Restored y TaCZ solo se aplican si ese mod está instalado. */
public class ImcraftMixinPlugin implements IMixinConfigPlugin {

    private boolean lostCities, vehiculos, tacz;

    @Override
    public void onLoad(String mixinPackage) {
        LoadingModList l = LoadingModList.get();
        lostCities = l != null && l.getModFileById("lostcities") != null;
        vehiculos = l != null && l.getModFileById("vehicle_restored") != null;
        tacz = l != null && l.getModFileById("tacz") != null;
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.contains(".LostCities")) return lostCities;
        if (mixinClassName.contains(".Tacz")) return tacz;   // 5.19.1
        if (mixinClassName.contains(".VrColision") || mixinClassName.contains(".VrRender")) return vehiculos;
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
