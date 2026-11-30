package com.coolfreeze23.vbparity.vui.debug;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vclient.Switch;
import com.coolfreeze23.vbparity.vui.mixin.client.DebugScreenOverlayAccessor;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

/**
 * Native DebugScreenEntryList: the status of every debug entry (always on / in overlay / never), the selected
 * profile, persisted in debug-profile.json in the game directory ({"profile":"default"} or {"custom":{...}} with a
 * DataVersion). The overlay's visibility is 1.21.1's renderDebug flag (F3), so every 1.21.1 caller keeps working.
 */
public final class DebugEntryList {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Codec<Map<ResourceLocation, DebugEntryStatus>> CUSTOM_CODEC = Codec.unboundedMap(ResourceLocation.CODEC, DebugEntryStatus.CODEC);
    private static final Codec<Serialized> CODEC = RecordCodecBuilder.create(i -> i.group(
        DebugProfile.CODEC.optionalFieldOf("profile").forGetter(Serialized::profile),
        CUSTOM_CODEC.optionalFieldOf("custom").forGetter(Serialized::custom)).apply(i, Serialized::new));
    private static DebugEntryList instance;

    private final Map<ResourceLocation, DebugEntryStatus> allStatuses = new HashMap<>();
    private DebugProfile profile;
    private final File file;
    private long version;

    private record Serialized(Optional<DebugProfile> profile, Optional<Map<ResourceLocation, DebugEntryStatus>> custom) {
    }

    private DebugEntryList(File gameDirectory) {
        this.file = new File(gameDirectory, "debug-profile.json");
        this.load();
    }

    public static boolean on() {
        return Switch.on(ParityConfig.NATIVE_DEBUG_SCREEN);
    }

    public static DebugEntryList get() {
        if (instance == null) {
            instance = new DebugEntryList(Minecraft.getInstance().gameDirectory);
        }
        return instance;
    }

    public void load() {
        try {
            if (!this.file.isFile()) {
                this.resetToProfile(DebugProfile.DEFAULT);
                return;
            }
            JsonElement json = JsonParser.parseString(Files.readString(this.file.toPath(), StandardCharsets.UTF_8));
            Serialized data = CODEC.parse(JsonOps.INSTANCE, json).getOrThrow(error -> new IOException("Could not parse debug profile JSON: " + error));
            if (data.profile().isPresent()) {
                this.resetToProfile(data.profile().get());
            } else {
                this.allStatuses.clear();
                this.allStatuses.putAll(data.custom().orElse(Map.of()));
                this.profile = null;
            }
        } catch (RuntimeException | IOException e) {
            LOGGER.error("Couldn't read debug profile file {}, resetting to default", this.file, e);
            this.resetToProfile(DebugProfile.DEFAULT);
            this.save();
        }
        this.version++;
    }

    private void resetToProfile(DebugProfile profile) {
        this.profile = profile;
        this.allStatuses.clear();
        this.allStatuses.putAll(NativeDebugEntries.PROFILES.get(profile));
    }

    public void loadProfile(DebugProfile profile) {
        this.resetToProfile(profile);
        this.version++;
    }

    public DebugEntryStatus getStatus(ResourceLocation id) {
        return this.allStatuses.getOrDefault(id, DebugEntryStatus.NEVER);
    }

    public void setStatus(ResourceLocation id, DebugEntryStatus status) {
        this.profile = null;
        this.allStatuses.put(id, status);
        this.version++;
        this.save();
    }

    /** Native toggleStatus (used by the F3 key combinations): returns whether the entry is now on. */
    public boolean toggleStatus(ResourceLocation id) {
        DebugEntryStatus status = this.allStatuses.get(id);
        if (status == null) {
            this.setStatus(id, DebugEntryStatus.ALWAYS_ON);
            return true;
        }
        switch (status) {
            case ALWAYS_ON -> {
                this.setStatus(id, DebugEntryStatus.NEVER);
                return false;
            }
            case IN_OVERLAY -> {
                if (this.isOverlayVisible()) {
                    this.setStatus(id, DebugEntryStatus.NEVER);
                    return false;
                }
                this.setStatus(id, DebugEntryStatus.ALWAYS_ON);
                return true;
            }
            default -> {
                this.setStatus(id, this.isOverlayVisible() ? DebugEntryStatus.IN_OVERLAY : DebugEntryStatus.ALWAYS_ON);
                return true;
            }
        }
    }

    public boolean isOverlayVisible() {
        Minecraft mc = Minecraft.getInstance();
        return mc.getDebugOverlay() != null && ((DebugScreenOverlayAccessor) mc.getDebugOverlay()).vbp$renderDebug();
    }

    /** Native isCurrentlyEnabled: on (always, or in the visible overlay) and allowed with the current reduced-info state. */
    public boolean isCurrentlyEnabled(ResourceLocation id) {
        DebugEntryStatus status = this.getStatus(id);
        if (status == DebugEntryStatus.ALWAYS_ON || status == DebugEntryStatus.IN_OVERLAY && this.isOverlayVisible()) {
            NativeDebugEntries.Entry entry = NativeDebugEntries.get(id);
            return entry != null && entry.isAllowed(Minecraft.getInstance().showOnlyReducedInfo());
        }
        return false;
    }

    /** Native getCurrentlyEnabled, sorted like native Identifier.compareTo (path first, then namespace). */
    public List<ResourceLocation> getCurrentlyEnabled() {
        List<ResourceLocation> list = new ArrayList<>();
        for (ResourceLocation id : this.allStatuses.keySet()) {
            if (this.isCurrentlyEnabled(id)) {
                list.add(id);
            }
        }
        list.sort((a, b) -> {
            int c = a.getPath().compareTo(b.getPath());
            return c != 0 ? c : a.getNamespace().compareTo(b.getNamespace());
        });
        return list;
    }

    public boolean isUsingProfile(DebugProfile profile) {
        return this.profile == profile;
    }

    public long version() {
        return this.version;
    }

    public void save() {
        Serialized data = new Serialized(Optional.ofNullable(this.profile), this.profile == null ? Optional.of(Map.copyOf(this.allStatuses)) : Optional.empty());
        try {
            JsonElement json = CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow();
            if (json instanceof JsonObject object) {
                object.addProperty("DataVersion", SharedConstants.getCurrentVersion().getDataVersion().getVersion());
            }
            Files.writeString(this.file.toPath(), json.toString(), StandardCharsets.UTF_8);
        } catch (RuntimeException | IOException e) {
            LOGGER.error("Failed to save debug profile file {}", this.file, e);
        }
    }
}
