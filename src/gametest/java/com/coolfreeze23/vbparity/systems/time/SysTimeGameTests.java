package com.coolfreeze23.vbparity.systems.time;

import com.coolfreeze23.vbparity.misc.EndClock;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Dynamic;
import java.util.function.Consumer;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.commands.FillCommand;
import net.minecraft.server.commands.SetBlockCommand;
import net.minecraft.server.commands.TimeCommand;
import net.minecraft.server.commands.WorldBorderCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** SYS-21 world border ticks, SYS-22 world clocks / timelines / time command, SYS-23 strict block commands. */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class SysTimeGameTests {
    private static final String T = "mayhem_small";

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static CommandSourceStack source(ServerLevel level) {
        return level.getServer().createCommandSourceStack().withLevel(level).withPermission(4).withSuppressedOutput();
    }

    private static int run(GameTestHelper helper, String command) {
        return run(helper.getLevel().getServer().getCommands().getDispatcher(), source(helper.getLevel()), command);
    }

    private static int run(CommandDispatcher<CommandSourceStack> dispatcher, CommandSourceStack source, String command) {
        try {
            return dispatcher.execute(command, source);
        } catch (CommandSyntaxException e) {
            throw new GameTestAssertException("/" + command + " failed: " + e.getMessage());
        }
    }

    private static boolean fails(CommandDispatcher<CommandSourceStack> dispatcher, CommandSourceStack source, String command) {
        try {
            dispatcher.execute(command, source);
            return false;
        } catch (CommandSyntaxException e) {
            return true;
        }
    }

    private static boolean fails(GameTestHelper helper, String command) {
        return fails(helper.getLevel().getServer().getCommands().getDispatcher(), source(helper.getLevel()), command);
    }

    private static <T> T withSwitch(ModConfigSpec.BooleanValue value, boolean on, java.util.function.Supplier<T> body) {
        boolean previous = value.get();
        value.set(on);
        try {
            return body.get();
        } finally {
            value.set(previous);
        }
    }

    private static CommandBuildContext buildContext(MinecraftServer server) {
        return CommandBuildContext.simple(server.registryAccess(), server.getWorldData().enabledFeatures());
    }

    /** Runs a body with the overworld day time saved and restored afterwards. */
    private static void keepingDayTime(GameTestHelper helper, Consumer<ServerLevel> body) {
        ServerLevel overworld = helper.getLevel().getServer().overworld();
        long dayTime = overworld.getDayTime();
        try {
            body.accept(overworld);
        } finally {
            overworld.setDayTime(dayTime);
        }
    }

    private static String at(GameTestHelper helper, int x, int y, int z) {
        BlockPos p = helper.absolutePos(new BlockPos(x, y, z));
        return p.getX() + " " + p.getY() + " " + p.getZ();
    }

    // ---------------------------------------------------------------- SYS-22 clocks and timelines

    @GameTest(template = T)
    public static void sys_time_registries_load_native_data(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        check(ServerClocks.exists(server, TimeRegistries.OVERWORLD), "no minecraft:overworld world clock");
        check(ServerClocks.exists(server, TimeRegistries.THE_END), "no minecraft:the_end world clock");
        var timelines = ServerClocks.timelineRegistry(server);
        check(timelines != null && timelines.size() == 4, "expected the 4 native timelines, got " + (timelines == null ? null : timelines.size()));
        var markers = ServerClocks.markers(server, TimeRegistries.OVERWORLD);
        check(markers.get(TimeRegistries.DAY).ticks() == 1000, "day marker should be tick 1000");
        check(markers.get(TimeRegistries.ROLL_VILLAGE_SIEGE).ticks() == 18000, "siege marker should be tick 18000");
        check(ServerClocks.commandTimeMarkers(server, TimeRegistries.OVERWORLD).count() == 4, "day/noon/night/midnight are shown in commands");
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_time_set_marker_moves_forward(GameTestHelper helper) {
        keepingDayTime(helper, overworld -> {
            overworld.setDayTime(5000L);
            int result = run(helper, "time set day");
            check(overworld.getDayTime() == 25000L, "time set day from 5000 should move to the next day marker 25000, got " + overworld.getDayTime());
            check(result == 25000, "result should be the clock total, got " + result);
            run(helper, "time set noon");
            check(overworld.getDayTime() == 30000L, "time set noon from 25000 should give 30000, got " + overworld.getDayTime());
            run(helper, "time set 1234");
            check(overworld.getDayTime() == 1234L, "time set 1234 sets the total ticks");
            check(fails(helper, "time set minecraft:no_such_marker"), "unknown time marker must fail");
        });
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_time_query_time_and_timelines(GameTestHelper helper) {
        keepingDayTime(helper, overworld -> {
            overworld.setDayTime(3 * 24000L + 500L);
            check(run(helper, "time query time") == 72500, "query time = clock total ticks");
            check(run(helper, "time query minecraft:day") == 500, "query day timeline = total % 24000");
            check(run(helper, "time query minecraft:day repetition") == 3, "day repetitions = total / 24000");
            check(run(helper, "time query minecraft:moon") == 72500, "moon timeline period is 192000");
            check(run(helper, "time query minecraft:early_game") == 72500, "early_game has no period");
            check(run(helper, "time query daytime") == 500, "the 1.21.1 query daytime alias still works");
            check(run(helper, "time of minecraft:overworld query time") == 72500, "time of minecraft:overworld");
            check(fails(helper, "time of minecraft:the_end query minecraft:day"), "the day timeline belongs to the overworld clock");
            check(fails(helper, "time of minecraft:no_clock query time"), "unknown clock must fail");
        });
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_time_add_clamps_at_zero(GameTestHelper helper) {
        keepingDayTime(helper, overworld -> {
            overworld.setDayTime(100L);
            int result = run(helper, "time add -500");
            check(overworld.getDayTime() == 0L && result == 0, "native time add clamps at 0 and accepts negative times, got " + overworld.getDayTime());
            run(helper, "time add 1d");
            check(overworld.getDayTime() == 24000L, "time add 1d adds 24000");
        });
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_time_no_default_clock_in_nether(GameTestHelper helper) {
        ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
        check(nether != null, "no nether");
        var dispatcher = helper.getLevel().getServer().getCommands().getDispatcher();
        check(fails(dispatcher, source(nether), "time set 100"), "the Nether has no default clock natively");
        check(!fails(dispatcher, source(nether), "time query gametime"), "time query gametime works everywhere");
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_time_end_clock_set(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        EndClock.Data end = EndClock.data(server);
        long previous = end.totalTicks;
        try {
            run(helper, "time of minecraft:the_end set 77");
            check(end.totalTicks == 77L, "the_end clock is the End clock, got " + end.totalTicks);
            check(run(helper, "time of minecraft:the_end query time") == 77, "query the_end");
        } finally {
            end.totalTicks = previous;
        }
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_time_rate_uses_day_time_rate(GameTestHelper helper) {
        ServerLevel overworld = helper.getLevel().getServer().overworld();
        float previous = overworld.getDayTimePerTick();
        try {
            run(helper, "time rate 2");
            check(overworld.getDayTimePerTick() == 2.0F, "overworld clock rate 2, got " + overworld.getDayTimePerTick());
            run(helper, "time rate 1");
            check(overworld.getDayTimePerTick() < 0.0F, "rate 1 is the exact vanilla mode");
            check(fails(helper, "time rate 0"), "rate below 0.00001 must fail");
        } finally {
            overworld.setDayTimePerTick(previous < 0 ? -1.0F : previous);
        }
        helper.succeed();
    }

    @GameTest(template = T, timeoutTicks = 60)
    public static void sys_time_pause_stops_day_time(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerLevel overworld = server.overworld();
        GameRules.BooleanValue daylight = server.getGameRules().getRule(GameRules.RULE_DAYLIGHT);
        boolean previousRule = daylight.get();
        long previousTime = overworld.getDayTime();
        Runnable restore = () -> {
            ServerClocks.setPaused(server, TimeRegistries.OVERWORLD, false);
            daylight.set(previousRule, server);
            overworld.setDayTime(previousTime);
        };
        daylight.set(true, server);
        run(helper, "time pause");
        long start = overworld.getDayTime();
        helper.runAfterDelay(5, () -> {
            long paused = overworld.getDayTime();
            if (paused != start) {
                restore.run();
                throw new GameTestAssertException("a paused clock must not advance: " + start + " -> " + paused);
            }
            run(helper, "time resume");
            helper.runAfterDelay(5, () -> {
                long resumed = overworld.getDayTime();
                restore.run();
                check(resumed > paused, "a resumed clock advances again: " + paused + " -> " + resumed);
                helper.succeed();
            });
        });
    }

    @GameTest(template = T)
    public static void sys_time_sleep_and_siege_markers(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        keepingDayTime(helper, overworld -> {
            overworld.setDayTime(13000L);
            check(ServerClocks.timeAtNextMarker(server, TimeRegistries.OVERWORLD, TimeRegistries.WAKE_UP_FROM_SLEEP).orElse(-1L) == 24000L,
                    "waking up from 13000 moves to 24000");
            overworld.setDayTime(24000L);
            check(ServerClocks.timeAtNextMarker(server, TimeRegistries.OVERWORLD, TimeRegistries.WAKE_UP_FROM_SLEEP).orElse(-1L) == 48000L,
                    "waking up at 24000 moves a full day, as 1.21.1");
            overworld.setDayTime(24000L + 18000L);
            check(ServerClocks.isAtTimeMarker(server, TimeRegistries.OVERWORLD, TimeRegistries.ROLL_VILLAGE_SIEGE), "siege roll at 18000");
            overworld.setDayTime(24000L + 18001L);
            check(!ServerClocks.isAtTimeMarker(server, TimeRegistries.OVERWORLD, TimeRegistries.ROLL_VILLAGE_SIEGE), "no siege roll at 18001");
        });
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_time_switch_off_keeps_legacy_command(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        CommandDispatcher<CommandSourceStack> legacy = withSwitch(ParityConfig.NATIVE_TIME, false, () -> {
            CommandDispatcher<CommandSourceStack> d = new CommandDispatcher<>();
            TimeCommand.register(d);
            return d;
        });
        keepingDayTime(helper, overworld -> {
            overworld.setDayTime(5000L);
            run(legacy, source(helper.getLevel()), "time set day");
            check(overworld.getDayTime() == 1000L, "1.21.1 time set day sets 1000, got " + overworld.getDayTime());
            check(fails(legacy, source(helper.getLevel()), "time query time"), "1.21.1 has no time query time");
        });
        boolean paused = withSwitch(ParityConfig.NATIVE_TIME, false, () -> {
            ServerClocks.setPaused(server, TimeRegistries.OVERWORLD, true);
            boolean result = ServerClocks.overworldPaused(server);
            ServerClocks.setPaused(server, TimeRegistries.OVERWORLD, false);
            return result;
        });
        check(!paused, "with the switch off a stored pause has no effect");
        helper.succeed();
    }

    // ---------------------------------------------------------------- SYS-21 world border

    @GameTest(template = T)
    public static void sys_time_border_moves_per_tick(GameTestHelper helper) {
        WorldBorder border = new WorldBorder();
        border.lerpSizeBetween(100.0, 50.0, 20L);
        for (int i = 0; i < 10; i++) {
            border.tick();
        }
        check(border.getLerpRemainingTime() == 10L, "10 of 20 ticks left, got " + border.getLerpRemainingTime());
        check(border.getSize() == 75.0, "half way after 10 ticks, got " + border.getSize());
        check(border.getLerpSpeed() == 2.5, "lerp speed is blocks per tick, got " + border.getLerpSpeed());
        for (int i = 0; i < 10; i++) {
            border.tick();
        }
        check(border.getSize() == 50.0 && border.getLerpRemainingTime() == 0L, "border reached its target after 20 ticks");
        WorldBorder legacy = withSwitch(ParityConfig.NATIVE_WORLDBORDER, false, () -> {
            WorldBorder b = new WorldBorder();
            b.lerpSizeBetween(100.0, 50.0, 20000L);
            return b;
        });
        for (int i = 0; i < 10; i++) {
            legacy.tick();
        }
        check(legacy.getSize() > 99.0, "with the switch off the border keeps 1.21.1 wall-clock milliseconds, got " + legacy.getSize());
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_time_worldborder_command_units(GameTestHelper helper) {
        WorldBorder border = helper.getLevel().getServer().overworld().getWorldBorder();
        int warning = border.getWarningTime();
        double size = border.getSize();
        try {
            run(helper, "worldborder warning time 2s");
            check(border.getWarningTime() == 40, "warning time 2s = 40 ticks, got " + border.getWarningTime());
            run(helper, "worldborder warning time 7");
            check(border.getWarningTime() == 7, "a unitless warning time is ticks");
            run(helper, "worldborder set " + String.format(java.util.Locale.ROOT, "%.1f", size - 1.0) + " 1s");
            check(border.getLerpRemainingTime() == 20L, "a 1s lerp is 20 ticks, got " + border.getLerpRemainingTime());
            run(helper, "worldborder add -0.5 10");
            check(border.getLerpRemainingTime() == 30L, "add adds to the remaining lerp time, got " + border.getLerpRemainingTime());
        } finally {
            border.setSize(size);
            border.setWarningTime(warning);
        }
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_time_worldborder_save_keys(GameTestHelper helper) {
        CompoundTag legacy = new CompoundTag();
        legacy.putDouble("BorderWarningTime", 15.0);
        legacy.putLong("BorderSizeLerpTime", 6000L);
        legacy.putDouble("BorderSize", 100.0);
        legacy.putDouble("BorderSizeLerpTarget", 50.0);
        WorldBorder.Settings upgraded = WorldBorder.Settings.read(new Dynamic<>(NbtOps.INSTANCE, legacy), WorldBorder.DEFAULT_SETTINGS);
        check(upgraded.getWarningTime() == 300, "an old save's 15 s warning becomes 300 ticks, got " + upgraded.getWarningTime());
        check(upgraded.getSizeLerpTime() == 6000L, "native copies the old lerp time unchanged, got " + upgraded.getSizeLerpTime());

        WorldBorder border = new WorldBorder();
        border.setWarningTime(45);
        border.lerpSizeBetween(100.0, 50.0, 200L);
        CompoundTag saved = new CompoundTag();
        border.createSettings().write(saved);
        check(saved.getInt(WorldBorderTicks.WARNING_TICKS_KEY) == 45 && saved.getLong(WorldBorderTicks.LERP_TICKS_KEY) == 200L, "tick keys saved");
        check(saved.getDouble("BorderWarningTime") == 2.0 && saved.getLong("BorderSizeLerpTime") == 10000L,
                "the 1.21.1 keys keep 1.21.1 units (s, ms), got " + saved);
        WorldBorder.Settings reread = WorldBorder.Settings.read(new Dynamic<>(NbtOps.INSTANCE, saved), WorldBorder.DEFAULT_SETTINGS);
        check(reread.getWarningTime() == 45 && reread.getSizeLerpTime() == 200L, "tick keys read back exactly");

        WorldBorder.Settings off = withSwitch(ParityConfig.NATIVE_WORLDBORDER, false,
                () -> WorldBorder.Settings.read(new Dynamic<>(NbtOps.INSTANCE, legacy), WorldBorder.DEFAULT_SETTINGS));
        check(off.getWarningTime() == 15, "switch off reads the 1.21.1 seconds");
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_time_worldborder_switch_off_grammar(GameTestHelper helper) {
        CommandDispatcher<CommandSourceStack> legacy = withSwitch(ParityConfig.NATIVE_WORLDBORDER, false, () -> {
            CommandDispatcher<CommandSourceStack> d = new CommandDispatcher<>();
            WorldBorderCommand.register(d);
            return d;
        });
        WorldBorder border = helper.getLevel().getServer().overworld().getWorldBorder();
        int warning = border.getWarningTime();
        try {
            check(fails(legacy, source(helper.getLevel()), "worldborder warning time 2s"), "1.21.1 takes only integer seconds");
        } finally {
            border.setWarningTime(warning);
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- SYS-23 block commands

    private static void floor(GameTestHelper helper) {
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) {
                helper.setBlock(x, 0, z, Blocks.SMOOTH_STONE);
            }
        }
    }

    @GameTest(template = T, timeoutTicks = 40)
    public static void sys_time_setblock_strict_skips_on_place(GameTestHelper helper) {
        run(helper, "setblock " + at(helper, 1, 3, 1) + " minecraft:sand strict");
        run(helper, "setblock " + at(helper, 4, 3, 4) + " minecraft:sand");
        helper.runAfterDelay(20, () -> {
            helper.assertBlockPresent(Blocks.SAND, 1, 3, 1);
            helper.assertBlockNotPresent(Blocks.SAND, 4, 3, 4);
            helper.succeed();
        });
    }

    @GameTest(template = T)
    public static void sys_time_fill_strict_keeps_known_shape(GameTestHelper helper) {
        helper.setBlock(2, 1, 1, Blocks.STONE);
        helper.setBlock(5, 1, 1, Blocks.STONE);
        run(helper, "fill " + at(helper, 2, 1, 2) + " " + at(helper, 2, 1, 2) + " minecraft:oak_fence strict");
        run(helper, "fill " + at(helper, 5, 1, 2) + " " + at(helper, 5, 1, 2) + " minecraft:oak_fence");
        check(!helper.getBlockState(new BlockPos(2, 1, 2)).getValue(FenceBlock.NORTH), "strict skips the shape update");
        check(helper.getBlockState(new BlockPos(5, 1, 2)).getValue(FenceBlock.NORTH), "non-strict connects the fence");
        run(helper, "setblock " + at(helper, 3, 1, 3) + " minecraft:oak_fence[north=true] strict");
        check(helper.getBlockState(new BlockPos(3, 1, 3)).getValue(FenceBlock.NORTH), "strict keeps the given properties");
        helper.setBlock(5, 1, 3, Blocks.STONE);
        run(helper, "setblock " + at(helper, 5, 1, 4) + " minecraft:oak_fence[north=false]");
        check(!helper.getBlockState(new BlockPos(5, 1, 4)).getValue(FenceBlock.NORTH), "native keeps a property given in the command over the shape update");
        helper.succeed();
    }

    @GameTest(template = T, timeoutTicks = 40)
    public static void sys_time_strict_skips_removal_effects(GameTestHelper helper) {
        floor(helper);
        var lever = Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR).setValue(LeverBlock.POWERED, true);
        var lamp = Blocks.REDSTONE_LAMP.defaultBlockState().setValue(RedstoneLampBlock.LIT, true);
        helper.setBlock(1, 1, 1, lever);
        helper.setBlock(2, 1, 1, lamp);
        helper.setBlock(1, 1, 4, lever);
        helper.setBlock(2, 1, 4, lamp);
        helper.runAfterDelay(2, () -> {
            run(helper, "setblock " + at(helper, 1, 1, 1) + " minecraft:air strict");
            run(helper, "fill " + at(helper, 1, 1, 4) + " " + at(helper, 1, 1, 4) + " minecraft:air");
            helper.runAfterDelay(12, () -> {
                check(helper.getBlockState(new BlockPos(2, 1, 1)).getValue(RedstoneLampBlock.LIT), "strict: the lever's removal does not update the lamp");
                check(!helper.getBlockState(new BlockPos(2, 1, 4)).getValue(RedstoneLampBlock.LIT), "non-strict: the lever's removal turns the lamp off");
                helper.succeed();
            });
        });
    }

    @GameTest(template = T, timeoutTicks = 40)
    public static void sys_time_setblock_updates_comparators(GameTestHelper helper) {
        floor(helper);
        helper.setBlock(2, 1, 3, Blocks.STONE);
        helper.setBlock(3, 1, 3, Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, Direction.WEST));
        helper.runAfterDelay(3, () -> {
            run(helper, "setblock " + at(helper, 1, 1, 3) + " minecraft:composter[level=5]");
            helper.runAfterDelay(6, () -> {
                var be = helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(3, 1, 3)));
                int out = be instanceof ComparatorBlockEntity comparator ? comparator.getOutputSignal() : -1;
                check(out == 5, "the comparator behind a block reads the new composter (comparator update), got " + out);
                helper.succeed();
            });
        });
    }

    @GameTest(template = T)
    public static void sys_time_fill_destroy_counts_affector(GameTestHelper helper) {
        helper.setBlock(2, 1, 2, Blocks.STONE);
        int count = run(helper, "fill " + at(helper, 2, 1, 2) + " " + at(helper, 2, 1, 2) + " minecraft:air destroy");
        check(count == 1, "a destroyed block counts even when air is then placed into air, got " + count);
        helper.assertBlockPresent(Blocks.AIR, 2, 1, 2);
        int same = run(helper, "setblock " + at(helper, 2, 1, 2) + " minecraft:air destroy");
        check(same == 1, "native setblock destroy to air on air succeeds");
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_time_fill_volume_is_long(GameTestHelper helper) {
        BoundingBox huge = new BoundingBox(0, 0, 0, 2047, 1023, 1023);
        try {
            NativeFillCommand.fillBlocks(source(helper.getLevel()), huge, NativeFillCommand.HOLLOW_CORE, NativeFillCommand.Mode.REPLACE, null, false);
            throw new GameTestAssertException("a 2^31-block fill must be too big");
        } catch (CommandSyntaxException expected) {
            check(expected.getMessage().contains("2147483648"), "the area is reported as a long: " + expected.getMessage());
        }
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_time_place_template_strict_parses(GameTestHelper helper) {
        var dispatcher = helper.getLevel().getServer().getCommands().getDispatcher();
        var parse = dispatcher.parse("place template vbparity:mayhem_small " + at(helper, 0, 0, 0) + " none none 1 0 strict", source(helper.getLevel()));
        check(parse.getExceptions().isEmpty() && !parse.getReader().canRead() && parse.getContext().getCommand() != null,
                "place template ... strict is a complete command");
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_time_block_commands_switch_off(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        CommandDispatcher<CommandSourceStack> legacy = withSwitch(ParityConfig.NATIVE_BLOCK_COMMANDS, false, () -> {
            CommandDispatcher<CommandSourceStack> d = new CommandDispatcher<>();
            FillCommand.register(d, buildContext(server));
            SetBlockCommand.register(d, buildContext(server));
            return d;
        });
        check(fails(legacy, source(helper.getLevel()), "setblock " + at(helper, 1, 3, 1) + " minecraft:sand strict"), "1.21.1 has no strict");
        helper.setBlock(2, 1, 2, Blocks.STONE);
        check(fails(legacy, source(helper.getLevel()), "fill " + at(helper, 2, 1, 2) + " " + at(helper, 2, 1, 2) + " minecraft:air destroy"),
                "1.21.1 fill destroy into air counts nothing");
        helper.succeed();
    }
}
