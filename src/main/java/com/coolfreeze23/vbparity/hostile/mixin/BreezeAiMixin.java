package com.coolfreeze23.vbparity.hostile.mixin;

import com.coolfreeze23.vbparity.hostile.BreezeTargetMemory;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.function.Predicate;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.breeze.Breeze;
import net.minecraft.world.entity.monster.breeze.BreezeAi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * HOS-P07: the current game's breeze stops attacking only when its target has not been attackable for 100 checks
 * ({@code Sensor.wasEntityAttackableLastNTicks(body, 100)}), not at the first failed check. The switch is read at
 * each check, so turning it off gives the 1.21.1 rule back.
 */
@Mixin(BreezeAi.class)
public abstract class BreezeAiMixin {
    @ModifyArg(method = "initFightActivity", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/ai/behavior/StopAttackingIfTargetInvalid;create(Ljava/util/function/Predicate;)Lnet/minecraft/world/entity/ai/behavior/BehaviorControl;"))
    private static Predicate<LivingEntity> vbp$rememberAttackable(Predicate<LivingEntity> original, @Local(argsOnly = true) Breeze breeze) {
        return BreezeTargetMemory.stopAttacking(breeze, original);
    }
}
