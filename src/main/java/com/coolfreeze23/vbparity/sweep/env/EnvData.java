package com.coolfreeze23.vbparity.sweep.env;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.sweep.env.mixin.AmbientParticleSettingsAccessor;
import com.coolfreeze23.vbparity.sweep.env.modifier.FloatModifier;
import com.coolfreeze23.vbparity.systems.time.TimeRegistries;
import com.coolfreeze23.vbparity.systems.time.TimeRegistries.TimelineDef;
import com.coolfreeze23.vbparity.systems.time.TimeRegistries.WorldClockDef;
import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.Musics;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.DimensionType;
import org.jetbrains.annotations.Nullable;

/**
 * The environment-attribute sources of one set of loaded registries: per dimension type its attribute map (the
 * native {@code attributes} field when the file has one, else the native map of its kind built from the 1.21.1 fields),
 * its timelines and default clock; per biome its attribute map (native field, else derived from 1.21.1 biome effects
 * and tags with the few native data corrections listed in {@link #biomeCorrections}); and every timeline.
 * <p>
 * The derivation is how 26.2 itself moved these values out of the 1.21.1 fields: e.g. {@code bed_works} became
 * {@code gameplay/bed_rule}, {@code ultrawarm} became {@code water_evaporates}/{@code fast_lava}/the lava dripstone
 * particle, {@code piglin_safe} became {@code piglins_zombify}, {@code has_raids} became {@code can_start_raid},
 * {@code natural} became {@code nether_portal_spawns_piglin}, the biome {@code sky_color}/{@code fog_color}/
 * {@code water_fog_color}/{@code music}/{@code particle}/sound fields became attributes, and the biome tags
 * {@code snow_golem_melts}, {@code increased_fire_burnout}, {@code without_patrol_spawns},
 * {@code has_closer_water_fog} and {@code plays_underwater_music} became attributes of those biomes. Checked against
 * every 26.2 vanilla biome and dimension file: the derived maps give the native values.
 */
public final class EnvData {
    public static final ResourceLocation IN_OVERWORLD = ResourceLocation.withDefaultNamespace("in_overworld");
    public static final ResourceLocation IN_NETHER = ResourceLocation.withDefaultNamespace("in_nether");
    public static final ResourceLocation IN_END = ResourceLocation.withDefaultNamespace("in_end");
    public static final ResourceLocation UNIVERSAL = ResourceLocation.withDefaultNamespace("universal");

    /** One dimension type's sources. {@code visuals}: the client renders this dimension through the attributes. */
    public record DimEnv(EnvAttributeMap attributes, List<ResourceLocation> timelines, Optional<ResourceLocation> defaultClock, boolean visuals) {
    }

    public final Map<ResourceLocation, DimEnv> dimensions;
    public final Map<ResourceLocation, EnvAttributeMap> biomes;
    public final Map<ResourceLocation, TimelineDef> timelines;
    /** Clock id of each timeline (native {@code Timeline.clock}). */
    public final Map<ResourceLocation, ResourceLocation> timelineClocks;

    public EnvData(Map<ResourceLocation, DimEnv> dimensions, Map<ResourceLocation, EnvAttributeMap> biomes,
                   Map<ResourceLocation, TimelineDef> timelines, Map<ResourceLocation, ResourceLocation> timelineClocks) {
        this.dimensions = dimensions;
        this.biomes = biomes;
        this.timelines = timelines;
        this.timelineClocks = timelineClocks;
    }

    // ------------------------------------------------------------------ server build

    public static EnvData build(RegistryAccess access) {
        RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, access);
        Map<ResourceLocation, TimelineDef> timelines = new LinkedHashMap<>();
        Map<ResourceLocation, ResourceLocation> clocks = new LinkedHashMap<>();
        Optional<? extends Registry<TimelineDef>> timelineRegistry = access.registry(TimeRegistries.TIMELINE);
        timelineRegistry.ifPresent(registry -> registry.holders().forEach(holder -> {
            ResourceLocation id = holder.key().location();
            timelines.put(id, holder.value());
            holder.value().clock().unwrapKey().ifPresent(clock -> clocks.put(id, clock.location()));
        }));

        Map<ResourceLocation, DimEnv> dimensions = new LinkedHashMap<>();
        access.registryOrThrow(Registries.DIMENSION_TYPE).holders().forEach(holder -> {
            try {
                dimensions.put(holder.key().location(), dimension(holder.key(), holder.value(), ops, timelineRegistry.orElse(null)));
            } catch (RuntimeException e) {
                VBParity.LOG.error("Environment attributes of dimension type {} could not be read", holder.key().location(), e);
            }
        });

        Map<ResourceLocation, EnvAttributeMap> biomes = new LinkedHashMap<>();
        access.registryOrThrow(Registries.BIOME).holders().forEach(holder -> {
            try {
                biomes.put(holder.key().location(), biome(holder, ops));
            } catch (RuntimeException e) {
                VBParity.LOG.error("Environment attributes of biome {} could not be read", holder.key().location(), e);
            }
        });
        return new EnvData(dimensions, biomes, timelines, clocks);
    }

    /** One dimension type's sources (as {@link #build} reads them), for a decoded type. */
    public static DimEnv forDimension(ResourceKey<DimensionType> key, DimensionType type, RegistryAccess access) {
        return dimension(key, type, RegistryOps.create(JsonOps.INSTANCE, access), access.registry(TimeRegistries.TIMELINE).orElse(null));
    }

    /** One biome's attribute map (as {@link #build} reads it). */
    public static EnvAttributeMap forBiome(Holder<Biome> biome, RegistryAccess access) {
        JsonElement explicit = EnvSources.extra(biome.value(), "attributes");
        if (explicit != null) {
            return EnvAttributeMap.CODEC_ONLY_POSITIONAL.parse(RegistryOps.create(JsonOps.INSTANCE, access), explicit).getOrThrow();
        }
        return deriveBiome(biome);
    }

    private static boolean isVanillaType(ResourceKey<DimensionType> key) {
        return key.equals(BuiltinDimensionTypes.OVERWORLD) || key.equals(BuiltinDimensionTypes.OVERWORLD_CAVES)
                || key.equals(BuiltinDimensionTypes.NETHER) || key.equals(BuiltinDimensionTypes.END);
    }

    private static DimEnv dimension(ResourceKey<DimensionType> key, DimensionType type, RegistryOps<JsonElement> ops, @Nullable Registry<TimelineDef> timelineRegistry) {
        ResourceLocation effects = type.effectsLocation();
        boolean overworldFx = BuiltinDimensionTypes.OVERWORLD_EFFECTS.equals(effects);
        boolean netherFx = BuiltinDimensionTypes.NETHER_EFFECTS.equals(effects);
        boolean endFx = BuiltinDimensionTypes.END_EFFECTS.equals(effects);

        JsonElement explicit = EnvSources.extra(type, "attributes");
        EnvAttributeMap attributes;
        if (explicit != null) {
            attributes = EnvAttributeMap.CODEC.parse(ops, explicit).getOrThrow();
        } else {
            attributes = deriveDimension(key, type, overworldFx, netherFx, endFx);
        }

        List<ResourceLocation> timelines = new ArrayList<>();
        JsonElement explicitTimelines = EnvSources.extra(type, "timelines");
        if (explicitTimelines != null && timelineRegistry != null) {
            HolderSet<TimelineDef> set = RegistryCodecs.homogeneousList(TimeRegistries.TIMELINE).parse(ops, explicitTimelines).getOrThrow();
            set.forEach(h -> h.unwrapKey().ifPresent(k -> timelines.add(k.location())));
        } else if (timelineRegistry != null) {
            ResourceLocation tag;
            if (type.hasFixedTime()) {
                tag = netherFx ? IN_NETHER : endFx ? IN_END : UNIVERSAL;
            } else {
                tag = IN_OVERWORLD;
            }
            timelineRegistry.getTag(TagKey.create(TimeRegistries.TIMELINE, tag))
                    .ifPresent(set -> set.forEach(h -> h.unwrapKey().ifPresent(k -> timelines.add(k.location()))));
        }

        Optional<ResourceLocation> defaultClock;
        JsonElement explicitClock = EnvSources.extra(type, "default_clock");
        if (explicitClock != null) {
            defaultClock = WorldClockDef.CODEC.parse(ops, explicitClock).result().flatMap(Holder::unwrapKey).map(ResourceKey::location);
        } else if (key.equals(BuiltinDimensionTypes.END) || endFx && type.hasFixedTime()) {
            defaultClock = Optional.of(TimeRegistries.THE_END.location());
        } else if (!type.hasFixedTime()) {
            defaultClock = Optional.of(TimeRegistries.OVERWORLD.location());
        } else {
            defaultClock = Optional.empty();
        }

        boolean visuals = explicit != null || isVanillaType(key) || (overworldFx || netherFx || endFx) && (!type.hasFixedTime() || netherFx || endFx);
        return new DimEnv(attributes, List.copyOf(timelines), defaultClock, visuals);
    }

    /** Native DimensionTypes maps for each effects kind, with the gameplay attributes read from the 1.21.1 fields. */
    static EnvAttributeMap deriveDimension(ResourceKey<DimensionType> key, DimensionType type, boolean overworldFx, boolean netherFx, boolean endFx) {
        EnvAttributeMap.Builder b = EnvAttributeMap.builder();
        if (overworldFx) {
            b.set(EnvAttributes.FOG_COLOR, -4138753)
                    .set(EnvAttributes.SKY_COLOR, 0xFF78A7FF)
                    .set(EnvAttributes.AMBIENT_LIGHT_COLOR, -16119286)
                    .set(EnvAttributes.CLOUD_COLOR, NArgb.white(0.8F))
                    .set(EnvAttributes.CLOUD_HEIGHT, 192.33F)
                    .set(EnvAttributes.BACKGROUND_MUSIC, BackgroundMusic.OVERWORLD)
                    .set(EnvAttributes.AMBIENT_SOUNDS, AmbientSounds.LEGACY_CAVE_SETTINGS);
        } else if (netherFx) {
            b.set(EnvAttributes.FOG_START_DISTANCE, 10.0F)
                    .set(EnvAttributes.FOG_END_DISTANCE, 96.0F)
                    .set(EnvAttributes.SKY_LIGHT_COLOR, WeatherAttributes.NIGHT_SKY_LIGHT_COLOR)
                    .set(EnvAttributes.SKY_LIGHT_FACTOR, 0.0F)
                    .set(EnvAttributes.AMBIENT_LIGHT_COLOR, -13621215);
        } else if (endFx) {
            b.set(EnvAttributes.FOG_COLOR, -15199464)
                    .set(EnvAttributes.SKY_LIGHT_COLOR, -5480243)
                    .set(EnvAttributes.SKY_COLOR, -16777216)
                    .set(EnvAttributes.SKY_LIGHT_FACTOR, 0.0F)
                    .set(EnvAttributes.AMBIENT_LIGHT_COLOR, -12630209)
                    .set(EnvAttributes.BACKGROUND_MUSIC, new BackgroundMusic(Musics.END))
                    .set(EnvAttributes.AMBIENT_SOUNDS, AmbientSounds.LEGACY_CAVE_SETTINGS);
        }
        b.set(EnvAttributes.BED_RULE, type.bedWorks() ? BedRule.CAN_SLEEP_WHEN_DARK : BedRule.EXPLODES);
        // 26.3: the overworld sets DESTROY_ON_LEAVE, the Nether and the End (the dimensions whose beds explode) DESTROY_ON_USE.
        b.set(EnvAttributes.STRAW_BED_RULE, type.bedWorks() ? StrawBedRule.DESTROY_ON_LEAVE : StrawBedRule.DESTROY_ON_USE);
        b.set(EnvAttributes.RESPAWN_ANCHOR_WORKS, type.respawnAnchorWorks());
        if (type.natural()) {
            b.set(EnvAttributes.NETHER_PORTAL_SPAWNS_PIGLINS, true);
        }
        if (type.ultraWarm()) {
            b.set(EnvAttributes.WATER_EVAPORATES, true)
                    .set(EnvAttributes.FAST_LAVA, true)
                    .set(EnvAttributes.SNOW_GOLEM_MELTS, true)
                    .set(EnvAttributes.DEFAULT_DRIPSTONE_PARTICLE, ParticleTypes.DRIPPING_DRIPSTONE_LAVA);
        }
        if (type.piglinSafe()) {
            b.set(EnvAttributes.PIGLINS_ZOMBIFY, false);
        }
        if (!type.hasRaids()) {
            b.set(EnvAttributes.CAN_START_RAID, false);
        }
        if (type.fixedTime().isPresent()) {
            // 1.21.1 darkens a fixed-time sky by its fixed time of day (no weather): Nether 18000 gives 4, the End 6000 gives 15.
            float timeOfDay = type.timeOfDay(type.fixedTime().getAsLong());
            double d2 = 0.5 + 2.0 * Mth.clamp((double) Mth.cos(timeOfDay * (float) (Math.PI * 2)), -0.25, 0.25);
            int skyDarken = (int) ((1.0 - d2) * 11.0);
            if (skyDarken != 0) {
                b.set(EnvAttributes.SKY_LIGHT_LEVEL, 15.0F - skyDarken);
            }
        }
        return b.build();
    }

    private static EnvAttributeMap biome(Holder.Reference<Biome> holder, RegistryOps<JsonElement> ops) {
        JsonElement explicit = EnvSources.extra(holder.value(), "attributes");
        if (explicit != null) {
            return EnvAttributeMap.CODEC_ONLY_POSITIONAL.parse(ops, explicit).getOrThrow();
        }
        return deriveBiome(holder);
    }

    private static final int DEFAULT_OVERWORLD_FOG = 0xC0D8FF;
    private static final int DEFAULT_WATER_FOG = 0x050533;

    static EnvAttributeMap deriveBiome(Holder<Biome> holder) {
        Biome biome = holder.value();
        BiomeSpecialEffects effects = biome.getSpecialEffects();
        ResourceLocation id = holder.unwrapKey().map(ResourceKey::location).orElse(null);
        boolean nether = holder.is(BiomeTags.IS_NETHER);
        boolean end = holder.is(BiomeTags.IS_END);
        EnvAttributeMap.Builder b = EnvAttributeMap.builder();
        if (!nether && !end) {
            b.set(EnvAttributes.SKY_COLOR, NArgb.opaque(effects.getSkyColor()));
        }
        // The End dimension's fog is 1.21.1's biome fog x 0.15, which native keeps on the dimension instead.
        if (!end && (effects.getFogColor() & 0xFFFFFF) != DEFAULT_OVERWORLD_FOG) {
            b.set(EnvAttributes.FOG_COLOR, NArgb.opaque(effects.getFogColor()));
        }
        if ((effects.getWaterFogColor() & 0xFFFFFF) != DEFAULT_WATER_FOG) {
            b.set(EnvAttributes.WATER_FOG_COLOR, NArgb.opaque(effects.getWaterFogColor()));
        }
        if (holder.is(BiomeTags.HAS_CLOSER_WATER_FOG)) {
            b.modify(EnvAttributes.WATER_FOG_END_DISTANCE, FloatModifier.MULTIPLY, 0.85F);
        }
        Optional<net.minecraft.sounds.Music> music = effects.getBackgroundMusic();
        boolean frozenOcean = id != null && "minecraft".equals(id.getNamespace())
                && ("frozen_ocean".equals(id.getPath()) || "deep_frozen_ocean".equals(id.getPath()));
        if (holder.is(BiomeTags.PLAYS_UNDERWATER_MUSIC) && !frozenOcean) {
            BackgroundMusic base = music.map(BackgroundMusic::new).orElse(BackgroundMusic.OVERWORLD);
            b.set(EnvAttributes.BACKGROUND_MUSIC, base.withUnderwater(Musics.UNDER_WATER));
        } else if (music.isPresent()) {
            b.set(EnvAttributes.BACKGROUND_MUSIC, new BackgroundMusic(music.get()));
        }
        effects.getAmbientParticleSettings().ifPresent(p -> b.set(EnvAttributes.AMBIENT_PARTICLES,
                AmbientParticle.of(p.getOptions(), ((AmbientParticleSettingsAccessor) p).vbparity$probability())));
        boolean mood = effects.getAmbientMoodSettings().isPresent()
                && effects.getAmbientMoodSettings().get().getSoundEvent().value() != net.minecraft.sounds.SoundEvents.AMBIENT_CAVE.value();
        if (effects.getAmbientLoopSoundEvent().isPresent() || mood || effects.getAmbientAdditionsSettings().isPresent()) {
            b.set(EnvAttributes.AMBIENT_SOUNDS, new AmbientSounds(effects.getAmbientLoopSoundEvent(),
                    effects.getAmbientMoodSettings(), effects.getAmbientAdditionsSettings().map(List::of).orElse(List.of())));
        }
        if (holder.is(BiomeTags.SNOW_GOLEM_MELTS)) {
            b.set(EnvAttributes.SNOW_GOLEM_MELTS, true);
        }
        if (holder.is(BiomeTags.INCREASED_FIRE_BURNOUT)) {
            b.set(EnvAttributes.INCREASED_FIRE_BURNOUT, true);
        }
        if (holder.is(BiomeTags.WITHOUT_PATROL_SPAWNS)) {
            b.set(EnvAttributes.CAN_PILLAGER_PATROL_SPAWN, false);
        }
        biomeCorrections(id, b);
        return b.build();
    }

    /** Native biome data 1.21.1 fields cannot express: the pale garden is silent (no music, music volume 0). */
    private static void biomeCorrections(@Nullable ResourceLocation id, EnvAttributeMap.Builder b) {
        if (id != null && id.equals(ResourceLocation.withDefaultNamespace("pale_garden"))) {
            b.set(EnvAttributes.BACKGROUND_MUSIC, BackgroundMusic.EMPTY);
            b.set(EnvAttributes.MUSIC_VOLUME, 0.0F);
        }
    }

    // ------------------------------------------------------------------ network form (syncable attributes only)

    public CompoundTag toNetwork(RegistryAccess access) {
        DynamicOps<Tag> ops = RegistryOps.create(NbtOps.INSTANCE, access);
        CompoundTag root = new CompoundTag();
        CompoundTag dims = new CompoundTag();
        this.dimensions.forEach((id, dim) -> {
            CompoundTag d = new CompoundTag();
            EnvAttributeMap.NETWORK_CODEC.encodeStart(ops, dim.attributes()).result().ifPresent(t -> d.put("attributes", t));
            ListTag tl = new ListTag();
            dim.timelines().forEach(t -> tl.add(StringTag.valueOf(t.toString())));
            d.put("timelines", tl);
            dim.defaultClock().ifPresent(c -> d.putString("default_clock", c.toString()));
            d.putBoolean("visuals", dim.visuals());
            dims.put(id.toString(), d);
        });
        root.put("dimensions", dims);
        CompoundTag biomes = new CompoundTag();
        this.biomes.forEach((id, map) -> EnvAttributeMap.NETWORK_CODEC.encodeStart(ops, map).result().ifPresent(t -> biomes.put(id.toString(), t)));
        root.put("biomes", biomes);
        CompoundTag timelines = new CompoundTag();
        this.timelines.forEach((id, timeline) -> {
            CompoundTag t = new CompoundTag();
            TimelineDef synced = timeline.syncable();
            t.putString("clock", this.timelineClocks.getOrDefault(id, TimeRegistries.OVERWORLD.location()).toString());
            synced.periodTicks().ifPresent(p -> t.putInt("period_ticks", p));
            TRACKS_NETWORK.encodeStart(ops, synced.tracks()).result().ifPresent(tracks -> t.put("tracks", tracks));
            timelines.put(id.toString(), t);
        });
        root.put("timelines", timelines);
        return root;
    }

    private static final Codec<Map<EnvAttribute<?>, AttributeTrack<?, ?>>> TRACKS_NETWORK =
            Codec.dispatchedMap(EnvAttributes.CODEC, net.minecraft.Util.memoize(AttributeTrack::createCodec));

    public static EnvData fromNetwork(CompoundTag root, RegistryAccess access) {
        DynamicOps<Tag> ops = RegistryOps.create(NbtOps.INSTANCE, access);
        Map<ResourceLocation, DimEnv> dimensions = new LinkedHashMap<>();
        CompoundTag dims = root.getCompound("dimensions");
        for (String key : dims.getAllKeys()) {
            CompoundTag d = dims.getCompound(key);
            EnvAttributeMap attributes = d.contains("attributes")
                    ? EnvAttributeMap.CODEC.parse(ops, d.get("attributes")).result().orElse(EnvAttributeMap.EMPTY) : EnvAttributeMap.EMPTY;
            List<ResourceLocation> timelines = new ArrayList<>();
            ListTag tl = d.getList("timelines", Tag.TAG_STRING);
            for (int i = 0; i < tl.size(); i++) {
                ResourceLocation t = ResourceLocation.tryParse(tl.getString(i));
                if (t != null) {
                    timelines.add(t);
                }
            }
            Optional<ResourceLocation> clock = d.contains("default_clock") ? Optional.ofNullable(ResourceLocation.tryParse(d.getString("default_clock"))) : Optional.empty();
            ResourceLocation id = ResourceLocation.tryParse(key);
            if (id != null) {
                dimensions.put(id, new DimEnv(attributes, List.copyOf(timelines), clock, d.getBoolean("visuals")));
            }
        }
        Map<ResourceLocation, EnvAttributeMap> biomes = new LinkedHashMap<>();
        CompoundTag bs = root.getCompound("biomes");
        for (String key : bs.getAllKeys()) {
            ResourceLocation id = ResourceLocation.tryParse(key);
            if (id != null) {
                EnvAttributeMap.CODEC.parse(ops, bs.get(key)).result().ifPresent(map -> biomes.put(id, map));
            }
        }
        Map<ResourceLocation, TimelineDef> timelines = new LinkedHashMap<>();
        Map<ResourceLocation, ResourceLocation> clocks = new LinkedHashMap<>();
        CompoundTag ts = root.getCompound("timelines");
        for (String key : ts.getAllKeys()) {
            ResourceLocation id = ResourceLocation.tryParse(key);
            CompoundTag t = ts.getCompound(key);
            ResourceLocation clock = ResourceLocation.tryParse(t.getString("clock"));
            if (id == null || clock == null) {
                continue;
            }
            Map<EnvAttribute<?>, AttributeTrack<?, ?>> tracks = t.contains("tracks")
                    ? TRACKS_NETWORK.parse(ops, t.get("tracks")).result().orElse(Map.of()) : Map.of();
            Optional<Integer> period = t.contains("period_ticks") ? Optional.of(t.getInt("period_ticks")) : Optional.empty();
            timelines.put(id, new TimelineDef(Holder.direct(new WorldClockDef()), period, tracks, Map.of()));
            clocks.put(id, clock);
        }
        return new EnvData(dimensions, biomes, timelines, clocks);
    }
}
