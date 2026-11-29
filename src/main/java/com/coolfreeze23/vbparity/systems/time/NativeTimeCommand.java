package com.coolfreeze23.vbparity.systems.time;

import com.coolfreeze23.vbparity.systems.time.TimeRegistries.TimelineDef;
import com.coolfreeze23.vbparity.systems.time.TimeRegistries.WorldClockDef;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.TimeArgument;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

/**
 * Port of the native 26.2 {@code /time} command (server/commands/TimeCommand):
 * {@code time [of <clock>] set <time>|<timemarker>}, {@code add <time>}, {@code pause}, {@code resume},
 * {@code rate <rate>}, {@code query time}, {@code query <timeline> [repetition]}, and {@code time query gametime}.
 * The 1.21.1 {@code time query daytime} stays accepted as an alias. ({@code time query day} is the native {@code day}
 * timeline query now, and {@code time set day|noon|night|midnight} are native time markers.)
 * <p>
 * Clock and timeline arguments are identifiers looked up in the server registries, with the native resource errors.
 */
public final class NativeTimeCommand {
    private static final DynamicCommandExceptionType ERROR_NO_DEFAULT_CLOCK = new DynamicCommandExceptionType(
            dimension -> Component.translatableEscape("commands.time.no_default_clock", dimension));
    private static final Dynamic2CommandExceptionType ERROR_NO_TIME_MARKER_FOUND = new Dynamic2CommandExceptionType(
            (clock, timeMarker) -> Component.translatableEscape("commands.time.no_time_marker_found", timeMarker, clock));
    private static final Dynamic2CommandExceptionType ERROR_WRONG_TIMELINE_FOR_CLOCK = new Dynamic2CommandExceptionType(
            (clock, timeline) -> Component.translatableEscape("commands.time.wrong_timeline_for_clock", timeline, clock));

    private NativeTimeCommand() {
    }

    @FunctionalInterface
    private interface ClockGetter {
        ResourceKey<WorldClockDef> getClock(CommandContext<CommandSourceStack> context) throws CommandSyntaxException;
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> base = Commands.literal("time").requires(s -> s.hasPermission(2));
        dispatcher.register(addClockNodes(base, c -> getDefaultClock(c.getSource())));
        dispatcher.register(Commands.literal("time").requires(s -> s.hasPermission(2))
                .then(Commands.literal("query")
                        .then(Commands.literal("gametime").executes(c -> queryGameTime(c.getSource())))
                        // 1.21.1 alias: the day time of the source's level within the current day.
                        .then(Commands.literal("daytime").executes(c -> queryLegacyDayTime(c.getSource()))))
                .then(Commands.literal("of")
                        .then(addClockNodes(Commands.argument("clock", ResourceLocationArgument.id()).suggests(NativeTimeCommand::suggestClocks),
                                c -> getClock(c, "clock")))));
    }

    private static <A extends ArgumentBuilder<CommandSourceStack, A>> A addClockNodes(A node, ClockGetter clockGetter) {
        return node
                .then(Commands.literal("set")
                        .then(Commands.argument("time", TimeArgument.time())
                                .executes(c -> setTotalTicks(c.getSource(), clockGetter.getClock(c), IntegerArgumentType.getInteger(c, "time"))))
                        .then(Commands.argument("timemarker", ResourceLocationArgument.id())
                                .suggests((c, b) -> suggestTimeMarkers(c.getSource(), b, clockGetter.getClock(c)))
                                .executes(c -> setTimeToTimeMarker(c.getSource(), clockGetter.getClock(c), ResourceLocationArgument.getId(c, "timemarker")))))
                .then(Commands.literal("add")
                        .then(Commands.argument("time", TimeArgument.time(Integer.MIN_VALUE))
                                .executes(c -> addTime(c.getSource(), clockGetter.getClock(c), IntegerArgumentType.getInteger(c, "time")))))
                .then(Commands.literal("pause").executes(c -> setPaused(c.getSource(), clockGetter.getClock(c), true)))
                .then(Commands.literal("resume").executes(c -> setPaused(c.getSource(), clockGetter.getClock(c), false)))
                .then(Commands.literal("rate")
                        .then(Commands.argument("rate", FloatArgumentType.floatArg(1.0E-5F, 1000.0F))
                                .executes(c -> setRate(c.getSource(), clockGetter.getClock(c), FloatArgumentType.getFloat(c, "rate")))))
                .then(Commands.literal("query")
                        .then(Commands.literal("time").executes(c -> queryTime(c.getSource(), clockGetter.getClock(c))))
                        .then(Commands.argument("timeline", ResourceLocationArgument.id())
                                .suggests((c, b) -> suggestTimelines(c.getSource(), b, clockGetter.getClock(c)))
                                .executes(c -> queryTimelineTicks(c.getSource(), clockGetter.getClock(c), getTimeline(c, "timeline")))
                                .then(Commands.literal("repetition")
                                        .executes(c -> queryTimelineRepetitions(c.getSource(), clockGetter.getClock(c), getTimeline(c, "timeline"))))));
    }

    private static CompletableFuture<Suggestions> suggestClocks(CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        Registry<WorldClockDef> clocks = ServerClocks.clockRegistry(context.getSource().getServer());
        return clocks == null ? builder.buildFuture() : SharedSuggestionProvider.suggestResource(clocks.keySet(), builder);
    }

    private static CompletableFuture<Suggestions> suggestTimeMarkers(CommandSourceStack source, SuggestionsBuilder builder, ResourceKey<WorldClockDef> clock) {
        return SharedSuggestionProvider.suggestResource(ServerClocks.commandTimeMarkers(source.getServer(), clock), builder);
    }

    private static CompletableFuture<Suggestions> suggestTimelines(CommandSourceStack source, SuggestionsBuilder builder, ResourceKey<WorldClockDef> clock) {
        Registry<TimelineDef> timelines = ServerClocks.timelineRegistry(source.getServer());
        if (timelines == null) {
            return builder.buildFuture();
        }
        Stream<ResourceLocation> ids = timelines.holders().filter(h -> h.value().clock().is(clock)).map(h -> h.key().location());
        return SharedSuggestionProvider.suggestResource(ids, builder);
    }

    private static ResourceKey<WorldClockDef> getClock(CommandContext<CommandSourceStack> context, String name) throws CommandSyntaxException {
        ResourceLocation id = ResourceLocationArgument.getId(context, name);
        ResourceKey<WorldClockDef> key = ResourceKey.create(TimeRegistries.WORLD_CLOCK, id);
        if (!ServerClocks.exists(context.getSource().getServer(), key)) {
            throw ResourceArgument.ERROR_UNKNOWN_RESOURCE.create(id, TimeRegistries.WORLD_CLOCK.location());
        }
        return key;
    }

    private static Holder.Reference<TimelineDef> getTimeline(CommandContext<CommandSourceStack> context, String name) throws CommandSyntaxException {
        ResourceLocation id = ResourceLocationArgument.getId(context, name);
        Registry<TimelineDef> timelines = ServerClocks.timelineRegistry(context.getSource().getServer());
        if (timelines == null) {
            throw ResourceArgument.ERROR_UNKNOWN_RESOURCE.create(id, TimeRegistries.TIMELINE.location());
        }
        return timelines.getHolder(ResourceKey.create(TimeRegistries.TIMELINE, id))
                .orElseThrow(() -> ResourceArgument.ERROR_UNKNOWN_RESOURCE.create(id, TimeRegistries.TIMELINE.location()));
    }

    private static ResourceKey<WorldClockDef> getDefaultClock(CommandSourceStack source) throws CommandSyntaxException {
        ServerLevel level = source.getLevel();
        return ServerClocks.defaultClock(level)
                .orElseThrow(() -> ERROR_NO_DEFAULT_CLOCK.create(level.dimensionTypeRegistration().getRegisteredName()));
    }

    private static String name(ResourceKey<?> key) {
        return key.location().toString();
    }

    private static int queryGameTime(CommandSourceStack source) {
        long gameTime = source.getLevel().getGameTime();
        source.sendSuccess(() -> Component.translatable("commands.time.query.gametime", gameTime), false);
        return wrapTime(gameTime);
    }

    private static int queryLegacyDayTime(CommandSourceStack source) {
        int time = (int) (source.getLevel().getDayTime() % 24000L);
        source.sendSuccess(() -> Component.translatable("commands.time.query", time), false);
        return time;
    }

    private static int queryTime(CommandSourceStack source, ResourceKey<WorldClockDef> clock) {
        long totalTicks = ServerClocks.getTotalTicks(source.getServer(), clock);
        source.sendSuccess(() -> Component.translatable("commands.time.query.absolute", name(clock), totalTicks), false);
        return wrapTime(totalTicks);
    }

    private static int queryTimelineTicks(CommandSourceStack source, ResourceKey<WorldClockDef> clock, Holder.Reference<TimelineDef> timeline)
            throws CommandSyntaxException {
        if (!timeline.value().clock().is(clock)) {
            throw ERROR_WRONG_TIMELINE_FOR_CLOCK.create(name(clock), timeline.getRegisteredName());
        }
        long current = timeline.value().getCurrentTicks(ServerClocks.getTotalTicks(source.getServer(), timeline.value().clock().unwrapKey().orElse(clock)));
        source.sendSuccess(() -> Component.translatable("commands.time.query.timeline", timeline.getRegisteredName(), current), false);
        return wrapTime(current);
    }

    private static int queryTimelineRepetitions(CommandSourceStack source, ResourceKey<WorldClockDef> clock, Holder.Reference<TimelineDef> timeline)
            throws CommandSyntaxException {
        if (!timeline.value().clock().is(clock)) {
            throw ERROR_WRONG_TIMELINE_FOR_CLOCK.create(name(clock), timeline.getRegisteredName());
        }
        long repetitions = timeline.value().getPeriodCount(ServerClocks.getTotalTicks(source.getServer(), clock));
        source.sendSuccess(() -> Component.translatable("commands.time.query.timeline.repetitions", timeline.getRegisteredName(), repetitions), false);
        return wrapTime(repetitions);
    }

    private static int setTotalTicks(CommandSourceStack source, ResourceKey<WorldClockDef> clock, int totalTicks) {
        ServerClocks.setTotalTicks(source.getServer(), clock, totalTicks);
        source.sendSuccess(() -> Component.translatable("commands.time.set.absolute", name(clock), totalTicks), true);
        return totalTicks;
    }

    private static int addTime(CommandSourceStack source, ResourceKey<WorldClockDef> clock, int time) {
        MinecraftServer server = source.getServer();
        ServerClocks.addTicks(server, clock, time);
        long totalTicks = ServerClocks.getTotalTicks(server, clock);
        source.sendSuccess(() -> Component.translatable("commands.time.set.absolute", name(clock), totalTicks), true);
        return wrapTime(totalTicks);
    }

    private static int setTimeToTimeMarker(CommandSourceStack source, ResourceKey<WorldClockDef> clock, ResourceLocation marker)
            throws CommandSyntaxException {
        MinecraftServer server = source.getServer();
        if (!ServerClocks.moveToTimeMarker(server, clock, marker)) {
            throw ERROR_NO_TIME_MARKER_FOUND.create(name(clock), TimeRegistries.markerKeyString(marker));
        }
        source.sendSuccess(() -> Component.translatable("commands.time.set.time_marker", name(clock), marker.toString()), true);
        return wrapTime(ServerClocks.getTotalTicks(server, clock));
    }

    private static int setPaused(CommandSourceStack source, ResourceKey<WorldClockDef> clock, boolean paused) {
        ServerClocks.setPaused(source.getServer(), clock, paused);
        source.sendSuccess(() -> Component.translatable(paused ? "commands.time.pause" : "commands.time.resume", name(clock)), true);
        return 1;
    }

    private static int setRate(CommandSourceStack source, ResourceKey<WorldClockDef> clock, float rate) {
        ServerClocks.setRate(source.getServer(), clock, rate);
        source.sendSuccess(() -> Component.translatable("commands.time.rate", name(clock), rate), true);
        return 1;
    }

    private static int wrapTime(long ticks) {
        return Math.toIntExact(ticks % 2147483647L);
    }
}
