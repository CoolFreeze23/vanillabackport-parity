package com.coolfreeze23.vbparity.hostile.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.breeze.Breeze;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * HOS-P17 (animation states; the keyframes are in {@code BreezeModelMixin}): the current game starts the inhale
 * animation for the INHALING pose (1.21.1 starts the long jump one), the long jump animation while LONG_JUMPING, and
 * the looping idle animation every tick.
 */
@Mixin(Breeze.class)
public abstract class BreezeAnimationStateMixin {
    @Shadow
    public AnimationState idle;
    @Shadow
    public AnimationState longJump;
    @Shadow
    public AnimationState inhale;

    @WrapOperation(method = "onSyncedDataUpdated", at = @At(value = "INVOKE", ordinal = 1,
        target = "Lnet/minecraft/world/entity/AnimationState;startIfStopped(I)V"))
    private void vbp$inhaleAnimation(AnimationState state, int tick, Operation<Void> original) {
        if (state == this.longJump && ParityConfig.NATIVE_BREEZE_ANIMATIONS.get()) {
            original.call(this.inhale, tick);
        } else {
            original.call(state, tick);
        }
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void vbp$jumpAndIdle(CallbackInfo ci) {
        if (ParityConfig.NATIVE_BREEZE_ANIMATIONS.get()) {
            Breeze self = (Breeze) (Object) this;
            if (self.getPose() == Pose.LONG_JUMPING) {
                this.longJump.startIfStopped(self.tickCount);
            }
            this.idle.startIfStopped(self.tickCount);
        }
    }
}
