package com.coolfreeze23.vbparity.vblocks;

import com.google.common.collect.AbstractIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Port of native 26.2 BlockGetter.forEachBlockIntersectedBetween (with addCollisionsAlongTravel and
 * getFurthestCorner), BlockPos.betweenCornersInDirection, Direction.axisStepOrder and AABB.collidedAlongVector,
 * which 1.21.1 lacks (VBLK-X01).
 */
public final class InsideBlockPath {
    private static final List<Direction.Axis> YXZ = List.of(Direction.Axis.Y, Direction.Axis.X, Direction.Axis.Z);
    private static final List<Direction.Axis> YZX = List.of(Direction.Axis.Y, Direction.Axis.Z, Direction.Axis.X);

    private InsideBlockPath() {
    }

    @FunctionalInterface
    public interface BlockStepVisitor {
        boolean visit(BlockPos pos, int iteration);
    }

    /** Native Direction.axisStepOrder. */
    public static List<Direction.Axis> axisStepOrder(Vec3 movement) {
        return Math.abs(movement.x) < Math.abs(movement.z) ? YZX : YXZ;
    }

    /** Native Vec3.relative(Direction, double) for a positive axis direction. */
    public static Vec3 relative(Vec3 pos, Direction.Axis axis, double distance) {
        return switch (axis) {
            case X -> new Vec3(pos.x + distance, pos.y, pos.z);
            case Y -> new Vec3(pos.x, pos.y + distance, pos.z);
            case Z -> new Vec3(pos.x, pos.y, pos.z + distance);
        };
    }

    public static double get(Vec3 v, Direction.Axis axis) {
        return axis.choose(v.x, v.y, v.z);
    }

    /** Native BlockGetter.forEachBlockIntersectedBetween. */
    public static boolean forEachBlockIntersectedBetween(Vec3 from, Vec3 to, AABB aabbAtTarget, BlockStepVisitor visitor) {
        Vec3 travel = to.subtract(from);
        if (travel.lengthSqr() < Mth.square(1.0E-5F)) {
            int minX = Mth.floor(aabbAtTarget.minX);
            int minY = Mth.floor(aabbAtTarget.minY);
            int minZ = Mth.floor(aabbAtTarget.minZ);
            int maxX = Mth.floor(aabbAtTarget.maxX);
            int maxY = Mth.floor(aabbAtTarget.maxY);
            int maxZ = Mth.floor(aabbAtTarget.maxZ);
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            // BlockPos.betweenClosed order: x fastest, then y, then z.
            for (int z = minZ; z <= maxZ; z++) {
                for (int y = minY; y <= maxY; y++) {
                    for (int x = minX; x <= maxX; x++) {
                        if (!visitor.visit(cursor.set(x, y, z), 0)) {
                            return false;
                        }
                    }
                }
            }
            return true;
        }
        LongSet visitedBlocks = new LongOpenHashSet();
        for (BlockPos pos : betweenCornersInDirection(aabbAtTarget.move(travel.scale(-1.0)), travel)) {
            if (!visitor.visit(pos, 0)) {
                return false;
            }
            visitedBlocks.add(pos.asLong());
        }
        int iterations = addCollisionsAlongTravel(visitedBlocks, travel, aabbAtTarget, visitor);
        if (iterations < 0) {
            return false;
        }
        for (BlockPos pos : betweenCornersInDirection(aabbAtTarget, travel)) {
            if (visitedBlocks.add(pos.asLong()) && !visitor.visit(pos, iterations + 1)) {
                return false;
            }
        }
        return true;
    }

    private static int addCollisionsAlongTravel(LongSet visitedBlocks, Vec3 deltaMove, AABB aabbAtTarget, BlockStepVisitor visitor) {
        double boxSizeX = aabbAtTarget.getXsize();
        double boxSizeY = aabbAtTarget.getYsize();
        double boxSizeZ = aabbAtTarget.getZsize();
        Vec3i cornerDir = getFurthestCorner(deltaMove);
        Vec3 toCenter = aabbAtTarget.getCenter();
        Vec3 toCorner = new Vec3(
            toCenter.x() + boxSizeX * 0.5 * cornerDir.getX(), toCenter.y() + boxSizeY * 0.5 * cornerDir.getY(), toCenter.z() + boxSizeZ * 0.5 * cornerDir.getZ()
        );
        Vec3 fromCorner = toCorner.subtract(deltaMove);
        int cornerVisitedBlockX = Mth.floor(fromCorner.x);
        int cornerVisitedBlockY = Mth.floor(fromCorner.y);
        int cornerVisitedBlockZ = Mth.floor(fromCorner.z);
        int signX = Mth.sign(deltaMove.x);
        int signY = Mth.sign(deltaMove.y);
        int signZ = Mth.sign(deltaMove.z);
        double tDeltaX = signX == 0 ? Double.MAX_VALUE : signX / deltaMove.x;
        double tDeltaY = signY == 0 ? Double.MAX_VALUE : signY / deltaMove.y;
        double tDeltaZ = signZ == 0 ? Double.MAX_VALUE : signZ / deltaMove.z;
        double tX = tDeltaX * (signX > 0 ? 1.0 - Mth.frac(fromCorner.x) : Mth.frac(fromCorner.x));
        double tY = tDeltaY * (signY > 0 ? 1.0 - Mth.frac(fromCorner.y) : Mth.frac(fromCorner.y));
        double tZ = tDeltaZ * (signZ > 0 ? 1.0 - Mth.frac(fromCorner.z) : Mth.frac(fromCorner.z));
        int iterations = 0;

        while (tX <= 1.0 || tY <= 1.0 || tZ <= 1.0) {
            if (tX < tY) {
                if (tX < tZ) {
                    cornerVisitedBlockX += signX;
                    tX += tDeltaX;
                } else {
                    cornerVisitedBlockZ += signZ;
                    tZ += tDeltaZ;
                }
            } else if (tY < tZ) {
                cornerVisitedBlockY += signY;
                tY += tDeltaY;
            } else {
                cornerVisitedBlockZ += signZ;
                tZ += tDeltaZ;
            }

            Optional<Vec3> hitPointOpt = new AABB(
                cornerVisitedBlockX, cornerVisitedBlockY, cornerVisitedBlockZ,
                cornerVisitedBlockX + 1, cornerVisitedBlockY + 1, cornerVisitedBlockZ + 1
            ).clip(fromCorner, toCorner);
            if (hitPointOpt.isPresent()) {
                iterations++;
                Vec3 hitPoint = hitPointOpt.get();
                double cornerHitX = Mth.clamp(hitPoint.x, cornerVisitedBlockX + 1.0E-5F, cornerVisitedBlockX + 1.0 - 1.0E-5F);
                double cornerHitY = Mth.clamp(hitPoint.y, cornerVisitedBlockY + 1.0E-5F, cornerVisitedBlockY + 1.0 - 1.0E-5F);
                double cornerHitZ = Mth.clamp(hitPoint.z, cornerVisitedBlockZ + 1.0E-5F, cornerVisitedBlockZ + 1.0 - 1.0E-5F);
                int oppositeCornerX = Mth.floor(cornerHitX - boxSizeX * cornerDir.getX());
                int oppositeCornerY = Mth.floor(cornerHitY - boxSizeY * cornerDir.getY());
                int oppositeCornerZ = Mth.floor(cornerHitZ - boxSizeZ * cornerDir.getZ());
                int currentIteration = iterations;

                for (BlockPos pos : betweenCornersInDirection(
                    cornerVisitedBlockX, cornerVisitedBlockY, cornerVisitedBlockZ, oppositeCornerX, oppositeCornerY, oppositeCornerZ, deltaMove
                )) {
                    if (visitedBlocks.add(pos.asLong()) && !visitor.visit(pos, currentIteration)) {
                        return -1;
                    }
                }
            }
        }

        return iterations;
    }

    private static Vec3i getFurthestCorner(Vec3 direction) {
        double xDot = Math.abs(direction.x);
        double yDot = Math.abs(direction.y);
        double zDot = Math.abs(direction.z);
        int xSign = direction.x >= 0.0 ? 1 : -1;
        int ySign = direction.y >= 0.0 ? 1 : -1;
        int zSign = direction.z >= 0.0 ? 1 : -1;
        if (xDot <= yDot && xDot <= zDot) {
            return new Vec3i(-xSign, -zSign, ySign);
        } else {
            return yDot <= zDot ? new Vec3i(zSign, -ySign, -xSign) : new Vec3i(-ySign, xSign, -zSign);
        }
    }

    /** Native BlockPos.betweenCornersInDirection(AABB, Vec3). */
    public static Iterable<BlockPos> betweenCornersInDirection(AABB aabb, Vec3 direction) {
        return betweenCornersInDirection(
            Mth.floor(aabb.minX), Mth.floor(aabb.minY), Mth.floor(aabb.minZ),
            Mth.floor(aabb.maxX), Mth.floor(aabb.maxY), Mth.floor(aabb.maxZ), direction
        );
    }

    /** Native BlockPos.betweenCornersInDirection(int x6, Vec3). */
    public static Iterable<BlockPos> betweenCornersInDirection(
        int firstCornerX, int firstCornerY, int firstCornerZ, int secondCornerX, int secondCornerY, int secondCornerZ, Vec3 direction
    ) {
        int minCornerX = Math.min(firstCornerX, secondCornerX);
        int minCornerY = Math.min(firstCornerY, secondCornerY);
        int minCornerZ = Math.min(firstCornerZ, secondCornerZ);
        int maxCornerX = Math.max(firstCornerX, secondCornerX);
        int maxCornerY = Math.max(firstCornerY, secondCornerY);
        int maxCornerZ = Math.max(firstCornerZ, secondCornerZ);
        int diffX = maxCornerX - minCornerX;
        int diffY = maxCornerY - minCornerY;
        int diffZ = maxCornerZ - minCornerZ;
        int startCornerX = direction.x >= 0.0 ? minCornerX : maxCornerX;
        int startCornerY = direction.y >= 0.0 ? minCornerY : maxCornerY;
        int startCornerZ = direction.z >= 0.0 ? minCornerZ : maxCornerZ;
        List<Direction.Axis> axes = axisStepOrder(direction);
        Direction.Axis firstVisitAxis = axes.get(0);
        Direction.Axis secondVisitAxis = axes.get(1);
        Direction.Axis thirdVisitAxis = axes.get(2);
        Direction firstVisitDir = get(direction, firstVisitAxis) >= 0.0 ? positive(firstVisitAxis) : negative(firstVisitAxis);
        Direction secondVisitDir = get(direction, secondVisitAxis) >= 0.0 ? positive(secondVisitAxis) : negative(secondVisitAxis);
        Direction thirdVisitDir = get(direction, thirdVisitAxis) >= 0.0 ? positive(thirdVisitAxis) : negative(thirdVisitAxis);
        int firstMax = firstVisitAxis.choose(diffX, diffY, diffZ);
        int secondMax = secondVisitAxis.choose(diffX, diffY, diffZ);
        int thirdMax = thirdVisitAxis.choose(diffX, diffY, diffZ);
        return () -> new AbstractIterator<BlockPos>() {
            private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            private int firstIndex;
            private int secondIndex;
            private int thirdIndex;
            private boolean end;
            private final int firstDirX = firstVisitDir.getStepX();
            private final int firstDirY = firstVisitDir.getStepY();
            private final int firstDirZ = firstVisitDir.getStepZ();
            private final int secondDirX = secondVisitDir.getStepX();
            private final int secondDirY = secondVisitDir.getStepY();
            private final int secondDirZ = secondVisitDir.getStepZ();
            private final int thirdDirX = thirdVisitDir.getStepX();
            private final int thirdDirY = thirdVisitDir.getStepY();
            private final int thirdDirZ = thirdVisitDir.getStepZ();

            @Override
            protected BlockPos computeNext() {
                if (this.end) {
                    return this.endOfData();
                }
                this.cursor.set(
                    startCornerX + this.firstDirX * this.firstIndex + this.secondDirX * this.secondIndex + this.thirdDirX * this.thirdIndex,
                    startCornerY + this.firstDirY * this.firstIndex + this.secondDirY * this.secondIndex + this.thirdDirY * this.thirdIndex,
                    startCornerZ + this.firstDirZ * this.firstIndex + this.secondDirZ * this.secondIndex + this.thirdDirZ * this.thirdIndex
                );
                if (this.thirdIndex < thirdMax) {
                    this.thirdIndex++;
                } else if (this.secondIndex < secondMax) {
                    this.secondIndex++;
                    this.thirdIndex = 0;
                } else if (this.firstIndex < firstMax) {
                    this.firstIndex++;
                    this.thirdIndex = 0;
                    this.secondIndex = 0;
                } else {
                    this.end = true;
                }
                return this.cursor;
            }
        };
    }

    private static Direction positive(Direction.Axis axis) {
        return Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE);
    }

    private static Direction negative(Direction.Axis axis) {
        return Direction.fromAxisAndDirection(axis, Direction.AxisDirection.NEGATIVE);
    }

    private static final net.minecraft.world.phys.shapes.VoxelShape CAULDRON = net.minecraft.world.phys.shapes.Shapes.join(
        net.minecraft.world.phys.shapes.Shapes.block(),
        net.minecraft.world.phys.shapes.Shapes.or(
            net.minecraft.world.level.block.Block.box(0.0, 0.0, 4.0, 16.0, 3.0, 12.0),
            net.minecraft.world.level.block.Block.box(4.0, 0.0, 0.0, 12.0, 3.0, 16.0),
            net.minecraft.world.level.block.Block.box(2.0, 0.0, 2.0, 14.0, 3.0, 14.0),
            net.minecraft.world.level.block.Block.box(2.0, 4.0, 2.0, 14.0, 16.0, 14.0)),
        net.minecraft.world.phys.shapes.BooleanOp.ONLY_FIRST);
    private static final java.util.Map<Double, net.minecraft.world.phys.shapes.VoxelShape> CAULDRON_FILLED = new java.util.concurrent.ConcurrentHashMap<>();

    /** Native cauldron inside shape: Shapes.or(AbstractCauldronBlock.SHAPE, Block.column(12, 4, contentPixels)). */
    public static net.minecraft.world.phys.shapes.VoxelShape cauldronShape(double contentPixels) {
        return CAULDRON_FILLED.computeIfAbsent(contentPixels, h -> net.minecraft.world.phys.shapes.Shapes.or(CAULDRON,
            net.minecraft.world.level.block.Block.box(2.0, 4.0, 2.0, 14.0, h, 14.0)));
    }

    /** Native AABB.collidedAlongVector, called on the entity box at {@code from}. */
    public static boolean collidedAlongVector(AABB box, Vec3 vector, List<AABB> aabbs) {
        Vec3 from = box.getCenter();
        Vec3 to = from.add(vector);
        for (AABB shapePart : aabbs) {
            AABB inflated = shapePart.inflate(box.getXsize() * 0.5 - 1.0E-7, box.getYsize() * 0.5 - 1.0E-7, box.getZsize() * 0.5 - 1.0E-7);
            if (inflated.contains(to) || inflated.contains(from)) {
                return true;
            }
            if (inflated.clip(from, to).isPresent()) {
                return true;
            }
        }
        return false;
    }
}
