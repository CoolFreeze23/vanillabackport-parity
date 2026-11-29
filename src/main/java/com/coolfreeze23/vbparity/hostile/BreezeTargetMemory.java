package com.coolfreeze23.vbparity.hostile;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.sensing.Sensor;
import net.minecraft.world.entity.monster.breeze.Breeze;

/**
 * HOS-P07: the current game's breeze stop-attacking test, {@code Sensor.wasEntityAttackableLastNTicks(body, 100).negate()}:
 * a target stays valid for 100 checks after it was last attackable. The switch is read at each check; off, the
 * 1.21.1 predicate decides.
 */
public final class BreezeTargetMemory {
    private static final java.util.Map<Breeze, Predicate<LivingEntity>> BUILT = new com.google.common.collect.MapMaker().weakKeys().makeMap();

    private BreezeTargetMemory() {
    }

    /** The predicate the breeze's brain uses, if it was built here. */
    public static Predicate<LivingEntity> of(Breeze breeze) {
        return BUILT.get(breeze);
    }

    /** The "stop attacking" predicate for one breeze's brain. */
    public static Predicate<LivingEntity> stopAttacking(Breeze breeze, Predicate<LivingEntity> original) {
        AtomicInteger positivesLeft = new AtomicInteger(0);
        Predicate<LivingEntity> predicate = target -> {
            if (!ParityConfig.NATIVE_BREEZE_TARGET_MEMORY.get()) {
                return original.test(target);
            }
            if (Sensor.isEntityAttackable(breeze, target)) {
                positivesLeft.set(100);
                return false;
            }
            return positivesLeft.decrementAndGet() < 0;
        };
        BUILT.put(breeze, predicate);
        return predicate;
    }
}
