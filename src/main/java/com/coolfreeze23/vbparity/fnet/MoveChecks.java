package com.coolfreeze23.vbparity.fnet;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * FIN-SERVER-33: native {@code ServerGamePacketListenerImpl.isEntityCollidingWithAnythingNew}, used for players and
 * vehicles. Block shapes come from {@code getPreMoveCollisions}: the entity's collision context at its height before the
 * move (1.21.1 used the context at the moved height), with no world-border shape; then any shape the new box touches
 * that the old box did not counts as a new collision.
 */
public final class MoveChecks {
    private MoveChecks() {
    }

    public static boolean on() {
        return ParityConfig.on(ParityConfig.NATIVE_MOVE_CHECKS);
    }

    public static boolean collidingWithAnythingNew(LevelReader level, Entity entity, AABB oldBox, double x, double y, double z) {
        AABB newBox = entity.getBoundingBox().move(x - entity.getX(), y - entity.getY(), z - entity.getZ()).deflate(1.0E-5F);
        VoxelShape oldShape = Shapes.create(oldBox.deflate(1.0E-5F));
        List<VoxelShape> entityShapes = level.getEntityCollisions(entity, newBox);
        for (VoxelShape shape : entityShapes) {
            if (!Shapes.joinIsNotEmpty(shape, oldShape, BooleanOp.AND)) {
                return true;
            }
        }
        // native getBlockCollisionsFromContext(CollisionContext.withPosition(entity, oldBox bottom), newBox)
        CollisionContext context = new PreMoveCollisionContext(entity, oldBox.minY);
        VoxelShape boxShape = Shapes.create(newBox);
        int minX = Mth.floor(newBox.minX - 1.0E-7) - 1;
        int maxX = Mth.floor(newBox.maxX + 1.0E-7) + 1;
        int minY = Mth.floor(newBox.minY - 1.0E-7) - 1;
        int maxY = Mth.floor(newBox.maxY + 1.0E-7) + 1;
        int minZ = Mth.floor(newBox.minZ - 1.0E-7) - 1;
        int maxZ = Mth.floor(newBox.maxZ + 1.0E-7) + 1;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int bx = minX; bx <= maxX; bx++) {
            for (int bz = minZ; bz <= maxZ; bz++) {
                BlockGetter chunk = level.getChunkForCollisions(SectionPos.blockToSectionCoord(bx), SectionPos.blockToSectionCoord(bz));
                if (chunk == null) {
                    continue;
                }
                for (int by = minY; by <= maxY; by++) {
                    // BlockCollisions' Cursor3D type: how many axes sit on the outer layer
                    int type = (bx == minX || bx == maxX ? 1 : 0) + (by == minY || by == maxY ? 1 : 0) + (bz == minZ || bz == maxZ ? 1 : 0);
                    if (type == 3) {
                        continue;
                    }
                    pos.set(bx, by, bz);
                    BlockState state = chunk.getBlockState(pos);
                    if (type == 1 && !state.hasLargeCollisionShape() || type == 2 && !state.is(Blocks.MOVING_PISTON)) {
                        continue;
                    }
                    VoxelShape shape = state.getCollisionShape(level, pos, context);
                    VoxelShape moved;
                    if (shape == Shapes.block()) {
                        if (!newBox.intersects(bx, by, bz, bx + 1.0, by + 1.0, bz + 1.0)) {
                            continue;
                        }
                        moved = shape.move(bx, by, bz);
                    } else {
                        moved = shape.move(bx, by, bz);
                        if (moved.isEmpty() || !Shapes.joinIsNotEmpty(moved, boxShape, BooleanOp.AND)) {
                            continue;
                        }
                    }
                    if (!Shapes.joinIsNotEmpty(moved, oldShape, BooleanOp.AND)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
