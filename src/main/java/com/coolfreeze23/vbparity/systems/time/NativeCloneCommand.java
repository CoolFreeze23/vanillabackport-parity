package com.coolfreeze23.vbparity.systems.time;

import com.google.common.collect.Lists;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.Deque;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.commands.arguments.blocks.BlockPredicateArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

/**
 * Port of the native 26.2 {@code /clone} command: {@code strict} after the destination, native flags
 * ({@code 2 | (strict ? 816 : 0)}, barrier passes with 816), the previous destination state's removal effects replayed
 * after placement (native updateNeighboursOnBlockSet), a {@code long} volume check and the debug-world refusal.
 */
public final class NativeCloneCommand {
    private static final SimpleCommandExceptionType ERROR_OVERLAP = new SimpleCommandExceptionType(Component.translatable("commands.clone.overlap"));
    private static final Dynamic2CommandExceptionType ERROR_AREA_TOO_LARGE = new Dynamic2CommandExceptionType(
            (max, count) -> Component.translatableEscape("commands.clone.toobig", max, count));
    private static final SimpleCommandExceptionType ERROR_FAILED = new SimpleCommandExceptionType(Component.translatable("commands.clone.failed"));
    public static final Predicate<BlockInWorld> FILTER_AIR = b -> !b.getState().isAir();

    private NativeCloneCommand() {
    }

    @FunctionalInterface
    interface Getter<T> {
        T apply(CommandContext<CommandSourceStack> c) throws CommandSyntaxException;
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext context) {
        dispatcher.register(Commands.literal("clone").requires(s -> s.hasPermission(2))
                .then(beginEndDestinationAndModeSuffix(context, c -> c.getSource().getLevel()))
                .then(Commands.literal("from")
                        .then(Commands.argument("sourceDimension", DimensionArgument.dimension())
                                .then(beginEndDestinationAndModeSuffix(context, c -> DimensionArgument.getDimension(c, "sourceDimension"))))));
    }

    private static ArgumentBuilder<CommandSourceStack, ?> beginEndDestinationAndModeSuffix(CommandBuildContext context, Getter<ServerLevel> fromDimension) {
        return Commands.argument("begin", BlockPosArgument.blockPos())
                .then(Commands.argument("end", BlockPosArgument.blockPos())
                        .then(destinationAndStrictSuffix(context, fromDimension, c -> c.getSource().getLevel()))
                        .then(Commands.literal("to")
                                .then(Commands.argument("targetDimension", DimensionArgument.dimension())
                                        .then(destinationAndStrictSuffix(context, fromDimension, c -> DimensionArgument.getDimension(c, "targetDimension"))))));
    }

    private record DimensionAndPosition(ServerLevel dimension, BlockPos position) {
    }

    private static DimensionAndPosition getLoaded(CommandContext<CommandSourceStack> context, ServerLevel level, String name) throws CommandSyntaxException {
        return new DimensionAndPosition(level, BlockPosArgument.getLoadedBlockPos(context, level, name));
    }

    private static ArgumentBuilder<CommandSourceStack, ?> destinationAndStrictSuffix(CommandBuildContext context, Getter<ServerLevel> fromDimension,
                                                                                    Getter<ServerLevel> toDimension) {
        Getter<DimensionAndPosition> begin = c -> getLoaded(c, fromDimension.apply(c), "begin");
        Getter<DimensionAndPosition> end = c -> getLoaded(c, fromDimension.apply(c), "end");
        Getter<DimensionAndPosition> destination = c -> getLoaded(c, toDimension.apply(c), "destination");
        return modeSuffix(context, begin, end, destination, false, Commands.argument("destination", BlockPosArgument.blockPos()))
                .then(modeSuffix(context, begin, end, destination, true, Commands.literal("strict")));
    }

    private static ArgumentBuilder<CommandSourceStack, ?> modeSuffix(CommandBuildContext context, Getter<DimensionAndPosition> begin,
                                                                    Getter<DimensionAndPosition> end, Getter<DimensionAndPosition> destination,
                                                                    boolean strict, ArgumentBuilder<CommandSourceStack, ?> builder) {
        return builder.executes(c -> clone(c.getSource(), begin.apply(c), end.apply(c), destination.apply(c), b -> true, Mode.NORMAL, strict))
                .then(wrapWithCloneMode(begin, end, destination, c -> b -> true, strict, Commands.literal("replace")))
                .then(wrapWithCloneMode(begin, end, destination, c -> FILTER_AIR, strict, Commands.literal("masked")))
                .then(Commands.literal("filtered")
                        .then(wrapWithCloneMode(begin, end, destination, c -> BlockPredicateArgument.getBlockPredicate(c, "filter"), strict,
                                Commands.argument("filter", BlockPredicateArgument.blockPredicate(context)))));
    }

    private static ArgumentBuilder<CommandSourceStack, ?> wrapWithCloneMode(Getter<DimensionAndPosition> begin, Getter<DimensionAndPosition> end,
                                                                           Getter<DimensionAndPosition> destination, Getter<Predicate<BlockInWorld>> filter,
                                                                           boolean strict, ArgumentBuilder<CommandSourceStack, ?> builder) {
        return builder.executes(c -> clone(c.getSource(), begin.apply(c), end.apply(c), destination.apply(c), filter.apply(c), Mode.NORMAL, strict))
                .then(Commands.literal("force")
                        .executes(c -> clone(c.getSource(), begin.apply(c), end.apply(c), destination.apply(c), filter.apply(c), Mode.FORCE, strict)))
                .then(Commands.literal("move")
                        .executes(c -> clone(c.getSource(), begin.apply(c), end.apply(c), destination.apply(c), filter.apply(c), Mode.MOVE, strict)))
                .then(Commands.literal("normal")
                        .executes(c -> clone(c.getSource(), begin.apply(c), end.apply(c), destination.apply(c), filter.apply(c), Mode.NORMAL, strict)));
    }

    private record CloneBlockEntityInfo(CompoundTag tag, DataComponentMap components) {
    }

    private record CloneBlockInfo(BlockPos pos, BlockState state, @Nullable CloneBlockEntityInfo blockEntityInfo, BlockState previousStateAtDestination) {
    }

    private static int clone(CommandSourceStack source, DimensionAndPosition startPosAndDimension, DimensionAndPosition endPosAndDimension,
                             DimensionAndPosition destPosAndDimension, Predicate<BlockInWorld> predicate, Mode mode, boolean strict) throws CommandSyntaxException {
        BlockPos startPos = startPosAndDimension.position();
        BlockPos endPos = endPosAndDimension.position();
        BoundingBox from = BoundingBox.fromCorners(startPos, endPos);
        BlockPos destPos = destPosAndDimension.position();
        BlockPos destEndPos = destPos.offset(from.getLength());
        BoundingBox destinationBox = BoundingBox.fromCorners(destPos, destEndPos);
        ServerLevel fromDimension = startPosAndDimension.dimension();
        ServerLevel toDimension = destPosAndDimension.dimension();
        if (!mode.canOverlap && fromDimension == toDimension && destinationBox.intersects(from)) {
            throw ERROR_OVERLAP.create();
        }
        long area = (long) from.getXSpan() * from.getYSpan() * from.getZSpan();
        int limit = source.getLevel().getGameRules().getInt(GameRules.RULE_COMMAND_MODIFICATION_BLOCK_LIMIT);
        if (area > limit) {
            throw ERROR_AREA_TOO_LARGE.create(limit, area);
        } else if (!fromDimension.hasChunksAt(startPos, endPos) || !toDimension.hasChunksAt(destPos, destEndPos)) {
            throw BlockPosArgument.ERROR_NOT_LOADED.create();
        } else if (toDimension.isDebug()) {
            throw ERROR_FAILED.create();
        }
        List<CloneBlockInfo> solidList = Lists.newArrayList();
        List<CloneBlockInfo> blockEntitiesList = Lists.newArrayList();
        List<CloneBlockInfo> otherBlocksList = Lists.newArrayList();
        Deque<BlockPos> clearBlocksList = Lists.newLinkedList();
        BlockPos offset = new BlockPos(destinationBox.minX() - from.minX(), destinationBox.minY() - from.minY(), destinationBox.minZ() - from.minZ());
        for (int z = from.minZ(); z <= from.maxZ(); z++) {
            for (int y = from.minY(); y <= from.maxY(); y++) {
                for (int x = from.minX(); x <= from.maxX(); x++) {
                    BlockPos sourcePos = new BlockPos(x, y, z);
                    BlockPos destinationPos = sourcePos.offset(offset);
                    BlockInWorld block = new BlockInWorld(fromDimension, sourcePos, false);
                    BlockState blockState = block.getState();
                    if (predicate.test(block)) {
                        BlockEntity blockEntity = fromDimension.getBlockEntity(sourcePos);
                        if (blockEntity != null) {
                            CloneBlockEntityInfo info = new CloneBlockEntityInfo(blockEntity.saveCustomOnly(source.registryAccess()), blockEntity.components());
                            blockEntitiesList.add(new CloneBlockInfo(destinationPos, blockState, info, toDimension.getBlockState(destinationPos)));
                            clearBlocksList.addLast(sourcePos);
                        } else if (!blockState.isSolidRender(fromDimension, sourcePos) && !blockState.isCollisionShapeFullBlock(fromDimension, sourcePos)) {
                            otherBlocksList.add(new CloneBlockInfo(destinationPos, blockState, null, toDimension.getBlockState(destinationPos)));
                            clearBlocksList.addFirst(sourcePos);
                        } else {
                            solidList.add(new CloneBlockInfo(destinationPos, blockState, null, toDimension.getBlockState(destinationPos)));
                            clearBlocksList.addLast(sourcePos);
                        }
                    }
                }
            }
        }
        int defaultFlags = strict ? NativeBlockPlacement.STRICT_FLAGS : 2;
        // Barrier passes are native 816: no onPlace, no removal effects, no block-entity drops.
        if (mode == Mode.MOVE) {
            NativeBlockPlacement.call(true, () -> {
                for (BlockPos pos : clearBlocksList) {
                    NativeBlockPlacement.setBlock(fromDimension, pos, Blocks.BARRIER.defaultBlockState(), NativeBlockPlacement.STRICT_FLAGS, true);
                }
                return 0;
            });
            if (strict) {
                NativeBlockPlacement.call(true, () -> {
                    for (BlockPos pos : clearBlocksList) {
                        NativeBlockPlacement.setBlock(fromDimension, pos, Blocks.AIR.defaultBlockState(), defaultFlags, true);
                    }
                    return 0;
                });
            } else {
                for (BlockPos pos : clearBlocksList) {
                    fromDimension.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
        List<CloneBlockInfo> blockInfoList = Lists.newArrayList();
        blockInfoList.addAll(solidList);
        blockInfoList.addAll(blockEntitiesList);
        blockInfoList.addAll(otherBlocksList);
        List<CloneBlockInfo> reverse = Lists.reverse(blockInfoList);
        int count = NativeBlockPlacement.call(strict, () -> {
            // The destination barrier pass queues the previous states' removal effects (replayed below when not strict).
            boolean previousStrict = NativeBlockPlacement.forceStrictPass();
            for (CloneBlockInfo info : reverse) {
                NativeBlockPlacement.setBlock(toDimension, info.pos, Blocks.BARRIER.defaultBlockState(), NativeBlockPlacement.STRICT_FLAGS, true);
            }
            NativeBlockPlacement.endStrictPass(previousStrict);
            int placed = 0;
            for (CloneBlockInfo info : blockInfoList) {
                if (NativeBlockPlacement.setBlock(toDimension, info.pos, info.state, defaultFlags, false)) {
                    placed++;
                }
            }
            for (CloneBlockInfo info : blockEntitiesList) {
                BlockEntity newBlockEntity = toDimension.getBlockEntity(info.pos);
                if (info.blockEntityInfo != null && newBlockEntity != null) {
                    newBlockEntity.loadCustomOnly(info.blockEntityInfo.tag, toDimension.registryAccess());
                    newBlockEntity.setComponents(info.blockEntityInfo.components);
                    newBlockEntity.setChanged();
                }
                NativeBlockPlacement.setBlock(toDimension, info.pos, info.state, defaultFlags, false);
            }
            if (!strict) {
                for (CloneBlockInfo info : reverse) {
                    NativeBlockPlacement.finishBlockSet(toDimension, info.pos, info.previousStateAtDestination);
                }
            }
            return placed;
        });
        toDimension.getBlockTicks().copyAreaFrom(fromDimension.getBlockTicks(), from, offset);
        if (count == 0) {
            throw ERROR_FAILED.create();
        }
        int finalCount = count;
        source.sendSuccess(() -> Component.translatable("commands.clone.success", finalCount), true);
        return count;
    }

    enum Mode {
        FORCE(true), MOVE(true), NORMAL(false);

        final boolean canOverlap;

        Mode(boolean canOverlap) {
            this.canOverlap = canOverlap;
        }
    }
}
