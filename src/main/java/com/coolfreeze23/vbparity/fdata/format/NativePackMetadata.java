package com.coolfreeze23.vbparity.fdata.format;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.server.packs.FeatureFlagsMetadataSection;
import net.minecraft.server.packs.OverlayMetadataSection;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackCompatibility;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.InclusiveRange;
import net.minecraft.world.flag.FeatureFlagSet;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * FIN-SERVER-22. pack.mcmeta written for the current game:
 * <ul>
 * <li>{@code min_format}/{@code max_format} (a major number or {@code [major, minor]}) are read and checked like the
 * native PackFormat rules, against the current game's formats (data 107.1, resources 88.0);</li>
 * <li>a pack section the native rules reject (or one with only a description) still loads, as the native fallback does
 * (natively "unknown" compatibility; 1.21.1 has no such value, so it shows as "made for a newer version");</li>
 * <li>overlay entries with only {@code min_format}/{@code max_format} apply when that range holds the current game's
 * format. Entries with {@code formats} keep the 1.21.1 test, so packs made for 1.21.1 pick the same overlays.</li>
 * </ul>
 * A pack that is compatible by its 1.21.1 fields stays compatible. Packs that use only 1.21.1 fields are untouched.
 */
public final class NativePackMetadata {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Pattern DIR_VALIDATOR = Pattern.compile("[-_a-zA-Z0-9.]+");
    private static final Codec<InclusiveRange<Integer>> INT_RANGE = InclusiveRange.codec(Codec.INT);

    /** The current game's pack format, major.minor. */
    public record Format(int major, int minor) implements Comparable<Format> {
        @Override
        public int compareTo(Format other) {
            int major = Integer.compare(this.major, other.major);
            return major != 0 ? major : Integer.compare(this.minor, other.minor);
        }
    }

    public static final Format NATIVE_DATA = new Format(107, 1);
    public static final Format NATIVE_RESOURCES = new Format(88, 0);

    /** The outcome: defer to 1.21.1, drop the pack, or this metadata. */
    public record Result(boolean handled, @Nullable Pack.Metadata metadata) {
        static final Result DEFER = new Result(false, null);
        static final Result DROP = new Result(true, null);
    }

    private NativePackMetadata() {
    }

    public static Result read(PackLocationInfo location, Pack.ResourcesSupplier resources, int version) {
        if (!ParityConfig.on(ParityConfig.NATIVE_PACK_METADATA)) {
            return Result.DEFER;
        }
        try (PackResources pack = resources.openPrimary(location)) {
            JsonObject root = rootJson(pack);
            if (root == null || !root.has("pack") || !root.get("pack").isJsonObject()) {
                return Result.DEFER;
            }
            JsonObject section = root.getAsJsonObject("pack");
            JsonObject overlays = root.has("overlays") && root.get("overlays").isJsonObject() ? root.getAsJsonObject("overlays") : null;
            boolean hasNewFields = section.has("min_format") || section.has("max_format");
            Optional<PackMetadataSection> legacy = PackMetadataSection.CODEC.parse(JsonOps.INSTANCE, section).result();
            boolean nativeOverlays = overlays != null && hasNativeOverlayEntries(overlays);
            if (!hasNewFields && legacy.isPresent() && !nativeOverlays) {
                return Result.DEFER;
            }
            boolean data = version == SharedConstants.getCurrentVersion().getPackVersion(PackType.SERVER_DATA);
            Format current = data ? NATIVE_DATA : NATIVE_RESOURCES;
            int lastPreMinor = data ? 81 : 64;

            JsonElement descriptionJson = section.get("description");
            if (descriptionJson == null) {
                LOGGER.warn("Failed to read pack {} metadata: missing description", location.id());
                return Result.DROP;
            }
            Component description = ComponentSerialization.CODEC.parse(JsonOps.INSTANCE, descriptionJson).getOrThrow(JsonParseException::new);

            PackCompatibility compatibility;
            PackCompatibility legacyCompatibility = legacy.map(m -> PackCompatibility.forVersion(Pack.getDeclaredPackVersions(location.id(), m), version))
                .orElse(null);
            if (!hasNewFields && legacyCompatibility != null) {
                compatibility = legacyCompatibility;
            } else {
                Range range = validatePack(section, lastPreMinor);
                if (range == null) {
                    // native FALLBACK_TYPE: unknown compatibility
                    compatibility = legacyCompatibility == PackCompatibility.COMPATIBLE ? PackCompatibility.COMPATIBLE : PackCompatibility.TOO_NEW;
                } else if (legacyCompatibility == PackCompatibility.COMPATIBLE) {
                    compatibility = PackCompatibility.COMPATIBLE;
                } else if (range.max.compareTo(current) < 0) {
                    compatibility = PackCompatibility.TOO_OLD;
                } else {
                    compatibility = current.compareTo(range.min) < 0 ? PackCompatibility.TOO_NEW : PackCompatibility.COMPATIBLE;
                }
            }

            FeatureFlagsMetadataSection features = pack.getMetadataSection(FeatureFlagsMetadataSection.TYPE);
            FeatureFlagSet flags = features != null ? features.flags() : FeatureFlagSet.of();
            List<String> overlayList;
            if (overlays == null) {
                overlayList = List.of();
            } else if (nativeOverlays) {
                overlayList = nativeOverlays(overlays, version, current);
            } else {
                OverlayMetadataSection section121 = pack.getMetadataSection(OverlayMetadataSection.TYPE);
                overlayList = section121 != null ? section121.overlaysForVersion(version) : List.of();
            }
            OverlayMetadataSection neoOverlays = pack.getMetadataSection(OverlayMetadataSection.NEOFORGE_TYPE);
            if (neoOverlays != null) {
                List<String> all = new ArrayList<>(overlayList);
                all.addAll(neoOverlays.overlaysForVersion(version));
                overlayList = List.copyOf(all);
            }
            return new Result(true, new Pack.Metadata(description, compatibility, flags, overlayList, pack.isHidden()));
        } catch (Exception e) {
            LOGGER.warn("Failed to read pack {} metadata", location.id(), e);
            return Result.DROP;
        }
    }

    @Nullable
    private static JsonObject rootJson(PackResources pack) {
        IoSupplier<InputStream> supplier = pack.getRootResource("pack.mcmeta");
        if (supplier == null) {
            return null;
        }
        try (InputStream in = supplier.get(); BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            return GsonHelper.parse(reader);
        } catch (Exception e) {
            return null;
        }
    }

    private static boolean hasNativeOverlayEntries(JsonObject overlays) {
        if (!overlays.has("entries") || !overlays.get("entries").isJsonArray()) {
            return false;
        }
        for (JsonElement entry : overlays.getAsJsonArray("entries")) {
            if (entry.isJsonObject() && !entry.getAsJsonObject().has("formats")
                && (entry.getAsJsonObject().has("min_format") || entry.getAsJsonObject().has("max_format"))) {
                return true;
            }
        }
        return false;
    }

    /** min..max as native PackFormats. */
    record Range(Format min, Format max) {
        boolean contains(Format format) {
            return this.min.compareTo(format) <= 0 && format.compareTo(this.max) <= 0;
        }
    }

    /** Native PackFormat BOTTOM/TOP codec: {@code N}, {@code [N]} or {@code [N, minor]}. */
    private static Format format(JsonElement json, int defaultMinor) {
        if (json.isJsonArray()) {
            JsonArray array = json.getAsJsonArray();
            if (array.isEmpty() || array.size() > 256) {
                throw new JsonParseException("Invalid pack format " + json);
            }
            int major = nonNegative(array.get(0));
            return new Format(major, array.size() > 1 ? nonNegative(array.get(1)) : defaultMinor);
        }
        return new Format(nonNegative(json), defaultMinor);
    }

    private static int nonNegative(JsonElement json) {
        int value = GsonHelper.convertToInt(json, "format");
        if (value < 0) {
            throw new JsonParseException("Value must be non-negative: " + value);
        }
        return value;
    }

    /** Native IntermediaryFormat.validate for the pack section ({@code hasPackFormatField} true, old field not required); null = invalid. */
    @Nullable
    private static Range validatePack(JsonObject section, int lastPreMinor) {
        try {
            Optional<Format> min = section.has("min_format") ? Optional.of(format(section.get("min_format"), 0)) : Optional.empty();
            Optional<Format> max = section.has("max_format") ? Optional.of(format(section.get("max_format"), Integer.MAX_VALUE)) : Optional.empty();
            Optional<Integer> packFormat = section.has("pack_format") ? Optional.of(GsonHelper.getAsInt(section, "pack_format")) : Optional.empty();
            Optional<InclusiveRange<Integer>> supported = section.has("supported_formats")
                ? Optional.of(INT_RANGE.parse(JsonOps.INSTANCE, section.get("supported_formats")).getOrThrow(JsonParseException::new)) : Optional.empty();
            if (min.isPresent() != max.isPresent()) {
                return null;
            }
            if (min.isPresent()) {
                int majorMin = min.get().major();
                int majorMax = max.get().major();
                if (min.get().compareTo(max.get()) > 0) {
                    return null;
                }
                if (majorMin > lastPreMinor) {
                    if (supported.isPresent()) {
                        return null;
                    }
                    if (packFormat.isPresent() && !packFormatFits(packFormat.get(), majorMin, majorMax)) {
                        return null;
                    }
                } else {
                    if (supported.isEmpty()) {
                        return null;
                    }
                    InclusiveRange<Integer> old = supported.get();
                    if (old.minInclusive() != majorMin || old.maxInclusive() != majorMax && old.maxInclusive() != lastPreMinor) {
                        return null;
                    }
                    if (packFormat.isEmpty() || !packFormatFits(packFormat.get(), majorMin, majorMax)) {
                        return null;
                    }
                }
                return new Range(min.get(), max.get());
            }
            if (supported.isPresent()) {
                int lo = supported.get().minInclusive();
                int hi = supported.get().maxInclusive();
                if (hi > lastPreMinor || packFormat.isEmpty() || !packFormatFits(packFormat.get(), lo, hi)) {
                    return null;
                }
                return new Range(new Format(lo, 0), new Format(hi, 0));
            }
            if (packFormat.isPresent()) {
                int main = packFormat.get();
                return main > lastPreMinor ? null : new Range(new Format(main, 0), new Format(main, 0));
            }
            return null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static boolean packFormatFits(int main, int min, int max) {
        return main >= min && main <= max && main >= 15;
    }

    /** Overlay directories: {@code formats} entries by the 1.21.1 test, min/max-only entries by the native range test. */
    private static List<String> nativeOverlays(JsonObject overlays, int version, Format current) {
        JsonArray entries = GsonHelper.getAsJsonArray(overlays, "entries");
        List<String> out = new ArrayList<>();
        for (JsonElement element : entries) {
            JsonObject entry = GsonHelper.convertToJsonObject(element, "overlay entry");
            String directory = GsonHelper.getAsString(entry, "directory");
            if (!DIR_VALIDATOR.matcher(directory).matches()) {
                throw new JsonParseException(directory + " is not accepted directory name");
            }
            if (entry.has("formats")) {
                InclusiveRange<Integer> range = INT_RANGE.parse(JsonOps.INSTANCE, entry.get("formats")).getOrThrow(JsonParseException::new);
                if (range.isValueInRange(version)) {
                    out.add(directory);
                }
            } else if (entry.has("min_format") || entry.has("max_format")) {
                if (!entry.has("min_format") || !entry.has("max_format")) {
                    throw new JsonParseException("Overlay \"" + directory + "\" missing field, must declare both min_format and max_format");
                }
                Range range = new Range(format(entry.get("min_format"), 0), format(entry.get("max_format"), Integer.MAX_VALUE));
                if (range.min.compareTo(range.max) > 0) {
                    throw new JsonParseException("Overlay \"" + directory + "\" min_format is greater than max_format");
                }
                if (range.contains(current)) {
                    out.add(directory);
                }
            } else {
                LOGGER.warn("Unknown or broken overlay entry {}", entry);
            }
        }
        return List.copyOf(out);
    }
}
