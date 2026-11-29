package com.coolfreeze23.vbparity.hostile.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.Optional;
import net.minecraft.Util;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.LongJumpUtil;
import net.minecraft.world.entity.monster.breeze.Breeze;
import net.minecraft.world.entity.monster.breeze.LongJump;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * HOS-P08: the current game's breeze long jump: out of aggro range beyond its follow range (not a fixed 24), a
 * maximum jump speed of {@code 0.058333334 * follow range} (1.4 at 24), the Jump Boost bonus
 * {@code n.y * jumpBoostPower}, and no long jump while standing in a honey block.
 */
@Mixin(LongJump.class)
public abstract class BreezeLongJumpMixin {
    @Shadow
    @Final
    private static ObjectArrayList<Integer> ALLOWED_ANGLES;

    @Inject(method = "outOfAggroRange", at = @At("HEAD"), cancellable = true)
    private static void vbp$followRange(Breeze breeze, LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
        if (ParityConfig.NATIVE_BREEZE_LONG_JUMP.get()) {
            cir.setReturnValue(!target.closerThan(breeze, breeze.getAttributeValue(Attributes.FOLLOW_RANGE)));
        }
    }

    @Inject(method = "canJumpFromCurrentPosition", at = @At("HEAD"), cancellable = true)
    private static void vbp$notFromHoney(ServerLevel level, Breeze breeze, CallbackInfoReturnable<Boolean> cir) {
        if (ParityConfig.NATIVE_BREEZE_LONG_JUMP.get() && level.getBlockState(breeze.blockPosition()).is(Blocks.HONEY_BLOCK)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "calculateOptimalJumpVector", at = @At("HEAD"), cancellable = true)
    private static void vbp$nativeJumpVector(Breeze body, RandomSource random, Vec3 targetPos, CallbackInfoReturnable<Optional<Vec3>> cir) {
        if (!ParityConfig.NATIVE_BREEZE_LONG_JUMP.get()) {
            return;
        }
        for (int angle : Util.shuffledCopy(ALLOWED_ANGLES, random)) {
            float maxJumpVelocity = 0.058333334F * (float) body.getAttributeValue(Attributes.FOLLOW_RANGE);
            Optional<Vec3> velocityVector = LongJumpUtil.calculateJumpVectorForAngle(body, targetPos, maxJumpVelocity, angle, false);
            if (velocityVector.isPresent()) {
                if (body.hasEffect(MobEffects.JUMP)) {
                    double jumpEffectAmplifier = velocityVector.get().normalize().y * body.getJumpBoostPower();
                    cir.setReturnValue(velocityVector.map(v -> v.add(0.0, jumpEffectAmplifier, 0.0)));
                    return;
                }
                cir.setReturnValue(velocityVector);
                return;
            }
        }
        cir.setReturnValue(Optional.empty());
    }
}
