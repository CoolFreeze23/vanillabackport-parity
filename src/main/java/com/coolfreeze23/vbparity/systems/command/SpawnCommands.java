package com.coolfreeze23.vbparity.systems.command;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.command.mixin.SetSpawnCommandInvoker;
import com.coolfreeze23.vbparity.systems.command.mixin.SetWorldSpawnCommandInvoker;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.CommandNode;
import java.lang.reflect.Field;
import java.util.Collection;
import java.util.Collections;
import java.util.function.Predicate;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.commands.arguments.coordinates.Coordinates;
import net.minecraft.commands.arguments.coordinates.RotationArgument;
import net.minecraft.commands.arguments.coordinates.WorldCoordinates;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec2;

/**
 * SYS-25: native {@code /setworldspawn [pos [rotation]]} and {@code /spawnpoint [targets [pos [rotation]]]}. The rotation
 * is yaw and pitch, the world spawn can be set in any dimension, and the pitch is kept with the spawn point. With the
 * switch off the 1.21.1 {@code angle} argument and behaviour come back.
 */
public final class SpawnCommands {
    /** Native {@code WorldCoordinates.ZERO_ROTATION}. */
    private static final Coordinates ZERO_ROTATION = WorldCoordinates.absolute(new Vec2(0.0F, 0.0F));

    private SpawnCommands() {
    }

    static boolean on() {
        return ParityConfig.NATIVE_SPAWN_ROTATION.get();
    }

    static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        // Merging into the 1.21.1 nodes replaces their executors; the new rotation node sits next to the old angle node.
        dispatcher.register(Commands.literal("setworldspawn")
            .executes(c -> setWorldSpawn(c.getSource(), BlockPos.containing(c.getSource().getPosition()), ZERO_ROTATION))
            .then(Commands.argument("pos", BlockPosArgument.blockPos())
                .executes(c -> setWorldSpawn(c.getSource(), BlockPosArgument.getSpawnablePos(c, "pos"), ZERO_ROTATION))
                .then(Commands.argument("rotation", RotationArgument.rotation()).requires(s -> on())
                    .executes(c -> setWorldSpawn(c.getSource(), BlockPosArgument.getSpawnablePos(c, "pos"), RotationArgument.getRotation(c, "rotation"))))));
        dispatcher.register(Commands.literal("spawnpoint")
            .executes(c -> setSpawn(c.getSource(), Collections.singleton(c.getSource().getPlayerOrException()),
                BlockPos.containing(c.getSource().getPosition()), ZERO_ROTATION))
            .then(Commands.argument("targets", EntityArgument.players())
                .executes(c -> setSpawn(c.getSource(), EntityArgument.getPlayers(c, "targets"), BlockPos.containing(c.getSource().getPosition()),
                    ZERO_ROTATION))
                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                    .executes(c -> setSpawn(c.getSource(), EntityArgument.getPlayers(c, "targets"), BlockPosArgument.getSpawnablePos(c, "pos"),
                        ZERO_ROTATION))
                    .then(Commands.argument("rotation", RotationArgument.rotation()).requires(s -> on())
                        .executes(c -> setSpawn(c.getSource(), EntityArgument.getPlayers(c, "targets"), BlockPosArgument.getSpawnablePos(c, "pos"),
                            RotationArgument.getRotation(c, "rotation")))))));
        gate(NativeCommands.child(dispatcher.getRoot(), "setworldspawn", "pos", "angle"), s -> !on());
        gate(NativeCommands.child(dispatcher.getRoot(), "spawnpoint", "targets", "pos", "angle"), s -> !on());
    }

    /** Adds a condition to a node's requirement (brigadier keeps it in a private final field). */
    @SuppressWarnings("unchecked")
    static void gate(CommandNode<CommandSourceStack> node, Predicate<CommandSourceStack> extra) {
        if (node == null) {
            VBParity.LOG.warn("Command node to gate not found");
            return;
        }
        try {
            Field field = CommandNode.class.getDeclaredField("requirement");
            field.setAccessible(true);
            Predicate<CommandSourceStack> original = (Predicate<CommandSourceStack>) field.get(node);
            field.set(node, original.and(extra));
        } catch (ReflectiveOperationException e) {
            VBParity.LOG.warn("Could not gate command node {}", node.getName(), e);
        }
    }

    private static int setWorldSpawn(CommandSourceStack source, BlockPos pos, Coordinates rotation) {
        if (!on()) {
            return SetWorldSpawnCommandInvoker.vbp$setSpawn(source, pos, 0.0F);
        }
        ServerLevel level = source.getLevel();
        Vec2 rot = rotation.getRotation(source);
        float yaw = rot.y;
        float pitch = rot.x;
        WorldSpawn.set(level, pos, yaw, pitch);
        WorldSpawn.RespawnData data = WorldSpawn.get(level.getServer());
        source.sendSuccess(() -> Component.translatable("commands.setworldspawn.success",
            pos.getX(), pos.getY(), pos.getZ(), data.yaw(), data.pitch(), level.dimension().location().toString()), true);
        return 1;
    }

    private static int setSpawn(CommandSourceStack source, Collection<ServerPlayer> targets, BlockPos pos, Coordinates rotation) {
        if (!on()) {
            return SetSpawnCommandInvoker.vbp$setSpawn(source, targets, pos, 0.0F);
        }
        ResourceKey<Level> dimension = source.getLevel().dimension();
        Vec2 rot = rotation.getRotation(source);
        float yaw = Mth.wrapDegrees(rot.y);
        float pitch = Mth.clamp(rot.x, -90.0F, 90.0F);
        for (ServerPlayer target : targets) {
            RespawnPitch.setRespawnPosition(target, dimension, pos, yaw, pitch, true, false);
        }
        String dimensionName = dimension.location().toString();
        if (targets.size() == 1) {
            source.sendSuccess(() -> Component.translatable("commands.spawnpoint.success.single",
                pos.getX(), pos.getY(), pos.getZ(), yaw, pitch, dimensionName, targets.iterator().next().getDisplayName()), true);
        } else {
            source.sendSuccess(() -> Component.translatable("commands.spawnpoint.success.multiple",
                pos.getX(), pos.getY(), pos.getZ(), yaw, pitch, dimensionName, targets.size()), true);
        }
        return targets.size();
    }
}
