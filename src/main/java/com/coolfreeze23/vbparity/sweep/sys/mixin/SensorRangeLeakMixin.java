package com.coolfreeze23.vbparity.sweep.sys.mixin;

import com.coolfreeze23.vbparity.ai.AiParity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.sensing.Sensor;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * p3-ai AI-MNT-D3 "sensor-range leak", reproduced as native (26.2 {@code Sensor.tick} ->
 * {@code updateTargetingConditionRanges}): before each scan, a sensor sets the range of the six shared static targeting
 * conditions to its body's follow range. Every later {@code Sensor.isEntityTargetable / isEntityAttackable /
 * isEntityAttackableIgnoringLineOfSight / wasEntityAttackableLastNTicks} test, by any mob, uses that range until the next
 * sensor scan of any mob changes it: lazily evaluated visible-entity memories, piglin and hoglin retaliation when hurt,
 * piglin anger at gold-less players, nautilus anger and the breeze's give-up check all read the range of whichever mob
 * scanned last. 1.21.1 fixed the conditions at 16. Gated by {@code native_sensor_ranges}, with every brain mob's sensors
 * using its follow range.
 */
@Mixin(Sensor.class)
public abstract class SensorRangeLeakMixin {
    @Shadow @Final private static TargetingConditions TARGET_CONDITIONS;
    @Shadow @Final private static TargetingConditions TARGET_CONDITIONS_IGNORE_INVISIBILITY_TESTING;
    @Shadow @Final private static TargetingConditions ATTACK_TARGET_CONDITIONS;
    @Shadow @Final private static TargetingConditions ATTACK_TARGET_CONDITIONS_IGNORE_INVISIBILITY_TESTING;
    @Shadow @Final private static TargetingConditions ATTACK_TARGET_CONDITIONS_IGNORE_LINE_OF_SIGHT;
    @Shadow @Final private static TargetingConditions ATTACK_TARGET_CONDITIONS_IGNORE_INVISIBILITY_AND_LINE_OF_SIGHT;

    @Inject(method = "tick", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/ai/sensing/Sensor;doTick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;)V"))
    private void vbp$updateTargetingConditionRanges(ServerLevel level, LivingEntity body, CallbackInfo ci) {
        // switch off: back to the fixed 1.21.1 range (also undoes a range left by an earlier scan)
        vbp$setRanges(ParityConfig.on(ParityConfig.NATIVE_SENSOR_RANGES) ? AiParity.followRange(body) : 16.0);
    }

    @org.spongepowered.asm.mixin.Unique
    private static void vbp$setRanges(double range) {
        TARGET_CONDITIONS.range(range);
        TARGET_CONDITIONS_IGNORE_INVISIBILITY_TESTING.range(range);
        ATTACK_TARGET_CONDITIONS.range(range);
        ATTACK_TARGET_CONDITIONS_IGNORE_INVISIBILITY_TESTING.range(range);
        ATTACK_TARGET_CONDITIONS_IGNORE_LINE_OF_SIGHT.range(range);
        ATTACK_TARGET_CONDITIONS_IGNORE_INVISIBILITY_AND_LINE_OF_SIGHT.range(range);
    }
}
