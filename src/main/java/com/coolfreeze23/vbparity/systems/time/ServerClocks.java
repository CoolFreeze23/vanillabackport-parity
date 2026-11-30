package com.coolfreeze23.vbparity.systems.time;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.misc.EndClock;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.time.TimeRegistries.ClockTimeMarker;
import com.coolfreeze23.vbparity.systems.time.TimeRegistries.TimelineDef;
import com.coolfreeze23.vbparity.systems.time.TimeRegistries.WorldClockDef;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.stream.Stream;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * Port of the native {@code ServerClockManager} (26.2 {@code world/clock/ServerClockManager}) on top of the 1.21.1 engine.
 * <ul>
 * <li>{@code minecraft:overworld} is the 1.21.1 day time: its total ticks are the overworld's {@code DayTime}, its rate
 * and partial tick are NeoForge's day-time rate and fraction (the same accumulator native uses), and its pause flag
 * stops {@code ServerLevel.tickTime} from advancing it and is sent to clients as a stopped daylight cycle.</li>
 * <li>{@code minecraft:the_end} is the add-on's End clock (misc/EndClock, which drives the End flashes); rate and pause
 * apply to it.</li>
 * <li>Any other clock from a datapack is kept here and advanced like native {@code ClockInstance.tick}.</li>
 * </ul>
 * Pause, rate and partial ticks of every clock are saved in {@code data/vbparity_world_clocks.dat}. Time markers are
 * collected from every timeline of the clock, as native {@code ServerClockManager.init} does.
 */
public final class ServerClocks {
    public static final String DATA_NAME = "vbparity_world_clocks";
    private static final Map<Registry<TimelineDef>, Map<ResourceKey<WorldClockDef>, Map<ResourceLocation, ClockTimeMarker>>> MARKERS = new WeakHashMap<>();

    private ServerClocks() {
    }

    public static boolean enabled() {
        try {
            return ParityConfig.NATIVE_TIME.get();
        } catch (IllegalStateException notLoaded) {
            return true;
        }
    }

    /** Native ClockInstance state for one clock (total ticks unused for the overworld and the End, see class doc). */
    public static final class ClockInstance {
        long totalTicks;
        float partialTick;
        float rate = 1.0F;
        boolean paused;

        /** Native ClockInstance.tick. */
        void tick() {
            if (!this.paused) {
                this.partialTick += this.rate;
                int full = Mth.floor(this.partialTick);
                this.partialTick -= full;
                this.totalTicks += full;
            }
        }

        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putLong("total_ticks", this.totalTicks);
            tag.putFloat("partial_tick", this.partialTick);
            tag.putFloat("rate", this.rate);
            tag.putBoolean("paused", this.paused);
            return tag;
        }

        static ClockInstance load(CompoundTag tag) {
            ClockInstance instance = new ClockInstance();
            instance.totalTicks = tag.getLong("total_ticks");
            instance.partialTick = tag.getFloat("partial_tick");
            instance.rate = tag.contains("rate", Tag.TAG_ANY_NUMERIC) && tag.getFloat("rate") > 0.0F ? tag.getFloat("rate") : 1.0F;
            instance.paused = tag.getBoolean("paused");
            return instance;
        }
    }

    public static final class Data extends SavedData {
        final Map<ResourceLocation, ClockInstance> clocks = new LinkedHashMap<>();
        public static final SavedData.Factory<Data> FACTORY = new SavedData.Factory<>(Data::new, Data::load);

        static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data data = new Data();
            CompoundTag clocks = tag.getCompound("clocks");
            for (String key : clocks.getAllKeys()) {
                ResourceLocation id = ResourceLocation.tryParse(key);
                if (id != null) {
                    data.clocks.put(id, ClockInstance.load(clocks.getCompound(key)));
                }
            }
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            CompoundTag clocks = new CompoundTag();
            this.clocks.forEach((id, instance) -> clocks.put(id.toString(), instance.save()));
            tag.put("clocks", clocks);
            return tag;
        }

        ClockInstance instance(ResourceLocation id) {
            return this.clocks.computeIfAbsent(id, k -> new ClockInstance());
        }
    }

    public static Data data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(Data.FACTORY, DATA_NAME);
    }

    @Nullable
    public static Registry<WorldClockDef> clockRegistry(MinecraftServer server) {
        return server.registryAccess().registry(TimeRegistries.WORLD_CLOCK).orElse(null);
    }

    @Nullable
    public static Registry<TimelineDef> timelineRegistry(MinecraftServer server) {
        return server.registryAccess().registry(TimeRegistries.TIMELINE).orElse(null);
    }

    public static boolean exists(MinecraftServer server, ResourceKey<WorldClockDef> clock) {
        Registry<WorldClockDef> registry = clockRegistry(server);
        return registry != null && registry.containsKey(clock);
    }

    /**
     * The native default clock of a dimension (DimensionType.defaultClock): the End type has the End clock, every other
     * dimension that follows the day cycle (no fixed time, so it shares the overworld day time in 1.21.1) has the
     * overworld clock, and fixed-time dimensions such as the Nether have none.
     */
    public static Optional<ResourceKey<WorldClockDef>> defaultClock(ServerLevel level) {
        ResourceKey<WorldClockDef> clock;
        if (level.dimensionTypeRegistration().is(BuiltinDimensionTypes.END)) {
            clock = TimeRegistries.THE_END;
        } else if (!level.dimensionType().hasFixedTime()) {
            clock = TimeRegistries.OVERWORLD;
        } else {
            return Optional.empty();
        }
        return exists(level.getServer(), clock) ? Optional.of(clock) : Optional.empty();
    }

    /** Native time markers of every clock, from every timeline (ServerClockManager.init + registerTimeMarker). */
    public static Map<ResourceLocation, ClockTimeMarker> markers(MinecraftServer server, ResourceKey<WorldClockDef> clock) {
        Registry<TimelineDef> timelines = timelineRegistry(server);
        if (timelines == null) {
            return Map.of();
        }
        Map<ResourceKey<WorldClockDef>, Map<ResourceLocation, ClockTimeMarker>> byClock;
        synchronized (MARKERS) {
            byClock = MARKERS.computeIfAbsent(timelines, ServerClocks::collectMarkers);
        }
        return byClock.getOrDefault(clock, Map.of());
    }

    private static Map<ResourceKey<WorldClockDef>, Map<ResourceLocation, ClockTimeMarker>> collectMarkers(Registry<TimelineDef> timelines) {
        Map<ResourceKey<WorldClockDef>, Map<ResourceLocation, ClockTimeMarker>> result = new HashMap<>();
        timelines.holders().forEach(holder -> {
            TimelineDef timeline = holder.value();
            Optional<ResourceKey<WorldClockDef>> clockKey = timeline.clock().unwrapKey();
            if (clockKey.isEmpty()) {
                return;
            }
            Map<ResourceLocation, ClockTimeMarker> markers = result.computeIfAbsent(clockKey.get(), k -> new LinkedHashMap<>());
            timeline.timeMarkers().forEach((id, info) -> {
                if (markers.containsKey(id)) {
                    VBParity.LOG.error("{} was defined multiple times in {}", TimeRegistries.markerKeyString(id), clockKey.get().location());
                }
                markers.put(id, new ClockTimeMarker(clockKey.get(), info.ticks(), timeline.periodTicks(), info.showInCommands()));
            });
        });
        return result;
    }

    public static Stream<ResourceLocation> commandTimeMarkers(MinecraftServer server, ResourceKey<WorldClockDef> clock) {
        return markers(server, clock).entrySet().stream().filter(e -> e.getValue().showInCommands()).map(Map.Entry::getKey);
    }

    private static boolean isOverworld(ResourceKey<WorldClockDef> clock) {
        return clock.equals(TimeRegistries.OVERWORLD);
    }

    private static boolean isEnd(ResourceKey<WorldClockDef> clock) {
        return clock.equals(TimeRegistries.THE_END);
    }

    public static long getTotalTicks(MinecraftServer server, ResourceKey<WorldClockDef> clock) {
        if (isOverworld(clock)) {
            return server.overworld().getDayTime();
        }
        if (isEnd(clock)) {
            return EndClock.data(server).totalTicks;
        }
        return data(server).instance(clock.location()).totalTicks;
    }

    private static void setRawTotal(MinecraftServer server, ResourceKey<WorldClockDef> clock, long total) {
        if (isOverworld(clock)) {
            server.overworld().setDayTime(total);
        } else if (isEnd(clock)) {
            EndClock.Data end = EndClock.data(server);
            end.totalTicks = total;
            end.setDirty();
        } else {
            data(server).instance(clock.location()).totalTicks = total;
        }
    }

    public static boolean isPaused(MinecraftServer server, ResourceKey<WorldClockDef> clock) {
        ClockInstance instance = data(server).clocks.get(clock.location());
        return instance != null && instance.paused;
    }

    /** True when the overworld day time must not advance because its clock is paused (switch on only). */
    public static boolean overworldPaused(MinecraftServer server) {
        return enabled() && isPaused(server, TimeRegistries.OVERWORLD);
    }

    public static float getRate(MinecraftServer server, ResourceKey<WorldClockDef> clock) {
        if (isOverworld(clock)) {
            float perTick = server.overworld().getDayTimePerTick();
            return perTick < 0.0F ? 1.0F : perTick;
        }
        return data(server).instance(clock.location()).rate;
    }

    /** Native setTotalTicks: total and partial tick reset. */
    public static void setTotalTicks(MinecraftServer server, ResourceKey<WorldClockDef> clock, long total) {
        setRawTotal(server, clock, total);
        if (isOverworld(clock)) {
            server.overworld().setDayTimeFraction(0.0F);
        } else {
            data(server).instance(clock.location()).partialTick = 0.0F;
        }
        changed(server, clock);
    }

    /** Native addTicks: total ticks never go below zero, partial tick kept. */
    public static void addTicks(MinecraftServer server, ResourceKey<WorldClockDef> clock, int ticks) {
        setRawTotal(server, clock, Math.max(getTotalTicks(server, clock) + ticks, 0L));
        changed(server, clock);
    }

    /** Native moveToTimeMarker. */
    public static boolean moveToTimeMarker(MinecraftServer server, ResourceKey<WorldClockDef> clock, ResourceLocation markerId) {
        ClockTimeMarker marker = markers(server, clock).get(markerId);
        if (marker == null) {
            changed(server, clock);
            return false;
        }
        setRawTotal(server, clock, marker.resolveTimeToMoveTo(getTotalTicks(server, clock)));
        if (isOverworld(clock)) {
            server.overworld().setDayTimeFraction(0.0F);
        } else {
            data(server).instance(clock.location()).partialTick = 0.0F;
        }
        changed(server, clock);
        return true;
    }

    /** Where moveToTimeMarker would move the clock, or empty without such a marker. */
    public static Optional<Long> timeAtNextMarker(MinecraftServer server, ResourceKey<WorldClockDef> clock, ResourceLocation markerId) {
        ClockTimeMarker marker = markers(server, clock).get(markerId);
        return marker == null ? Optional.empty() : Optional.of(marker.resolveTimeToMoveTo(getTotalTicks(server, clock)));
    }

    /** Native isAtTimeMarker. */
    public static boolean isAtTimeMarker(MinecraftServer server, ResourceKey<WorldClockDef> clock, ResourceLocation markerId) {
        ClockTimeMarker marker = markers(server, clock).get(markerId);
        return marker != null && marker.occursAt(getTotalTicks(server, clock));
    }

    public static void setPaused(MinecraftServer server, ResourceKey<WorldClockDef> clock, boolean paused) {
        data(server).instance(clock.location()).paused = paused;
        changed(server, clock);
    }

    public static void setRate(MinecraftServer server, ResourceKey<WorldClockDef> clock, float rate) {
        if (isOverworld(clock)) {
            // NeoForge's day-time rate is native's clock rate; -1 is its exact rate-1 mode.
            server.overworld().setDayTimePerTick(rate == 1.0F ? -1.0F : rate);
        } else {
            data(server).instance(clock.location()).rate = rate;
        }
        changed(server, clock);
    }

    /** Native modifyClock tail: mark dirty and send the new clock state to every player. */
    private static void changed(MinecraftServer server, ResourceKey<WorldClockDef> clock) {
        data(server).setDirty();
        // Native modifyClock: environment attributes see the new time at once.
        com.coolfreeze23.vbparity.sweep.env.EnvRuntime.invalidateAllTicks(server);
        if (isOverworld(clock)) {
            server.forceTimeSynchronization();
        } else if (isEnd(clock)) {
            sendEndClock(server);
        }
    }

    static boolean advanceTime(MinecraftServer server) {
        return server.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT);
    }

    /** The End clock as the client should see it: stopped while paused or while time does not advance. */
    public static void sendEndClock(MinecraftServer server) {
        boolean advancing = advanceTime(server) && !isPaused(server, TimeRegistries.THE_END);
        EndClock.Payload payload = new EndClock.Payload(EndClock.data(server).totalTicks, server.overworld().getGameTime(), advancing);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.connection != null && player.connection.hasChannel(EndClock.Payload.TYPE)) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        }
    }

    /** Native ClockInstance.tick applied to the End clock's stored total (used instead of EndClock's rate-1 step). */
    public static void tickEndClock(MinecraftServer server, EndClock.Data end) {
        ClockInstance instance = data(server).instance(TimeRegistries.THE_END.location());
        instance.totalTicks = end.totalTicks;
        instance.tick();
        end.totalTicks = instance.totalTicks;
        end.setDirty();
        data(server).setDirty();
    }

    @EventBusSubscriber(modid = VBParity.MOD_ID)
    public static final class Events {
        private Events() {
        }

        /** Native ServerClockManager.tick for datapack clocks (the overworld and End clocks tick where 1.21.1 ticks them). */
        @SubscribeEvent
        public static void onServerTick(ServerTickEvent.Pre event) {
            // ENG-A01: with native_clock_before_levels the clocks tick in tickChildren, after the tick functions.
            if (!com.coolfreeze23.vbparity.engine.EngineClock.on()) {
                tickDatapackClocks(event.getServer());
            }
        }
    }

    /** Native ServerClockManager.tick for datapack clocks (the overworld and End clocks are advanced by their own owners). */
    public static void tickDatapackClocks(MinecraftServer server) {
        if (!enabled() || !server.tickRateManager().runsNormally() || !advanceTime(server)) {
            return;
        }
        Registry<WorldClockDef> clocks = clockRegistry(server);
        if (clocks == null) {
            return;
        }
        Data data = data(server);
        boolean any = false;
        for (ResourceKey<WorldClockDef> key : clocks.registryKeySet()) {
            if (!isOverworld(key) && !isEnd(key)) {
                data.instance(key.location()).tick();
                any = true;
            }
        }
        if (any) {
            data.setDirty();
        }
        // A clock at a rate other than 1 drifts from the client's rate-1 copy; resend the End clock once a second.
        if (server.getTickCount() % 20 == 0 && getRate(server, TimeRegistries.THE_END) != 1.0F) {
            sendEndClock(server);
        }
    }
}
