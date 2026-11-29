package com.coolfreeze23.vbparity.systems.time;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.TimeArgument;
import net.minecraft.commands.arguments.coordinates.Vec2Argument;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.Vec2;

/**
 * Port of the native 26.2 {@code /worldborder} command: every time argument is a {@code TimeArgument} (game ticks;
 * {@code t}, {@code s} = 20 and {@code d} = 24000 units), the warning time is in ticks, {@code add} adds to the remaining
 * lerp time, and the feedback prints seconds as {@code ticks / 20} with two decimals.
 * <p>
 * 1.21.1 has one world border shared by every dimension (the overworld's; the others follow it scaled), so the command
 * changes that border, as 1.21.1 does. Border sizes then move one step per game tick (see WorldBorderTicks).
 */
public final class NativeWorldBorderCommand {
    private static final SimpleCommandExceptionType ERROR_SAME_CENTER = new SimpleCommandExceptionType(Component.translatable("commands.worldborder.center.failed"));
    private static final SimpleCommandExceptionType ERROR_SAME_SIZE = new SimpleCommandExceptionType(Component.translatable("commands.worldborder.set.failed.nochange"));
    private static final SimpleCommandExceptionType ERROR_TOO_SMALL = new SimpleCommandExceptionType(Component.translatable("commands.worldborder.set.failed.small"));
    private static final SimpleCommandExceptionType ERROR_TOO_BIG = new SimpleCommandExceptionType(
            Component.translatable("commands.worldborder.set.failed.big", 5.999997E7F));
    private static final SimpleCommandExceptionType ERROR_TOO_FAR_OUT = new SimpleCommandExceptionType(
            Component.translatable("commands.worldborder.set.failed.far", 2.9999984E7));
    private static final SimpleCommandExceptionType ERROR_SAME_WARNING_TIME = new SimpleCommandExceptionType(
            Component.translatable("commands.worldborder.warning.time.failed"));
    private static final SimpleCommandExceptionType ERROR_SAME_WARNING_DISTANCE = new SimpleCommandExceptionType(
            Component.translatable("commands.worldborder.warning.distance.failed"));
    private static final SimpleCommandExceptionType ERROR_SAME_DAMAGE_BUFFER = new SimpleCommandExceptionType(
            Component.translatable("commands.worldborder.damage.buffer.failed"));
    private static final SimpleCommandExceptionType ERROR_SAME_DAMAGE_AMOUNT = new SimpleCommandExceptionType(
            Component.translatable("commands.worldborder.damage.amount.failed"));

    private NativeWorldBorderCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("worldborder").requires(s -> s.hasPermission(2))
                .then(Commands.literal("add")
                        .then(Commands.argument("distance", DoubleArgumentType.doubleArg(-5.999997E7F, 5.999997E7F))
                                .executes(c -> setSize(c.getSource(), border(c.getSource()).getSize() + DoubleArgumentType.getDouble(c, "distance"), 0L))
                                .then(Commands.argument("time", TimeArgument.time(0))
                                        .executes(c -> setSize(c.getSource(),
                                                border(c.getSource()).getSize() + DoubleArgumentType.getDouble(c, "distance"),
                                                border(c.getSource()).getLerpRemainingTime() + IntegerArgumentType.getInteger(c, "time"))))))
                .then(Commands.literal("set")
                        .then(Commands.argument("distance", DoubleArgumentType.doubleArg(-5.999997E7F, 5.999997E7F))
                                .executes(c -> setSize(c.getSource(), DoubleArgumentType.getDouble(c, "distance"), 0L))
                                .then(Commands.argument("time", TimeArgument.time(0))
                                        .executes(c -> setSize(c.getSource(), DoubleArgumentType.getDouble(c, "distance"), IntegerArgumentType.getInteger(c, "time"))))))
                .then(Commands.literal("center")
                        .then(Commands.argument("pos", Vec2Argument.vec2())
                                .executes(c -> setCenter(c.getSource(), Vec2Argument.getVec2(c, "pos")))))
                .then(Commands.literal("damage")
                        .then(Commands.literal("amount")
                                .then(Commands.argument("damagePerBlock", FloatArgumentType.floatArg(0.0F))
                                        .executes(c -> setDamageAmount(c.getSource(), FloatArgumentType.getFloat(c, "damagePerBlock")))))
                        .then(Commands.literal("buffer")
                                .then(Commands.argument("distance", FloatArgumentType.floatArg(0.0F))
                                        .executes(c -> setDamageBuffer(c.getSource(), FloatArgumentType.getFloat(c, "distance"))))))
                .then(Commands.literal("get").executes(c -> getSize(c.getSource())))
                .then(Commands.literal("warning")
                        .then(Commands.literal("distance")
                                .then(Commands.argument("distance", IntegerArgumentType.integer(0))
                                        .executes(c -> setWarningDistance(c.getSource(), IntegerArgumentType.getInteger(c, "distance")))))
                        .then(Commands.literal("time")
                                .then(Commands.argument("time", TimeArgument.time(0))
                                        .executes(c -> setWarningTime(c.getSource(), IntegerArgumentType.getInteger(c, "time")))))));
    }

    /** The border the command acts on: the source's dimension with per-dimension borders (WORLD-22), else the overworld's. */
    private static WorldBorder border(CommandSourceStack source) {
        if (com.coolfreeze23.vbparity.vworld.PerDimensionBorder.on()) {
            return source.getLevel().getWorldBorder();
        }
        return source.getServer().overworld().getWorldBorder();
    }

    private static int setDamageBuffer(CommandSourceStack source, float distance) throws CommandSyntaxException {
        WorldBorder border = border(source);
        if (border.getDamageSafeZone() == distance) {
            throw ERROR_SAME_DAMAGE_BUFFER.create();
        }
        border.setDamageSafeZone(distance);
        source.sendSuccess(() -> Component.translatable("commands.worldborder.damage.buffer.success", String.format(Locale.ROOT, "%.2f", distance)), true);
        return (int) distance;
    }

    private static int setDamageAmount(CommandSourceStack source, float damagePerBlock) throws CommandSyntaxException {
        WorldBorder border = border(source);
        if (border.getDamagePerBlock() == damagePerBlock) {
            throw ERROR_SAME_DAMAGE_AMOUNT.create();
        }
        border.setDamagePerBlock(damagePerBlock);
        source.sendSuccess(() -> Component.translatable("commands.worldborder.damage.amount.success", String.format(Locale.ROOT, "%.2f", damagePerBlock)), true);
        return (int) damagePerBlock;
    }

    private static int setWarningTime(CommandSourceStack source, int ticks) throws CommandSyntaxException {
        WorldBorder border = border(source);
        if (border.getWarningTime() == ticks) {
            throw ERROR_SAME_WARNING_TIME.create();
        }
        border.setWarningTime(ticks);
        source.sendSuccess(() -> Component.translatable("commands.worldborder.warning.time.success", formatTicksToSeconds(ticks)), true);
        return ticks;
    }

    private static int setWarningDistance(CommandSourceStack source, int distance) throws CommandSyntaxException {
        WorldBorder border = border(source);
        if (border.getWarningBlocks() == distance) {
            throw ERROR_SAME_WARNING_DISTANCE.create();
        }
        border.setWarningBlocks(distance);
        source.sendSuccess(() -> Component.translatable("commands.worldborder.warning.distance.success", distance), true);
        return distance;
    }

    private static int getSize(CommandSourceStack source) {
        double size = border(source).getSize();
        source.sendSuccess(() -> Component.translatable("commands.worldborder.get", String.format(Locale.ROOT, "%.0f", size)), false);
        return Mth.floor(size + 0.5);
    }

    private static int setCenter(CommandSourceStack source, Vec2 center) throws CommandSyntaxException {
        WorldBorder border = border(source);
        if (border.getCenterX() == center.x && border.getCenterZ() == center.y) {
            throw ERROR_SAME_CENTER.create();
        } else if (!(Math.abs(center.x) > 2.9999984E7) && !(Math.abs(center.y) > 2.9999984E7)) {
            border.setCenter(center.x, center.y);
            source.sendSuccess(() -> Component.translatable("commands.worldborder.center.success",
                    String.format(Locale.ROOT, "%.2f", center.x), String.format(Locale.ROOT, "%.2f", center.y)), true);
            return 0;
        } else {
            throw ERROR_TOO_FAR_OUT.create();
        }
    }

    private static int setSize(CommandSourceStack source, double distance, long ticks) throws CommandSyntaxException {
        WorldBorder border = border(source);
        double current = border.getSize();
        if (current == distance) {
            throw ERROR_SAME_SIZE.create();
        } else if (distance < 1.0) {
            throw ERROR_TOO_SMALL.create();
        } else if (distance > 5.999997E7F) {
            throw ERROR_TOO_BIG.create();
        }
        String formattedDistance = String.format(Locale.ROOT, "%.1f", distance);
        if (ticks > 0L) {
            WorldBorderTicks.lerpInTicks(border, current, distance, ticks);
            if (distance > current) {
                source.sendSuccess(() -> Component.translatable("commands.worldborder.set.grow", formattedDistance, formatTicksToSeconds(ticks)), true);
            } else {
                source.sendSuccess(() -> Component.translatable("commands.worldborder.set.shrink", formattedDistance, formatTicksToSeconds(ticks)), true);
            }
        } else {
            border.setSize(distance);
            source.sendSuccess(() -> Component.translatable("commands.worldborder.set.immediate", formattedDistance), true);
        }
        return (int) (distance - current);
    }

    private static String formatTicksToSeconds(long ticks) {
        return String.format(Locale.ROOT, "%.2f", ticks / 20.0);
    }
}
