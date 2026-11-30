package com.coolfreeze23.vbparity.vadult.mixin;

import com.coolfreeze23.vbparity.vadult.AxolotlAnimators;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Native Axolotl.tickAdultAnimations (client side, end of baseTick): the four animators of the adult model. */
@Mixin(Axolotl.class)
public abstract class AxolotlAnimatorsMixin extends Animal implements AxolotlAnimators.Holder {
    @Unique
    private final AxolotlAnimators vbp$animators = new AxolotlAnimators();

    protected AxolotlAnimatorsMixin(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    @Override
    public AxolotlAnimators vbp$animators() {
        return this.vbp$animators;
    }

    @Inject(method = "baseTick", at = @At("TAIL"))
    private void vbp$tickAnimators(CallbackInfo ci) {
        if (!this.level().isClientSide() || this.isBaby()) {
            return;
        }
        Axolotl self = (Axolotl) (Object) this;
        boolean dead = self.isPlayingDead();
        boolean water = !dead && this.isInWater();
        boolean ground = !dead && !water && this.onGround();
        this.vbp$animators.tick(AxolotlAnimators.PLAYING_DEAD, dead);
        this.vbp$animators.tick(AxolotlAnimators.IN_WATER, water);
        this.vbp$animators.tick(AxolotlAnimators.ON_GROUND, ground);
        boolean moving = this.walkAnimation.isMoving() || this.getXRot() != this.xRotO || this.getYRot() != this.yRotO;
        this.vbp$animators.tick(AxolotlAnimators.MOVING, moving);
    }
}
