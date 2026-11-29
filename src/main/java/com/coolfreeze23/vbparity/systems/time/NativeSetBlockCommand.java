package com.coolfreeze23.vbparity.systems.time;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.function.Predicate;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.blocks.BlockInput;
import net.minecraft.commands.arguments.blocks.BlockStateArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import org.jetbrains.annotations.Nullable;

/** Port of the native 26.2 {@code /setblock} command ({@code strict}, native flags and neighbour updates, destroy-to-air). */
public final class NativeSetBlockCommand {
    private static final SimpleCommandExceptionType ERROR_FAILED = new SimpleCommandExceptionType(Component.translatable("commands.setblock.failed"));

    private NativeSetBlockCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext context) {
        Predicate<BlockInWorld> filter = b -> b.getLevel().isEmptyBlock(b.getPos());
        dispatcher.register(Commands.literal("setblock").requires(s -> s.hasPermission(2))
                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .then(Commands.argument("block", BlockStateArgument.block(context))
                                .executes(c -> setBlock(c.getSource(), BlockPosArgument.getLoadedBlockPos(c, "pos"), BlockStateArgument.getBlock(c, "block"), false, null, false))
                                .then(Commands.literal("destroy")
                                        .executes(c -> setBlock(c.getSource(), BlockPosArgument.getLoadedBlockPos(c, "pos"), BlockStateArgument.getBlock(c, "block"), true, null, false)))
                                .then(Commands.literal("keep")
                                        .executes(c -> setBlock(c.getSource(), BlockPosArgument.getLoadedBlockPos(c, "pos"), BlockStateArgument.getBlock(c, "block"), false, filter, false)))
                                .then(Commands.literal("replace")
                                        .executes(c -> setBlock(c.getSource(), BlockPosArgument.getLoadedBlockPos(c, "pos"), BlockStateArgument.getBlock(c, "block"), false, null, false)))
                                .then(Commands.literal("strict")
                                        .executes(c -> setBlock(c.getSource(), BlockPosArgument.getLoadedBlockPos(c, "pos"), BlockStateArgument.getBlock(c, "block"), false, null, true))))));
    }

    static int setBlock(CommandSourceStack source, BlockPos pos, BlockInput block, boolean destroy, @Nullable Predicate<BlockInWorld> predicate, boolean strict)
            throws CommandSyntaxException {
        ServerLevel level = source.getLevel();
        if (level.isDebug()) {
            throw ERROR_FAILED.create();
        } else if (predicate != null && !predicate.test(new BlockInWorld(level, pos, true))) {
            throw ERROR_FAILED.create();
        }
        boolean placeNeeded;
        if (destroy) {
            level.destroyBlock(pos, true);
            placeNeeded = !block.getState().isAir() || !level.getBlockState(pos).isAir();
        } else {
            placeNeeded = true;
        }
        BlockState oldState = level.getBlockState(pos);
        boolean ok = NativeBlockPlacement.call(strict, () -> {
            if (placeNeeded && !NativeBlockPlacement.place(block, level, pos, strict)) {
                return false;
            }
            if (!strict) {
                NativeBlockPlacement.finishBlockSet(level, pos, oldState);
            }
            return true;
        });
        if (!ok) {
            throw ERROR_FAILED.create();
        }
        source.sendSuccess(() -> Component.translatable("commands.setblock.success", pos.getX(), pos.getY(), pos.getZ()), true);
        return 1;
    }
}
