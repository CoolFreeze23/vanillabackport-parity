package com.coolfreeze23.vbparity.engine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Native {@code CollisionGetter.clipIncludingBorder} and {@code WorldBorder.clampVec3ToBound} (ENG-C01, ENG-C04). */
public final class BorderClip {
    private BorderClip() {
    }

    /** A block hit on the world border (native {@code BlockHitResult.isWorldBorderHit()}). */
    public static final class BorderBlockHitResult extends BlockHitResult {
        public BorderBlockHitResult(Vec3 location, Direction direction, BlockPos pos) {
            super(location, direction, pos, false);
        }

        @Override
        public BlockHitResult withDirection(Direction newFace) {
            return new BorderBlockHitResult(this.getLocation(), newFace, this.getBlockPos());
        }

        @Override
        public BlockHitResult withPosition(BlockPos pos) {
            return new BorderBlockHitResult(this.getLocation(), this.getDirection(), pos);
        }
    }

    public static boolean isWorldBorderHit(Object hit) {
        return hit instanceof BorderBlockHitResult;
    }

    public static Vec3 clampVec3ToBound(WorldBorder border, double x, double y, double z) {
        return new Vec3(Mth.clamp(x, border.getMinX(), border.getMaxX() - 1.0E-5F), y, Mth.clamp(z, border.getMinZ(), border.getMaxZ() - 1.0E-5F));
    }

    public static BlockHitResult clipIncludingBorder(Level level, ClipContext context) {
        BlockHitResult hit = level.clip(context);
        WorldBorder border = level.getWorldBorder();
        Vec3 from = context.getFrom();
        Vec3 at = hit.getLocation();
        if (border.isWithinBounds(from.x, from.z) && !border.isWithinBounds(at.x, at.z)) {
            Vec3 delta = at.subtract(from);
            // 1.21.1 Direction.getNearest is native getApproximateNearest
            Direction direction = Direction.getNearest(delta.x, delta.y, delta.z);
            Vec3 clamped = clampVec3ToBound(border, at.x, at.y, at.z);
            return new BorderBlockHitResult(clamped, direction, BlockPos.containing(clamped));
        }
        return hit;
    }
}
