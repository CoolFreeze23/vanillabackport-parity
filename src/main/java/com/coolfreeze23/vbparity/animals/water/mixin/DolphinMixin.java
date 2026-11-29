package com.coolfreeze23.vbparity.animals.water.mixin;

import com.blackgear.vanillabackport.core.VanillaBackport;
import com.blackgear.vanillabackport.common.level.entities.mob.animal.nautilus.AbstractNautilus;
import com.coolfreeze23.vbparity.animals.water.NativeFollowRiddenGoal;
import com.coolfreeze23.vbparity.animals.water.WaterBaby;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Dolphin;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * PAS-GW-04: native baby dolphins: dimensions and age scale 0.65, babies never attack, and a fish ages a baby up instead
 * of giving it the fish that sends it looking for treasure.
 * PAS-GW-07: native {@code FollowPlayerRiddenEntityGoal} for boats and the VanillaBackport nautilus.
 * PAS-GW-11: native dolphins use Entity.canRide (sneaking and the boarding cooldown).
 */
@Mixin(Dolphin.class)
public abstract class DolphinMixin extends WaterAnimal {
    protected DolphinMixin(EntityType<? extends WaterAnimal> type, Level level) {
        super(type, level);
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return this.isBaby() ? WaterBaby.dolphinBaby() : super.getDefaultDimensions(pose);
    }

    @Override
    public float getAgeScale() {
        return this.isBaby() ? WaterBaby.DOLPHIN_BABY_SCALE : 1.0F;
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !this.isBaby() && super.canAttack(target);
    }

    /** Native: {@code if (canAgeUp()) ageUp(getSpeedUpSecondsWhenFeeding(-age), true) else setGotFish(true)}. */
    @WrapOperation(method = "mobInteract", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/Dolphin;setGotFish(Z)V"))
    private void vbp$feedBaby(Dolphin self, boolean gotFish, Operation<Void> original) {
        WaterBaby baby = (WaterBaby) self;
        if (baby.vbp$canAgeUp()) {
            baby.vbp$ageUp(AgeableMob.getSpeedUpSecondsWhenFeeding(-baby.vbp$getAge()), true);
        } else {
            original.call(self, gotFish);
        }
    }

    @ModifyArg(method = "registerGoals", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/goal/GoalSelector;addGoal(ILnet/minecraft/world/entity/ai/goal/Goal;)V", ordinal = 10), index = 1)
    private Goal vbp$nativeBoatFollow(Goal goal) {
        return ParityConfig.NATIVE_DOLPHIN_AI.get() ? new NativeFollowRiddenGoal(this, Boat.class) : goal;
    }

    @Inject(method = "registerGoals", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/goal/GoalSelector;addGoal(ILnet/minecraft/world/entity/ai/goal/Goal;)V", ordinal = 10, shift = At.Shift.AFTER))
    private void vbp$nautilusFollow(CallbackInfo ci) {
        if (ParityConfig.NATIVE_DOLPHIN_AI.get() && VanillaBackport.COMMON_CONFIG.hasNautilus.get()) {
            this.goalSelector.addGoal(8, new NativeFollowRiddenGoal(this, AbstractNautilus.class));
        }
    }

    @Inject(method = "canRide", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeCanRide(Entity vehicle, CallbackInfoReturnable<Boolean> cir) {
        if (ParityConfig.NATIVE_DOLPHIN_AI.get()) {
            cir.setReturnValue(!this.isShiftKeyDown() && this.boardingCooldown <= 0);
        }
    }
}
