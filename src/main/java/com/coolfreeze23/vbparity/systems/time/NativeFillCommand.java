package com.coolfreeze23.vbparity.systems.time;

import com.google.common.collect.Lists;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.blocks.BlockInput;
import net.minecraft.commands.arguments.blocks.BlockPredicateArgument;
import net.minecraft.commands.arguments.blocks.BlockStateArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

/**
 * Port of the native 26.2 {@code /fill} command: the {@code strict} mode, the native placement flags and post-placement
 * neighbour updates (NativeBlockPlacement), a {@code long} volume check, and {@code destroy} as an affector that runs
 * before the filter and counts a destroyed block even when nothing is placed.
 */
public final class NativeFillCommand {
    private static final Dynamic2CommandExceptionType ERROR_AREA_TOO_LARGE = new Dynamic2CommandExceptionType(
            (max, count) -> Component.translatableEscape("commands.fill.toobig", max, count));
    public static final BlockInput HOLLOW_CORE = new BlockInput(Blocks.AIR.defaultBlockState(), Collections.emptySet(), null);
    private static final SimpleCommandExceptionType ERROR_FAILED = new SimpleCommandExceptionType(Component.translatable("commands.fill.failed"));

    private NativeFillCommand() {
    }

    @FunctionalInterface
    interface Getter<T> {
        T apply(CommandContext<CommandSourceStack> c) throws CommandSyntaxException;
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext context) {
        dispatcher.register(Commands.literal("fill").requires(s -> s.hasPermission(2))
                .then(Commands.argument("from", BlockPosArgument.blockPos())
                        .then(Commands.argument("to", BlockPosArgument.blockPos())
                                .then(wrapWithMode(Commands.argument("block", BlockStateArgument.block(context)),
                                        c -> BlockPosArgument.getLoadedBlockPos(c, "from"),
                                        c -> BlockPosArgument.getLoadedBlockPos(c, "to"),
                                        c -> BlockStateArgument.getBlock(c, "block"),
                                        c -> null)
                                        .then(Commands.literal("replace")
                                                .executes(c -> fillBlocks(c.getSource(),
                                                        BoundingBox.fromCorners(BlockPosArgument.getLoadedBlockPos(c, "from"), BlockPosArgument.getLoadedBlockPos(c, "to")),
                                                        BlockStateArgument.getBlock(c, "block"), Mode.REPLACE, null, false))
                                                .then(wrapWithMode(Commands.argument("filter", BlockPredicateArgument.blockPredicate(context)),
                                                        c -> BlockPosArgument.getLoadedBlockPos(c, "from"),
                                                        c -> BlockPosArgument.getLoadedBlockPos(c, "to"),
                                                        c -> BlockStateArgument.getBlock(c, "block"),
                                                        c -> BlockPredicateArgument.getBlockPredicate(c, "filter"))))
                                        .then(Commands.literal("keep")
                                                .executes(c -> fillBlocks(c.getSource(),
                                                        BoundingBox.fromCorners(BlockPosArgument.getLoadedBlockPos(c, "from"), BlockPosArgument.getLoadedBlockPos(c, "to")),
                                                        BlockStateArgument.getBlock(c, "block"), Mode.REPLACE,
                                                        b -> b.getLevel().isEmptyBlock(b.getPos()), false)))))));
    }

    private static ArgumentBuilder<CommandSourceStack, ?> wrapWithMode(ArgumentBuilder<CommandSourceStack, ?> builder,
                                                                      Getter<BlockPos> from, Getter<BlockPos> to, Getter<BlockInput> block,
                                                                      Getter<Predicate<BlockInWorld>> filter) {
        return builder
                .executes(c -> fillBlocks(c.getSource(), BoundingBox.fromCorners(from.apply(c), to.apply(c)), block.apply(c), Mode.REPLACE, filter.apply(c), false))
                .then(Commands.literal("outline")
                        .executes(c -> fillBlocks(c.getSource(), BoundingBox.fromCorners(from.apply(c), to.apply(c)), block.apply(c), Mode.OUTLINE, filter.apply(c), false)))
                .then(Commands.literal("hollow")
                        .executes(c -> fillBlocks(c.getSource(), BoundingBox.fromCorners(from.apply(c), to.apply(c)), block.apply(c), Mode.HOLLOW, filter.apply(c), false)))
                .then(Commands.literal("destroy")
                        .executes(c -> fillBlocks(c.getSource(), BoundingBox.fromCorners(from.apply(c), to.apply(c)), block.apply(c), Mode.DESTROY, filter.apply(c), false)))
                .then(Commands.literal("strict")
                        .executes(c -> fillBlocks(c.getSource(), BoundingBox.fromCorners(from.apply(c), to.apply(c)), block.apply(c), Mode.REPLACE, filter.apply(c), true)));
    }

    private record UpdatedPosition(BlockPos pos, BlockState oldState) {
    }

    public static int fillBlocks(CommandSourceStack source, BoundingBox region, BlockInput target, Mode mode,
                          @Nullable Predicate<BlockInWorld> predicate, boolean strict) throws CommandSyntaxException {
        long area = (long) region.getXSpan() * region.getYSpan() * region.getZSpan();
        int limit = source.getLevel().getGameRules().getInt(GameRules.RULE_COMMAND_MODIFICATION_BLOCK_LIMIT);
        if (area > limit) {
            throw ERROR_AREA_TOO_LARGE.create(limit, area);
        }
        ServerLevel level = source.getLevel();
        if (level.isDebug()) {
            throw ERROR_FAILED.create();
        }
        int count = NativeBlockPlacement.call(strict, () -> {
            List<UpdatedPosition> updatePositions = Lists.newArrayList();
            int placed = 0;
            for (BlockPos pos : BlockPos.betweenClosed(region.minX(), region.minY(), region.minZ(), region.maxX(), region.maxY(), region.maxZ())) {
                if (predicate == null || predicate.test(new BlockInWorld(level, pos, true))) {
                    BlockState oldState = level.getBlockState(pos);
                    boolean affected = mode == Mode.DESTROY && level.destroyBlock(pos, true);
                    BlockInput block = mode.filter(region, pos, target);
                    if (block == null) {
                        if (affected) {
                            placed++;
                        }
                    } else if (!NativeBlockPlacement.place(block, level, pos, strict)) {
                        if (affected) {
                            placed++;
                        }
                    } else {
                        if (!strict) {
                            updatePositions.add(new UpdatedPosition(pos.immutable(), oldState));
                        }
                        placed++;
                    }
                }
            }
            for (UpdatedPosition updated : updatePositions) {
                NativeBlockPlacement.finishBlockSet(level, updated.pos, updated.oldState);
            }
            return placed;
        });
        if (count == 0) {
            throw ERROR_FAILED.create();
        }
        int finalCount = count;
        source.sendSuccess(() -> Component.translatable("commands.fill.success", finalCount), true);
        return count;
    }

    public enum Mode {
        REPLACE, OUTLINE, HOLLOW, DESTROY;

        @Nullable
        BlockInput filter(BoundingBox r, BlockPos p, BlockInput b) {
            boolean inside = p.getX() != r.minX() && p.getX() != r.maxX() && p.getY() != r.minY() && p.getY() != r.maxY()
                    && p.getZ() != r.minZ() && p.getZ() != r.maxZ();
            return switch (this) {
                case OUTLINE -> inside ? null : b;
                case HOLLOW -> inside ? HOLLOW_CORE : b;
                default -> b;
            };
        }
    }
}
