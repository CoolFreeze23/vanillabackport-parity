package com.coolfreeze23.vbparity.sweep.env.mixin;

import com.coolfreeze23.vbparity.sweep.env.BrainOwnerDuck;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Records which entity owns a brain, so the brain's schedule can read environment attributes at the entity (native passes them in). */
@Mixin(LivingEntity.class)
public abstract class LivingEntityBrainOwnerMixin {
    @Inject(method = "getBrain", at = @At("RETURN"))
    private void vbparity$stampOwner(CallbackInfoReturnable<Brain<?>> cir) {
        Brain<?> brain = cir.getReturnValue();
        if (brain instanceof BrainOwnerDuck duck && duck.vbparity$owner() != (Object) this) {
            duck.vbparity$setOwner((LivingEntity) (Object) this);
        }
    }
}
