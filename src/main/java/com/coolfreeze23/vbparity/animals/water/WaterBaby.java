package com.coolfreeze23.vbparity.animals.water;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityAttachments;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Dolphin;
import net.minecraft.world.entity.animal.Squid;

/**
 * PAS-GW-04: the native 26.2 {@code AgeableWaterCreature} age state (squid, glow squid, dolphin), added to
 * {@code WaterAnimal} by {@code WaterAnimalBabyMixin}. Saved as native {@code Age}, {@code ForcedAge} and {@code AgeLocked}.
 */
public interface WaterBaby {
    /** Native {@code Squid.BABY_DIMENSIONS}. */
    EntityDimensions SQUID_BABY = EntityDimensions.scalable(0.5F, 0.5F).withEyeHeight(0.37F);
    /** Native {@code Dolphin.BABY_SCALE}. */
    float DOLPHIN_BABY_SCALE = 0.65F;

    /** Native {@code Dolphin.BABY_DIMENSIONS}. */
    static EntityDimensions dolphinBaby() {
        return EntityType.DOLPHIN.getDimensions()
            .scale(DOLPHIN_BABY_SCALE)
            .withEyeHeight(0.09375F)
            .withAttachments(EntityAttachments.builder().attach(EntityAttachment.PASSENGER, 0.0F, 0.3125F, 0.0F));
    }

    static boolean on() {
        return ParityConfig.NATIVE_WATER_CREATURE_BABIES.get();
    }

    /** Native {@code canBeABaby()}: the 26.2 AgeableWaterCreature subclasses. */
    static boolean canBeABaby(Entity entity) {
        return entity instanceof Squid || entity instanceof Dolphin;
    }

    /** Native group baby chance: squid and glow squid 0.05, dolphin 0.1. */
    static float babySpawnChance(Entity entity) {
        return entity instanceof Dolphin ? 0.1F : 0.05F;
    }

    int vbp$getAge();

    void vbp$setAge(int age);

    void vbp$ageUp(int seconds, boolean forced);

    int vbp$getForcedAge();

    /** Native {@code AgeableMob.canAgeUp()}. */
    boolean vbp$canAgeUp();
}
