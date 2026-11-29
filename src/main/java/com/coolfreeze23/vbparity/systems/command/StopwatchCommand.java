package com.coolfreeze23.vbparity.systems.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.UnaryOperator;
import net.minecraft.Util;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

/** Native {@code StopwatchCommand}, {@code Stopwatch} and {@code Stopwatches} (server saved data {@code stopwatches}). */
public final class StopwatchCommand {
    public static final DynamicCommandExceptionType ERROR_ALREADY_EXISTS = new DynamicCommandExceptionType(
        id -> Component.translatableEscape("commands.stopwatch.already_exists", id));
    public static final DynamicCommandExceptionType ERROR_DOES_NOT_EXIST = new DynamicCommandExceptionType(
        id -> Component.translatableEscape("commands.stopwatch.does_not_exist", id));
    public static final SuggestionProvider<CommandSourceStack> SUGGEST_STOPWATCHES = (c, p) ->
        SharedSuggestionProvider.suggestResource(stopwatches(c.getSource().getServer()).ids(), p);

    private StopwatchCommand() {
    }

    static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("stopwatch").requires(NativeCommands.gm())
            .then(Commands.literal("create").then(Commands.argument("id", ResourceLocationArgument.id())
                .executes(c -> create(c.getSource(), ResourceLocationArgument.getId(c, "id")))))
            .then(Commands.literal("query").then(Commands.argument("id", ResourceLocationArgument.id()).suggests(SUGGEST_STOPWATCHES)
                .then(Commands.argument("scale", DoubleArgumentType.doubleArg())
                    .executes(c -> query(c.getSource(), ResourceLocationArgument.getId(c, "id"), DoubleArgumentType.getDouble(c, "scale"))))
                .executes(c -> query(c.getSource(), ResourceLocationArgument.getId(c, "id"), 1.0))))
            .then(Commands.literal("restart").then(Commands.argument("id", ResourceLocationArgument.id()).suggests(SUGGEST_STOPWATCHES)
                .executes(c -> restart(c.getSource(), ResourceLocationArgument.getId(c, "id")))))
            .then(Commands.literal("remove").then(Commands.argument("id", ResourceLocationArgument.id()).suggests(SUGGEST_STOPWATCHES)
                .executes(c -> remove(c.getSource(), ResourceLocationArgument.getId(c, "id"))))));
    }

    private static int create(CommandSourceStack source, ResourceLocation id) throws CommandSyntaxException {
        if (!stopwatches(source.getServer()).add(id, new Stopwatch(Stopwatches.currentTime()))) {
            throw ERROR_ALREADY_EXISTS.create(id);
        }
        source.sendSuccess(() -> Component.translatable("commands.stopwatch.create.success", Component.translationArg(id)), true);
        return 1;
    }

    private static int query(CommandSourceStack source, ResourceLocation id, double scale) throws CommandSyntaxException {
        Stopwatch stopwatch = stopwatches(source.getServer()).get(id);
        if (stopwatch == null) {
            throw ERROR_DOES_NOT_EXIST.create(id);
        }
        double elapsedSeconds = stopwatch.elapsedSeconds(Stopwatches.currentTime());
        source.sendSuccess(() -> Component.translatable("commands.stopwatch.query", Component.translationArg(id), elapsedSeconds), true);
        return (int) (elapsedSeconds * scale);
    }

    private static int restart(CommandSourceStack source, ResourceLocation id) throws CommandSyntaxException {
        if (!stopwatches(source.getServer()).update(id, s -> new Stopwatch(Stopwatches.currentTime()))) {
            throw ERROR_DOES_NOT_EXIST.create(id);
        }
        source.sendSuccess(() -> Component.translatable("commands.stopwatch.restart.success", Component.translationArg(id)), true);
        return 1;
    }

    private static int remove(CommandSourceStack source, ResourceLocation id) throws CommandSyntaxException {
        if (!stopwatches(source.getServer()).remove(id)) {
            throw ERROR_DOES_NOT_EXIST.create(id);
        }
        source.sendSuccess(() -> Component.translatable("commands.stopwatch.remove.success", Component.translationArg(id)), true);
        return 1;
    }

    /** Native {@code ExecuteCommand.checkStopwatch}. */
    public static boolean checkStopwatch(MinecraftServer server, ResourceLocation id, net.minecraft.advancements.critereon.MinMaxBounds.Doubles range)
        throws CommandSyntaxException {
        Stopwatch stopwatch = stopwatches(server).get(id);
        if (stopwatch == null) {
            throw ERROR_DOES_NOT_EXIST.create(id);
        }
        return range.matches(stopwatch.elapsedSeconds(Stopwatches.currentTime()));
    }

    public static Stopwatches stopwatches(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(Stopwatches.FACTORY, Stopwatches.NAME);
    }

    public record Stopwatch(long creationTime, long accumulatedElapsedTime) {
        public Stopwatch(long creationTime) {
            this(creationTime, 0L);
        }

        public long elapsedMilliseconds(long currentTime) {
            return accumulatedElapsedTime + (currentTime - creationTime);
        }

        public double elapsedSeconds(long currentTime) {
            return elapsedMilliseconds(currentTime) / 1000.0;
        }
    }

    public static final class Stopwatches extends SavedData {
        public static final String NAME = "stopwatches";
        public static final SavedData.Factory<Stopwatches> FACTORY = new SavedData.Factory<>(Stopwatches::new, Stopwatches::load);
        private final Map<ResourceLocation, Stopwatch> stopwatches = new Object2ObjectOpenHashMap<>();

        private static Stopwatches load(CompoundTag tag, HolderLookup.Provider registries) {
            Stopwatches result = new Stopwatches();
            long now = currentTime();
            CompoundTag map = tag.getCompound("stopwatches");
            for (String key : map.getAllKeys()) {
                ResourceLocation id = ResourceLocation.tryParse(key);
                if (id != null) {
                    result.stopwatches.put(id, new Stopwatch(now, map.getLong(key)));
                }
            }
            return result;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            long now = currentTime();
            Map<ResourceLocation, Long> sorted = new TreeMap<>();
            stopwatches.forEach((id, s) -> sorted.put(id, s.elapsedMilliseconds(now)));
            CompoundTag map = new CompoundTag();
            sorted.forEach((id, ms) -> map.putLong(id.toString(), ms));
            tag.put("stopwatches", map);
            return tag;
        }

        @Nullable
        public Stopwatch get(ResourceLocation id) {
            return stopwatches.get(id);
        }

        public boolean add(ResourceLocation id, Stopwatch stopwatch) {
            if (stopwatches.putIfAbsent(id, stopwatch) == null) {
                setDirty();
                return true;
            }
            return false;
        }

        public boolean update(ResourceLocation id, UnaryOperator<Stopwatch> update) {
            if (stopwatches.computeIfPresent(id, (k, v) -> update.apply(v)) != null) {
                setDirty();
                return true;
            }
            return false;
        }

        public boolean remove(ResourceLocation id) {
            boolean removed = stopwatches.remove(id) != null;
            if (removed) {
                setDirty();
            }
            return removed;
        }

        @Override
        public boolean isDirty() {
            return super.isDirty() || !stopwatches.isEmpty();
        }

        public List<ResourceLocation> ids() {
            return List.copyOf(stopwatches.keySet());
        }

        public static long currentTime() {
            return Util.getMillis();
        }
    }
}
