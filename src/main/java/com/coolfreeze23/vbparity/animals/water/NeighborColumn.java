package com.coolfreeze23.vbparity.animals.water;

import java.util.Iterator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Port of native 26.2 {@code BlockPos.neighborColumn}: the start column bottom-up, then the north, east, south and
 * west columns (no diagonals). Each iterator reuses one mutable position.
 */
public final class NeighborColumn implements Iterable<BlockPos> {
    private static final int[][] STEPS = {
        {0, 0},
        {Direction.NORTH.getStepX(), Direction.NORTH.getStepZ()},
        {Direction.EAST.getStepX(), Direction.EAST.getStepZ()},
        {Direction.SOUTH.getStepX(), Direction.SOUTH.getStepZ()},
        {Direction.WEST.getStepX(), Direction.WEST.getStepZ()}
    };

    private final int startX;
    private final int startY;
    private final int startZ;
    private final int yDirection;
    private final int height;

    public NeighborColumn(int startX, int startY, int startZ, int endY) {
        this.startX = startX;
        this.startY = startY;
        this.startZ = startZ;
        this.yDirection = endY > startY ? 1 : -1;
        this.height = Math.abs(endY - startY) + 1;
    }

    @Override
    public Iterator<BlockPos> iterator() {
        return new Cursor(this);
    }

    private static final class Cursor implements Iterator<BlockPos> {
        private final NeighborColumn column;
        private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        private final int stepCount;
        private int index;

        private Cursor(NeighborColumn column) {
            this.column = column;
            this.stepCount = STEPS.length * column.height;
        }

        @Override
        public boolean hasNext() {
            return this.index < this.stepCount;
        }

        @Override
        public BlockPos next() {
            int y = this.index % this.column.height;
            int[] step = STEPS[this.index / this.column.height];
            this.index++;
            return this.cursor.set(
                this.column.startX + step[0], this.column.startY + y * this.column.yDirection, this.column.startZ + step[1]
            );
        }
    }
}
