package com.coolfreeze23.vbparity.systems.time;

import com.coolfreeze23.vbparity.VBParity;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import java.util.Optional;
import com.coolfreeze23.vbparity.sweep.env.AttributeTrack;
import com.coolfreeze23.vbparity.sweep.env.AttributeTrackSampler;
import com.coolfreeze23.vbparity.sweep.env.EnvAttribute;
import com.coolfreeze23.vbparity.sweep.env.EnvAttributes;
import com.coolfreeze23.vbparity.sweep.env.EnvClocks;
import net.minecraft.Util;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.RegistryFixedCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;

/**
 * The native data-driven {@code minecraft:world_clock} and {@code minecraft:timeline} registries (26.2
 * {@code world/clock/WorldClock}, {@code world/timeline/Timeline}), with the native codecs, so the native data files
 * ({@code data/<ns>/world_clock/*.json}, {@code data/<ns>/timeline/*.json}, their tags) load from datapacks.
 * <p>
 * The registries are server-side only (no network codec): the syncable tracks reach clients through the optional
 * environment payload of {@code sweep.env} (so vanilla clients can still join), and the time command looks clocks and
 * timelines up on the server.
 */
@EventBusSubscriber(modid = VBParity.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class TimeRegistries {
    public static final ResourceKey<Registry<WorldClockDef>> WORLD_CLOCK =
            ResourceKey.createRegistryKey(ResourceLocation.withDefaultNamespace("world_clock"));
    public static final ResourceKey<Registry<TimelineDef>> TIMELINE =
            ResourceKey.createRegistryKey(ResourceLocation.withDefaultNamespace("timeline"));
    /** Native ClockTimeMarkers.ROOT_ID; time marker ids are plain identifiers under it. */
    public static final ResourceLocation MARKER_ROOT = ResourceLocation.withDefaultNamespace("clock_time_marker");

    public static final ResourceKey<WorldClockDef> OVERWORLD = ResourceKey.create(WORLD_CLOCK, ResourceLocation.withDefaultNamespace("overworld"));
    public static final ResourceKey<WorldClockDef> THE_END = ResourceKey.create(WORLD_CLOCK, ResourceLocation.withDefaultNamespace("the_end"));

    public static final ResourceLocation DAY = ResourceLocation.withDefaultNamespace("day");
    public static final ResourceLocation WAKE_UP_FROM_SLEEP = ResourceLocation.withDefaultNamespace("wake_up_from_sleep");
    public static final ResourceLocation ROLL_VILLAGE_SIEGE = ResourceLocation.withDefaultNamespace("roll_village_siege");

    private TimeRegistries() {
    }

    @SubscribeEvent
    public static void newRegistries(DataPackRegistryEvent.NewRegistry event) {
        event.dataPackRegistry(WORLD_CLOCK, WorldClockDef.DIRECT_CODEC);
        event.dataPackRegistry(TIMELINE, TimelineDef.DIRECT_CODEC);
    }

    /** Native {@code WorldClock}: a unit record, every clock is identified only by its id. */
    public record WorldClockDef() {
        public static final Codec<WorldClockDef> DIRECT_CODEC = MapCodec.unit(WorldClockDef::new).codec();
        public static final Codec<Holder<WorldClockDef>> CODEC = RegistryFixedCodec.create(WORLD_CLOCK);
    }

    /** Native {@code Timeline.TimeMarkerInfo}: either a bare tick count or {@code {ticks, show_in_commands}}. */
    public record TimeMarkerInfo(int ticks, boolean showInCommands) {
        private static final Codec<TimeMarkerInfo> FULL_CODEC = RecordCodecBuilder.create(i -> i.group(
                ExtraCodecs.NON_NEGATIVE_INT.fieldOf("ticks").forGetter(TimeMarkerInfo::ticks),
                Codec.BOOL.optionalFieldOf("show_in_commands", false).forGetter(TimeMarkerInfo::showInCommands)
        ).apply(i, TimeMarkerInfo::new));
        public static final Codec<TimeMarkerInfo> CODEC = Codec.either(ExtraCodecs.NON_NEGATIVE_INT, FULL_CODEC).xmap(
                either -> either.map(t -> new TimeMarkerInfo(t, false), t -> t),
                m -> m.showInCommands ? Either.right(m) : Either.left(m.ticks));
    }

    /**
     * Native {@code Timeline}. Tracks are keyed by environment attribute (the ported {@code sweep.env} system) and
     * decoded with the native track codecs, so an unknown attribute, a modifier the attribute's type does not allow or a
     * bad keyframe list fails the file as natively.
     */
    public record TimelineDef(Holder<WorldClockDef> clock, Optional<Integer> periodTicks, Map<EnvAttribute<?>, AttributeTrack<?, ?>> tracks,
                              Map<ResourceLocation, TimeMarkerInfo> timeMarkers) {
        private static final Codec<Map<EnvAttribute<?>, AttributeTrack<?, ?>>> TRACKS_CODEC = Codec.dispatchedMap(
                EnvAttributes.CODEC, Util.memoize(AttributeTrack::createCodec));
        public static final Codec<TimelineDef> DIRECT_CODEC = RecordCodecBuilder.<TimelineDef>create(i -> i.group(
                WorldClockDef.CODEC.fieldOf("clock").forGetter(TimelineDef::clock),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("period_ticks").forGetter(TimelineDef::periodTicks),
                TRACKS_CODEC.optionalFieldOf("tracks", Map.of()).forGetter(TimelineDef::tracks),
                Codec.unboundedMap(ResourceLocation.CODEC, TimeMarkerInfo.CODEC).optionalFieldOf("time_markers", Map.of()).forGetter(TimelineDef::timeMarkers)
        ).apply(i, TimelineDef::new)).validate(TimelineDef::validate);

        private static DataResult<TimelineDef> validate(TimelineDef timeline) {
            if (timeline.periodTicks.isEmpty()) {
                return DataResult.success(timeline);
            }
            int period = timeline.periodTicks.get();
            for (Map.Entry<ResourceLocation, TimeMarkerInfo> entry : timeline.timeMarkers.entrySet()) {
                int ticks = entry.getValue().ticks();
                if (ticks < 0 || ticks >= period) {
                    return DataResult.error(() -> "Time Marker " + markerKeyString(entry.getKey()) + " must be in range [0; " + period + ")");
                }
            }
            DataResult<TimelineDef> result = DataResult.success(timeline);
            for (AttributeTrack<?, ?> track : timeline.tracks.values()) {
                result = result.apply2stable((t, ignored) -> t, AttributeTrack.validatePeriod(track, period));
            }
            return result;
        }

        /** Native Timeline.filterSyncableTracks (the NETWORK_CODEC form). */
        public TimelineDef syncable() {
            Map<EnvAttribute<?>, AttributeTrack<?, ?>> synced = new java.util.LinkedHashMap<>();
            this.tracks.forEach((attribute, track) -> {
                if (attribute.isSyncable()) {
                    synced.put(attribute, track);
                }
            });
            return new TimelineDef(this.clock, this.periodTicks, Map.copyOf(synced), this.timeMarkers);
        }

        /** Native Timeline.createTrackSampler, with the clock looked up by id. */
        @SuppressWarnings("unchecked")
        public <Value> AttributeTrackSampler<Value, ?> createTrackSampler(EnvAttribute<Value> attribute, ResourceLocation clockId, EnvClocks clocks) {
            AttributeTrack<Value, ?> track = (AttributeTrack<Value, ?>) this.tracks.get(attribute);
            if (track == null) {
                throw new IllegalStateException("Timeline has no track for " + attribute);
            }
            return track.bakeSampler(attribute, clockId, this.periodTicks, clocks);
        }

        /** Native Timeline.getPeriodCount. */
        public int getPeriodCount(long totalTicks) {
            return this.periodTicks.isEmpty() ? 0 : (int) (totalTicks / this.periodTicks.get().intValue());
        }

        /** Native Timeline.getCurrentTicks. */
        public long getCurrentTicks(long totalTicks) {
            return this.periodTicks.isEmpty() ? totalTicks : totalTicks % this.periodTicks.get().intValue();
        }
    }

    /** Native {@code ResourceKey<ClockTimeMarker>} string form, as the native error messages print it. */
    public static String markerKeyString(ResourceLocation id) {
        return "ResourceKey[" + MARKER_ROOT + " / " + id + "]";
    }

    /** Native {@code ClockTimeMarker}. */
    public record ClockTimeMarker(ResourceKey<WorldClockDef> clock, int ticks, Optional<Integer> periodTicks, boolean showInCommands) {
        public long getRepetitionCount(long totalTicks) {
            if (this.periodTicks.isEmpty()) {
                return totalTicks >= this.ticks ? 1L : 0L;
            }
            int period = this.periodTicks.get();
            return totalTicks / period + (totalTicks % period >= this.ticks ? 1 : 0);
        }

        public long resolveTimeToMoveTo(long totalTicks) {
            if (this.periodTicks.isEmpty()) {
                return this.ticks;
            }
            int period = this.periodTicks.get();
            return totalTicks + durationToNext(period, totalTicks % period, this.ticks);
        }

        public boolean occursAt(long totalTicks) {
            return this.periodTicks.isEmpty() ? this.ticks == totalTicks : this.ticks == totalTicks % this.periodTicks.get().intValue();
        }

        private static long durationToNext(int period, long from, long to) {
            long duration = to - from;
            return duration > 0L ? duration : period + duration;
        }
    }
}
