package com.coolfreeze23.vbparity.rng.mixin.client;

import com.coolfreeze23.vbparity.rng.client.BabyZombieArms;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.model.ZombieVillagerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.monster.Zombie;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** native_baby_zombie_arms (see BabyZombieArms). */
@Mixin(ZombieVillagerModel.class)
public abstract class ZombieVillagerModelBabyArmsMixin {
    @WrapOperation(method = "setupAnim(Lnet/minecraft/world/entity/monster/Zombie;FFFFF)V", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/model/AnimationUtils;animateZombieArms(Lnet/minecraft/client/model/geom/ModelPart;Lnet/minecraft/client/model/geom/ModelPart;ZFF)V"))
    private void vbp$babyArms(ModelPart leftArm, ModelPart rightArm, boolean aggressive, float attackTime, float ageInTicks,
                              Operation<Void> original, Zombie entity) {
        if (!BabyZombieArms.animate(entity, leftArm, rightArm, attackTime, ageInTicks)) {
            original.call(leftArm, rightArm, aggressive, attackTime, ageInTicks);
        }
    }
}
