package com.coolfreeze23.vbparity.animals.ground;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityAttachments;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.animal.Ocelot;
import net.minecraft.world.entity.animal.Panda;
import net.minecraft.world.entity.animal.armadillo.Armadillo;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.animal.horse.AbstractChestedHorse;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.animal.horse.SkeletonHorse;
import net.minecraft.world.entity.monster.Strider;
import org.jetbrains.annotations.Nullable;

/**
 * PAS-DS-06: native 26.2 baby dimensions (box, eye height, passenger point) for the mobs whose babies 1.21.1 still
 * derives from the adult box, and (HOS-Z09/P09/P10) the zombie and piglin families, hoglins and zoglins: one table for
 * native_baby_dimensions. Cow, pig, chicken, sheep, wolf and cat are VARIANTS-13; the zombie horse is MAYHEM; the
 * villager is village's VillagerMixin.
 */
public final class NativeBabyDimensions {
    public static final EntityDimensions ARMADILLO = EntityType.ARMADILLO.getDimensions().scale(0.6F).withEyeHeight(0.21875F);
    public static final EntityDimensions AXOLOTL = of(0.375F, 0.21F, 0.09375F, 0.1875F);
    public static final EntityDimensions CAMEL_STANDING = EntityDimensions.scalable(0.95F, 1.4F).withEyeHeight(1.38F);
    public static final EntityDimensions CAMEL_SITTING = EntityDimensions.scalable(0.95F, 0.425F).withEyeHeight(0.41F);
    public static final EntityDimensions HORSE = passenger(EntityType.HORSE, EntityType.HORSE.getHeight() - 0.125F, 0.0F).scale(0.7F);
    public static final EntityDimensions SKELETON_HORSE = passenger(EntityType.SKELETON_HORSE, EntityType.SKELETON_HORSE.getHeight() - 0.25F, 0.0F).scale(0.7F);
    public static final EntityDimensions LLAMA = passenger(EntityType.LLAMA, EntityType.LLAMA.getHeight() - 0.25F, -0.3F).scale(0.5F);
    public static final EntityDimensions DONKEY = chested(EntityType.DONKEY);
    public static final EntityDimensions MULE = chested(EntityType.MULE);
    public static final EntityDimensions FOX = EntityType.FOX.getDimensions().scale(0.6F).withEyeHeight(0.34375F)
        .withAttachments(EntityAttachments.builder().attach(EntityAttachment.PASSENGER, 0.0F, 0.375F, 0.0F));
    public static final EntityDimensions GOAT = of(0.45F, 0.65F, 0.59375F, 0.53125F);
    public static final EntityDimensions OCELOT = of(0.3F, 0.35F, 0.34375F, 0.3125F);
    public static final EntityDimensions PANDA = EntityType.PANDA.getDimensions().scale(0.5F).withEyeHeight(0.28125F)
        .withAttachments(EntityAttachments.builder().attach(EntityAttachment.PASSENGER, 0.0F, 0.5625F, 0.0F));
    public static final EntityDimensions POLAR_BEAR = of(0.7F, 0.7F, 0.34375F, 0.625F);
    public static final EntityDimensions STRIDER = of(0.45F, 0.85F, 0.4375F, 0.65625F);

    // HOS-Z09 / P09 / P10 (formerly undead.NativeBabyDimensions): zombie and piglin families, hoglin and zoglin.
    public static final EntityDimensions ZOMBIE = humanoid(0.775F, 0.1875F);
    public static final EntityDimensions HUSK = humanoid(0.825F, 0.1875F);
    public static final EntityDimensions ZOMBIE_VILLAGER = humanoid(0.67F, 0.125F);
    public static final EntityDimensions PIGLIN = humanoid(0.78F, 0.1875F);
    public static final EntityDimensions HOGLIN = EntityDimensions.scalable(0.75F, 0.85F)
        .withEyeHeight(0.625F)
        .withAttachments(EntityAttachments.builder().attach(EntityAttachment.PASSENGER, 0.0F, 0.875F, 0.0F));

    private NativeBabyDimensions() {
    }

    public static boolean on() {
        return ParityConfig.on(ParityConfig.NATIVE_BABY_DIMENSIONS);
    }

    private static EntityDimensions of(float width, float height, float eyeHeight, float passengerY) {
        return EntityDimensions.scalable(width, height)
            .withEyeHeight(eyeHeight)
            .withAttachments(EntityAttachments.builder().attach(EntityAttachment.PASSENGER, 0.0F, passengerY, 0.0F));
    }

    private static EntityDimensions passenger(EntityType<?> type, float y, float z) {
        return type.getDimensions().withAttachments(EntityAttachments.builder().attach(EntityAttachment.PASSENGER, 0.0F, y, z));
    }

    private static EntityDimensions chested(EntityType<?> type) {
        return passenger(type, type.getHeight() + 0.03125F, -0.3125F).scale(0.5F);
    }

    /** The native baby box for this mob and pose, or null when native keeps the 1.21.1 one (or it is not a baby). */
    public static EntityDimensions baby(LivingEntity entity, Pose pose) {
        if (!entity.isBaby() || !on()) {
            return null;
        }
        if (entity instanceof Camel) {
            return pose == Pose.SITTING ? CAMEL_SITTING : CAMEL_STANDING;
        }
        if (entity instanceof Goat) {
            return pose == Pose.LONG_JUMPING ? GOAT.scale(0.7F) : GOAT;
        }
        if (entity instanceof Horse) {
            return HORSE;
        }
        if (entity instanceof SkeletonHorse) {
            return SKELETON_HORSE;
        }
        if (entity instanceof Llama) {
            return LLAMA;
        }
        if (entity instanceof AbstractChestedHorse) {
            return entity.getType() == EntityType.MULE ? MULE : entity.getType() == EntityType.DONKEY ? DONKEY : null;
        }
        if (entity instanceof Fox) {
            return FOX;
        }
        if (entity instanceof Panda) {
            return PANDA;
        }
        if (entity instanceof Armadillo) {
            return ARMADILLO;
        }
        if (entity instanceof Axolotl) {
            return AXOLOTL;
        }
        if (entity instanceof Ocelot) {
            return OCELOT;
        }
        if (entity instanceof Strider) {
            return STRIDER;
        }
        return null;
    }

    private static EntityDimensions humanoid(float eyeHeight, float vehicleY) {
        return EntityDimensions.scalable(0.49F, 0.98F)
            .withEyeHeight(eyeHeight)
            .withAttachments(EntityAttachments.builder().attach(EntityAttachment.VEHICLE, 0.0F, vehicleY, 0.0F));
    }

    /** The native baby box of a vanilla type, or null (not a baby, another type, or the switch is off). */
    @Nullable
    public static EntityDimensions of(LivingEntity entity) {
        if (!entity.isBaby() || !on()) {
            return null;
        }
        EntityType<?> type = entity.getType();
        if (type == EntityType.ZOMBIE || type == EntityType.DROWNED) {
            return ZOMBIE;
        } else if (type == EntityType.HUSK) {
            return HUSK;
        } else if (type == EntityType.ZOMBIE_VILLAGER) {
            return ZOMBIE_VILLAGER;
        } else if (type == EntityType.ZOMBIFIED_PIGLIN || type == EntityType.PIGLIN) {
            return PIGLIN;
        } else if (type == EntityType.HOGLIN || type == EntityType.ZOGLIN) {
            return HOGLIN;
        }
        return null;
    }
}
