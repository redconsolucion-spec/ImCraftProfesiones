package com.imcraft.profesiones.block.mueble;

import com.imcraft.profesiones.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Mueble con puerta o tapa animada (GeckoLib): abre mientras alguien lo tiene abierto. */
public class MuebleAnimadoBlockEntity extends MuebleBlockEntity implements GeoBlockEntity {

    private static final RawAnimation ABRIR = RawAnimation.begin().thenPlayAndHold("abrir");
    private static final RawAnimation CERRAR = RawAnimation.begin().thenPlayAndHold("cerrar");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public MuebleAnimadoBlockEntity(BlockPos pos, BlockState s) {
        super(ModBlocks.MUEBLE_ANIMADO.get(), pos, s);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "mueble", 0, state -> {
            BlockState s = getBlockState();
            boolean open = s.hasProperty(Muebles.OPEN) && s.getValue(Muebles.OPEN);
            return state.setAndContinue(open ? ABRIR : CERRAR);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
