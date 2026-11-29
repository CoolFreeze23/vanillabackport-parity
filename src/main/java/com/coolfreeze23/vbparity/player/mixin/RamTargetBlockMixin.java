package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.RamTarget;
import net.minecraft.world.entity.animal.goat.Goat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * VP-DM15: the current game's ram calls applyItemBlocking a second time (with the mobAttack source): a blocking player's
 * shield counts another use and takes another hit if the raw ram damage is 3 or more, and the goat is pushed back again.
 * 1.21.1 only checked whether the ram is blocked.
 */
@Mixin(RamTarget.class)
public abstract class RamTargetBlockMixin {
    @WrapOperation(method = "tick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/animal/goat/Goat;J)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isDamageSourceBlocked(Lnet/minecraft/world/damagesource/DamageSource;)Z"))
    private boolean vbp$secondBlock(LivingEntity target, DamageSource source, Operation<Boolean> original, @Local(argsOnly = true) Goat owner) {
        boolean blocked = original.call(target, source);
        if (blocked && ParityConfig.NATIVE_GOAT_RAM_BLOCK.get()) {
            float damage = (float) owner.getAttributeValue(Attributes.ATTACK_DAMAGE);
            LivingEntityShieldInvoker shield = (LivingEntityShieldInvoker) target;
            shield.vbp$hurtCurrentlyUsedShield(damage);
            shield.vbp$blockUsingShield(owner);
        }
        return blocked;
    }
}
