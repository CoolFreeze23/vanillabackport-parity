package com.coolfreeze23.vbparity.vmodels.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vclient.Switch;
import com.coolfreeze23.vbparity.vmodels.rabbit.RabbitAnimations;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * CL-12: native Rabbit hop and idle head-tilt animation states. Native initialises {@code idleAnimationTimeout} with
 * {@code random.nextInt(40) + 180} when the rabbit is created (on both sides), restarts it the same way when the
 * head-tilt starts, and drives the states on the client only.
 */
@Mixin(Rabbit.class)
public abstract class RabbitAnimationMixin extends Animal implements RabbitAnimations {
    @Shadow
    private int jumpTicks;
    @Unique
    private final AnimationState vbp$hop = new AnimationState();
    @Unique
    private final AnimationState vbp$idleHeadTilt = new AnimationState();
    @Unique
    private int vbp$idleAnimationTimeout;

    private RabbitAnimationMixin(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void vbp$initIdleTimeout(EntityType<? extends Rabbit> type, Level level, CallbackInfo ci) {
        if ((Switch.on(ParityConfig.NATIVE_MOB_MODELS) || Switch.on(ParityConfig.NATIVE_BABY_MODELS))) {
            this.vbp$idleAnimationTimeout = this.random.nextInt(40) + 180;
        }
    }

    @Override
    public AnimationState vbp$hopAnimationState() {
        return this.vbp$hop;
    }

    @Override
    public AnimationState vbp$idleHeadTiltAnimationState() {
        return this.vbp$idleHeadTilt;
    }

    @Override
    public void vbp$setupAnimationStates() {
        boolean idle = this.vbp$idleAnimationTimeout <= 0 && (this.getLeashData() == null || this.getLeashData().leashHolder == null) && !this.isNoAi();
        if (idle) {
            this.vbp$idleAnimationTimeout = this.random.nextInt(40) + 180;
            this.vbp$idleHeadTilt.start(this.tickCount);
        } else if (this.jumpTicks > 0) {
            this.vbp$hop.startIfStopped(this.tickCount);
            this.vbp$idleHeadTilt.stop();
        } else {
            this.vbp$idleAnimationTimeout--;
            this.vbp$hop.stop();
        }
    }
}
