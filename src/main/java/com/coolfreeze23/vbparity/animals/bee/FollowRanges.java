package com.coolfreeze23.vbparity.animals.bee;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.animal.horse.Llama;

/**
 * PAS-DS-02: native bees, allays, llamas and trader llamas have the default follow range 16 and keep their old reach as a
 * navigation {@code requiredPathLength} (48 / 48 / 40). The attribute default is registration-time, so the base value is
 * switched per mob: only an exact 1.21.1 default (48 / 40) becomes 16, and back when the switch is off, so saves load
 * both ways.
 */
public final class FollowRanges {
    public static final double NATIVE = 16.0;

    private FollowRanges() {
    }

    /** The 1.21.1 default follow range, or 0 for mobs this does not touch. */
    public static double legacy(LivingEntity entity) {
        if (entity instanceof Bee || entity instanceof Allay) {
            return 48.0;
        }
        return entity instanceof Llama ? 40.0 : 0.0;
    }

    /** Native {@code PathNavigation.requiredPathLength} for this mob while the switch is on, else 0. */
    public static float requiredPathLength(Mob mob) {
        if (mob instanceof Villager) {
            // PAS-VB-05: native villagers call setRequiredPathLength(48).
            return ParityConfig.nativeVillagerFollowRange() ? 48.0F : 0.0F;
        }
        return ParityConfig.NATIVE_FOLLOW_RANGES.get() ? (float) legacy(mob) : 0.0F;
    }

    public static void apply(LivingEntity entity) {
        double legacy = legacy(entity);
        if (legacy == 0.0) {
            return;
        }
        AttributeInstance range = entity.getAttribute(Attributes.FOLLOW_RANGE);
        if (range == null) {
            return;
        }
        boolean on = ParityConfig.NATIVE_FOLLOW_RANGES.get();
        if (on && range.getBaseValue() == legacy) {
            range.setBaseValue(NATIVE);
        } else if (!on && range.getBaseValue() == NATIVE) {
            range.setBaseValue(legacy);
        }
    }
}
