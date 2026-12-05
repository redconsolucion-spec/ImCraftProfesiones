package com.imcraft.profesiones.mixin;

import com.imcraft.profesiones.network.LockHintPacket;
import com.imcraft.profesiones.network.Network;
import com.imcraft.profesiones.server.Requisitos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 5.19.1: las mesas de TaCZ (1.2.0) no avisan al fabricar, pero todo pasa por {@code GunSmithTableMenu.doCraft} en el
 * servidor. Aquí se revisa el resultado contra requisitos_nivel (armas por tipo, munición, accesorios): si falta nivel no
 * se fabrica, no se gasta material y sale el aviso. Solo se aplica si TaCZ está ({@link ImcraftMixinPlugin}).
 */
@Pseudo
@Mixin(targets = "com.tacz.guns.inventory.GunSmithTableMenu", remap = false)
public abstract class TaczMesaMixin {

    @Inject(method = "doCraft", at = @At("HEAD"), cancellable = true, remap = false)
    private void imcraft$requisito(ResourceLocation recipeId, Player player, CallbackInfo ci) {
        if (!(player instanceof ServerPlayer sp) || sp.getAbilities().instabuild) return;
        Recipe<?> receta = sp.level().getRecipeManager().byKey(recipeId).orElse(null);
        if (receta == null) return;
        ItemStack res = receta.getResultItem(sp.level().registryAccess());
        String falta = Requisitos.falta(sp, res);
        if (falta == null) return;
        ci.cancel();
        Network.sendTo(sp, new LockHintPacket(res.getHoverName().getString(), falta,
                Requisitos.imposible(res) ? "No se fabrica: " : "Todavía no: ", 4000));
    }
}
