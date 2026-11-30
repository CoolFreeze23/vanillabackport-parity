package com.coolfreeze23.vbparity.vbabiesa.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vbabiesa.BabyAxolotlStates;
import com.coolfreeze23.vbparity.vclient.Switch;
import java.util.List;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * CL-11: native 26.2 Axolotl.tickBabyAnimations (client side, babies only): one of seven animation states runs at a
 * time, chosen from playing dead / moving / in water / on ground, started at the tick count of the entity.
 */
@Mixin(Axolotl.class)
public abstract class AxolotlBabyAnimationMixin extends Animal implements BabyAxolotlStates {
    @Unique
    private final AnimationState vbp$swim = new AnimationState();
    @Unique
    private final AnimationState vbp$walk = new AnimationState();
    @Unique
    private final AnimationState vbp$walkUnderWater = new AnimationState();
    @Unique
    private final AnimationState vbp$idleUnderWater = new AnimationState();
    @Unique
    private final AnimationState vbp$idleUnderWaterOnGround = new AnimationState();
    @Unique
    private final AnimationState vbp$idleOnGround = new AnimationState();
    @Unique
    private final AnimationState vbp$playDead = new AnimationState();
    @Unique
    private List<AnimationState> vbp$all;

    protected AxolotlBabyAnimationMixin(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    @Inject(method = "baseTick", at = @At("TAIL"))
    private void vbp$tickBabyAnimations(CallbackInfo ci) {
        if (!this.level().isClientSide() || !this.isBaby() || !Switch.on(ParityConfig.NATIVE_BABY_MODELS)) {
            return;
        }
        boolean isPlayingDead = ((Axolotl) (Object) this).isPlayingDead();
        boolean isInWater = this.isInWater();
        boolean onGround = this.onGround();
        boolean isMoving = this.walkAnimation.isMoving() || this.getXRot() != this.xRotO || this.getYRot() != this.yRotO;
        if (isPlayingDead) {
            this.vbp$solo(this.vbp$playDead);
        } else if (isMoving) {
            if (isInWater && !onGround) {
                this.vbp$solo(this.vbp$swim);
            } else if (!isInWater && onGround) {
                this.vbp$solo(this.vbp$walk);
            } else {
                this.vbp$solo(this.vbp$walkUnderWater);
            }
        } else if (isInWater && !onGround) {
            this.vbp$solo(this.vbp$idleUnderWater);
        } else if (isInWater && onGround) {
            this.vbp$solo(this.vbp$idleUnderWaterOnGround);
        } else {
            this.vbp$solo(this.vbp$idleOnGround);
        }
    }

    @Unique
    private void vbp$solo(AnimationState toStart) {
        if (this.vbp$all == null) {
            this.vbp$all = List.of(this.vbp$swim, this.vbp$walk, this.vbp$walkUnderWater, this.vbp$idleUnderWater,
                this.vbp$idleUnderWaterOnGround, this.vbp$idleOnGround, this.vbp$playDead);
        }
        for (AnimationState animation : this.vbp$all) {
            if (animation == toStart) {
                animation.startIfStopped(this.tickCount);
            } else {
                animation.stop();
            }
        }
    }

    @Override
    public AnimationState vbp$swim() {
        return this.vbp$swim;
    }

    @Override
    public AnimationState vbp$walk() {
        return this.vbp$walk;
    }

    @Override
    public AnimationState vbp$walkUnderWater() {
        return this.vbp$walkUnderWater;
    }

    @Override
    public AnimationState vbp$idleUnderWater() {
        return this.vbp$idleUnderWater;
    }

    @Override
    public AnimationState vbp$idleUnderWaterOnGround() {
        return this.vbp$idleUnderWaterOnGround;
    }

    @Override
    public AnimationState vbp$idleOnGround() {
        return this.vbp$idleOnGround;
    }

    @Override
    public AnimationState vbp$playDead() {
        return this.vbp$playDead;
    }
}
