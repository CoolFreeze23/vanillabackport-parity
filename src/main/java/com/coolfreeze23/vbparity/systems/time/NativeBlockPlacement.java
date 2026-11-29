package com.coolfreeze23.vbparity.systems.time;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.commands.arguments.blocks.BlockInput;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Clearable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import org.jetbrains.annotations.Nullable;

/**
 * SYS-23: native command block placement (26.2 {@code BlockInput.place} with the {@code 2 | (strict ? 816 : 256)} flags,
 * {@code ServerLevel.updateNeighboursOnBlockSet}) on the 1.21.1 engine.
 * <p>
 * 1.21.1 runs a replaced block's removal effects ({@code onRemove}: redstone, rails, buttons and the like updating their
 * neighbours) inside every {@code setBlock}. Natively a command placement without the neighbour flag does not run them
 * there: non-strict commands run them afterwards for each changed position ({@code affectNeighborsAfterRemoval}), followed
 * by the plain neighbour update and the comparator update; strict commands and {@code /place template} never run them.
 * While a placement runs under this class, the neighbour updates that {@code onRemove} asks for are queued per position
 * instead of run, and {@link #finishBlockSet} replays them in native order. Strict placements also skip {@code onPlace}
 * (native {@code UPDATE_SKIP_ON_PLACE}) and neighbour shape updates ({@code UPDATE_KNOWN_SHAPE}).
 * <p>
 * Native skips block-entity removal side effects (flag 256) in fill, setblock and clone, so a replaced container does not
 * drop its items; here that is done by clearing the old block entity when the block changes (1.21.1 cleared it always).
 */
public final class NativeBlockPlacement {
    /** 1.21.1 flags closest to native 816 (UPDATE_SKIP_ALL_SIDEEFFECTS): known shape + suppress drops. */
    public static final int STRICT_FLAGS = 2 | 16 | 32;

    private static final ThreadLocal<Context> CONTEXT = new ThreadLocal<>();

    private NativeBlockPlacement() {
    }

    public static boolean enabled() {
        try {
            return ParityConfig.NATIVE_BLOCK_COMMANDS.get();
        } catch (IllegalStateException notLoaded) {
            return true;
        }
    }

    public static final class Context {
        boolean strict;
        /** Clear a replaced block entity before its onRemove (native flag 256 for nested placements, /place template strict). */
        boolean clearOnRemove;
        final Map<BlockPos, List<Runnable>> queued = new HashMap<>();
        boolean active;
        @Nullable
        BlockPos removing;

        Context(boolean strict) {
            this.strict = strict;
        }
    }

    @Nullable
    public static Context current() {
        Context context = CONTEXT.get();
        return context != null && context.active ? context : null;
    }

    /** Runs a command's placements under a native placement context. */
    public static <T> T run(boolean strict, Supplier<T> body) {
        Context previous = CONTEXT.get();
        Context context = new Context(strict);
        CONTEXT.set(context);
        try {
            return body.get();
        } finally {
            CONTEXT.set(previous);
        }
    }

    public static <T, E extends Exception> T call(boolean strict, ThrowingSupplier<T, E> body) throws E {
        Context previous = CONTEXT.get();
        Context context = new Context(strict);
        CONTEXT.set(context);
        try {
            return body.get();
        } finally {
            CONTEXT.set(previous);
        }
    }

    @FunctionalInterface
    public interface ThrowingSupplier<T, E extends Exception> {
        T get() throws E;
    }

    /** The current context, active or not (the command body). */
    private static Context context() {
        Context context = CONTEXT.get();
        if (context == null) {
            throw new IllegalStateException("No native placement context");
        }
        return context;
    }

    /** Makes the current context strict for one pass (native 816 barrier passes inside a non-strict clone). */
    public static boolean forceStrictPass() {
        Context context = context();
        boolean previous = context.strict;
        context.strict = true;
        return previous;
    }

    public static void endStrictPass(boolean previous) {
        context().strict = previous;
    }

    // ---- hooks from LevelChunk / ServerLevel mixins ----

    /** LevelChunk.setBlockState: whether to run the new state's onPlace. */
    public static boolean skipOnPlace() {
        Context context = current();
        return context != null && context.strict;
    }

    /** Marks the start of a replaced block's onRemove; returns the position to restore with {@link #endRemoval}. */
    @Nullable
    public static BlockPos beginRemoval(BlockPos pos) {
        Context context = current();
        if (context == null) {
            return null;
        }
        BlockPos previous = context.removing;
        context.removing = pos.immutable();
        return previous;
    }

    public static void endRemoval(@Nullable BlockPos previous) {
        Context context = current();
        if (context != null) {
            context.removing = previous;
        }
    }

    /** LevelChunk.setBlockState's onRemove call, run under the context. */
    public static void wrapRemoval(BlockState oldState, net.minecraft.world.level.Level level, BlockPos pos, BlockState newState, Runnable original) {
        Context context = current();
        if (context == null) {
            original.run();
            return;
        }
        if (context.clearOnRemove && oldState.hasBlockEntity() && !oldState.is(newState.getBlock())) {
            Clearable.tryClear(level.getBlockEntity(pos));
        }
        BlockPos previous = beginRemoval(pos);
        try {
            original.run();
        } finally {
            endRemoval(previous);
        }
    }

    /**
     * Runs a whole placement routine (a structure template) with the context active: removal effects are queued and,
     * since nothing replays them, dropped, as native placements without the neighbour flag never run them.
     */
    public static <T, E extends Exception> T callActive(boolean strict, ThrowingSupplier<T, E> body) throws E {
        return call(strict, () -> {
            Context context = context();
            context.clearOnRemove = strict;
            context.active = true;
            try {
                return body.get();
            } finally {
                context.active = false;
            }
        });
    }

    /** ServerLevel neighbour-update entry points: queue the call when it comes from a placement's onRemove. */
    public static boolean capture(Runnable call) {
        Context context = current();
        if (context == null || context.removing == null) {
            return false;
        }
        context.queued.computeIfAbsent(context.removing, k -> new ArrayList<>()).add(call);
        return true;
    }

    // ---- placement helpers used by the command ports ----

    /** Native setBlock with the command flags, under the context (block-entity side effects skipped when the block changes). */
    public static boolean setBlock(ServerLevel level, BlockPos pos, BlockState state, int flags, boolean skipBlockEntitySideEffects) {
        Context context = context();
        if (skipBlockEntitySideEffects) {
            BlockState old = level.getBlockState(pos);
            if (old.hasBlockEntity() && !old.is(state.getBlock())) {
                Clearable.tryClear(level.getBlockEntity(pos));
            }
        }
        context.active = true;
        try {
            return level.setBlock(pos, state, flags);
        } finally {
            context.active = false;
        }
    }

    /** Native BlockInput.place(level, pos, 2 | (strict ? 816 : 256)). */
    public static boolean place(BlockInput input, ServerLevel level, BlockPos pos, boolean strict) {
        BlockState target = input.getState();
        BlockState state = strict ? target : Block.updateFromNeighbourShapes(target, level, pos);
        if (state.isAir()) {
            state = target;
        }
        state = overwriteWithDefinedProperties(input, state);
        boolean affected = setBlock(level, pos, state, strict ? STRICT_FLAGS : 2, true);
        CompoundTag tag = ((com.coolfreeze23.vbparity.systems.time.mixin.BlockInputAccessor) input).vbp$tag();
        if (tag != null) {
            BlockEntity entity = level.getBlockEntity(pos);
            if (entity != null) {
                CompoundTag before = entity.saveWithoutMetadata(level.registryAccess());
                entity.loadWithComponents(tag, level.registryAccess());
                CompoundTag after = entity.saveWithoutMetadata(level.registryAccess());
                if (!after.equals(before)) {
                    affected = true;
                    entity.setChanged();
                    level.getChunkSource().blockChanged(pos);
                }
            }
        }
        return affected;
    }

    private static BlockState overwriteWithDefinedProperties(BlockInput input, BlockState state) {
        BlockState target = input.getState();
        if (state == target) {
            return state;
        }
        for (Property<?> property : input.getDefinedProperties()) {
            state = copyProperty(state, target, property);
        }
        return state;
    }

    private static <T extends Comparable<T>> BlockState copyProperty(BlockState to, BlockState from, Property<T> property) {
        return to.trySetValue(property, from.getValue(property));
    }

    /**
     * Native ServerLevel.updateNeighboursOnBlockSet(pos, oldState): the old state's removal effects (the queued
     * neighbour updates) when the block changed, then the neighbour update for the new block, then comparators.
     */
    public static void finishBlockSet(ServerLevel level, BlockPos pos, BlockState oldState) {
        Context context = context();
        List<Runnable> removal = context.queued.remove(pos);
        BlockState state = level.getBlockState(pos);
        Block newBlock = state.getBlock();
        if (!oldState.is(newBlock) && removal != null) {
            removal.forEach(Runnable::run);
        }
        level.updateNeighborsAt(pos, newBlock);
        if (state.hasAnalogOutputSignal()) {
            level.updateNeighbourForOutputSignal(pos, newBlock);
        }
    }
}
