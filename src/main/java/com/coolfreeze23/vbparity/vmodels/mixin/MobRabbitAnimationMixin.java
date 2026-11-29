package com.coolfreeze23.vbparity.vmodels.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vclient.Switch;
import com.coolfreeze23.vbparity.vmodels.rabbit.RabbitAnimations;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.Mob;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** CL-12: native Rabbit.baseTick (client: setupAnimationStates) and Rabbit.setLeashData (stops the head tilt). */
@Mixin(Mob.class)
public abstract class MobRabbitAnimationMixin {
    @Inject(method = "baseTick", at = @At("TAIL"))
    private void vbp$rabbitAnimations(CallbackInfo ci) {
        if (this instanceof RabbitAnimations rabbit && ((Mob) (Object) this).level().isClientSide() && (Switch.on(ParityConfig.NATIVE_MOB_MODELS) || Switch.on(ParityConfig.NATIVE_BABY_MODELS))) {
            rabbit.vbp$setupAnimationStates();
        }
    }

    @Inject(method = "setLeashData", at = @At("TAIL"))
    private void vbp$rabbitLeashed(@Nullable Leashable.LeashData leashData, CallbackInfo ci) {
        if (this instanceof RabbitAnimations rabbit) {
            rabbit.vbp$idleHeadTiltAnimationState().stop();
        }
    }
}
