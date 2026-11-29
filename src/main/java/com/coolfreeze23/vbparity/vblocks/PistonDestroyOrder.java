package com.coolfreeze23.vbparity.vblocks;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * VBLK-R01: native pistons destroy blocks with setBlock flag 18, which skips the removal side effects that update
 * neighbours (affectNeighborsAfterRemoval); they run in the final update pass, after the moving pistons exist.
 * 1.21.1 runs onRemove (neighbour updates and block-entity removal together) at once. While a piston destroys the
 * block at {@link #suppressPos}, onRemove only removes the block entity and is recorded; the piston replays the
 * rest in its final pass with {@link #replayPos} set, so the block entity now at that position is kept.
 */
public final class PistonDestroyOrder {
    public static final ThreadLocal<Context> CURRENT = new ThreadLocal<>();

    private PistonDestroyOrder() {
    }

    public static final class Context {
        public final Level level;
        public final Map<BlockPos, BlockState> deferred = new HashMap<>();
        @Nullable
        public BlockPos suppressPos;
        @Nullable
        public BlockPos replayPos;
        @Nullable
        public final Context outer;

        public Context(Level level, @Nullable Context outer) {
            this.level = level;
            this.outer = outer;
        }
    }
}
