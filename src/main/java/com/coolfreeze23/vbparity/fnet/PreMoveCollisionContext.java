package com.coolfreeze23.vbparity.fnet;

import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.EntityCollisionContext;

/**
 * Native {@code CollisionContext.withPosition(entity, y)}: the entity's collision context with its bottom at a given
 * height (the height before the move), so position-dependent block shapes (scaffolding, powder snow and the like) are
 * evaluated where the entity came from.
 */
final class PreMoveCollisionContext extends EntityCollisionContext {
    PreMoveCollisionContext(Entity entity, double bottom) {
        super(entity.isDescending(), bottom,
            entity instanceof LivingEntity living ? living.getMainHandItem() : ItemStack.EMPTY,
            fluidPredicate(entity),
            entity);
    }

    private static Predicate<FluidState> fluidPredicate(Entity entity) {
        if (entity instanceof LivingEntity living) {
            return living::canStandOnFluid;
        }
        return fluid -> false;
    }
}
