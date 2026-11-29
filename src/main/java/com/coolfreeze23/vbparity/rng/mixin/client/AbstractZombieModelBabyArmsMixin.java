package com.coolfreeze23.vbparity.rng.mixin.client;

import com.coolfreeze23.vbparity.rng.client.BabyZombieArms;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.model.AbstractZombieModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.monster.Monster;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** native_baby_zombie_arms (see BabyZombieArms). */
@Mixin(AbstractZombieModel.class)
public abstract class AbstractZombieModelBabyArmsMixin {
    @WrapOperation(method = "setupAnim(Lnet/minecraft/world/entity/monster/Monster;FFFFF)V", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/model/AnimationUtils;animateZombieArms(Lnet/minecraft/client/model/geom/ModelPart;Lnet/minecraft/client/model/geom/ModelPart;ZFF)V"))
    private void vbp$babyArms(ModelPart leftArm, ModelPart rightArm, boolean aggressive, float attackTime, float ageInTicks,
                              Operation<Void> original, Monster entity) {
        if (!BabyZombieArms.animate(entity, leftArm, rightArm, attackTime, ageInTicks)) {
            original.call(leftArm, rightArm, aggressive, attackTime, ageInTicks);
        }
    }
}
