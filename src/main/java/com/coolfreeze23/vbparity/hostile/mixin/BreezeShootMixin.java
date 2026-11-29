package com.coolfreeze23.vbparity.hostile.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.breeze.Breeze;
import net.minecraft.world.entity.monster.breeze.Shoot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * HOS-P05 and HOS-P06: the current game's breeze fires every time its charge ends (no 60-degree facing check, which
 * wasted the shot), also at 2 blocks or closer, and aims from its firing height {@code y + height / 2 + 0.3}.
 */
@Mixin(Shoot.class)
public abstract class BreezeShootMixin {
    @ModifyExpressionValue(method = "tick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/monster/breeze/Breeze;J)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/breeze/Shoot;isFacingTarget(Lnet/minecraft/world/entity/monster/breeze/Breeze;Lnet/minecraft/world/entity/LivingEntity;)Z"))
    private boolean vbp$alwaysFire(boolean facing) {
        return facing || ParityConfig.NATIVE_BREEZE_SHOOT.get();
    }

    @WrapOperation(method = "tick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/monster/breeze/Breeze;J)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/breeze/Breeze;getY(D)D"))
    private double vbp$firingHeight(Breeze breeze, double scale, Operation<Double> original) {
        return ParityConfig.NATIVE_BREEZE_SHOOT.get() ? breeze.getY() + breeze.getBbHeight() / 2.0F + 0.3F : original.call(breeze, scale);
    }

    @Inject(method = "isTargetWithinRange", at = @At("HEAD"), cancellable = true)
    private static void vbp$noMinimumRange(Breeze breeze, LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
        if (ParityConfig.NATIVE_BREEZE_SHOOT.get()) {
            cir.setReturnValue(breeze.position().distanceToSqr(target.position()) < 256.0);
        }
    }
}
