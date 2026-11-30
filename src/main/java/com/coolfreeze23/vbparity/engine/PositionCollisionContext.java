package com.coolfreeze23.vbparity.engine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * ENG-C07: native {@code PositionCollisionContext} (CollisionContext.positionContext(y)): a context with no entity that is
 * above a shape when {@code y > pos.y + shape.maxY - 1.0E-5F}; never descending, holding nothing, standing on no fluid.
 */
public final class PositionCollisionContext implements CollisionContext {
    /** Set while a particle collides (client thread); read by BlockCollisions in place of the empty context. */
    public static final ThreadLocal<PositionCollisionContext> PARTICLE = new ThreadLocal<>();

    private final double y;

    public PositionCollisionContext(double y) {
        this.y = y;
    }

    @Override
    public boolean isDescending() {
        return false;
    }

    @Override
    public boolean isAbove(VoxelShape shape, BlockPos pos, boolean canAscend) {
        return this.y > pos.getY() + shape.max(Direction.Axis.Y) - 1.0E-5F;
    }

    @Override
    public boolean isHoldingItem(Item item) {
        return false;
    }

    @Override
    public boolean canStandOnFluid(FluidState above, FluidState fluid) {
        return false;
    }
}
