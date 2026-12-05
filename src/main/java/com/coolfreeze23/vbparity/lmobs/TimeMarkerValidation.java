package com.coolfreeze23.vbparity.lmobs;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.time.TimeRegistries;
import com.coolfreeze23.vbparity.systems.time.TimeRegistries.TimelineDef;
import com.coolfreeze23.vbparity.systems.time.TimeRegistries.WorldClockDef;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;

/**
 * SYS-22: native {@code Timeline.validateRegistry}. Every timeline adds its time markers to its clock; a marker that a
 * clock already has is a loading error of the second timeline ("... was defined multiple times in <clock>"), which makes
 * the registry load fail, so a datapack with such timelines is refused as natively. 1.21.1 kept the later marker and only
 * logged.
 */
public final class TimeMarkerValidation {
    /** The timeline registry of the registry load running on this thread, with that load's error map. */
    private static final ThreadLocal<Object[]> TRACKED = new ThreadLocal<>();

    private TimeMarkerValidation() {
    }

    public static void track(Registry<?> registry, Map<?, Exception> loadingErrors) {
        if (registry.key().equals(TimeRegistries.TIMELINE)) {
            TRACKED.set(new Object[]{registry, loadingErrors});
        }
    }

    @SuppressWarnings("unchecked")
    public static void validateTracked(Map<Object, Exception> loadingErrors) {
        Object[] tracked = TRACKED.get();
        if (tracked == null || tracked[1] != loadingErrors) {
            return;
        }
        TRACKED.remove();
        if (ParityConfig.on(ParityConfig.NATIVE_TIME)) {
            validate((Registry<TimelineDef>) tracked[0], loadingErrors);
        }
    }

    public static void validate(Registry<TimelineDef> timelines, Map<Object, Exception> loadingErrors) {
        Map<Holder<WorldClockDef>, Set<ResourceLocation>> byClock = new HashMap<>();
        timelines.holders().forEach(timeline -> {
            Holder<WorldClockDef> clock = timeline.value().clock();
            Set<ResourceLocation> markers = byClock.computeIfAbsent(clock, c -> new HashSet<>());
            for (ResourceLocation marker : timeline.value().timeMarkers().keySet()) {
                if (!markers.add(marker)) {
                    String clockName = clock.unwrapKey().map(k -> k.location().toString()).orElse("[unregistered]");
                    loadingErrors.put(timeline.key(), new IllegalStateException(
                            TimeRegistries.markerKeyString(marker) + " was defined multiple times in " + clockName));
                }
            }
        });
    }
}
