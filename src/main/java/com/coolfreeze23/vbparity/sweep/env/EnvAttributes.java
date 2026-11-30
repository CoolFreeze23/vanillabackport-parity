package com.coolfreeze23.vbparity.sweep.env;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.schedule.Activity;

/**
 * Native 26.2 {@code EnvironmentAttributes}: every attribute with its native id, type, default, range and flags. They
 * are kept in a fixed id map here (the native registry {@code minecraft:environment_attribute} is static, built-in and
 * never synced as data, so a map behaves the same for codecs and commands).
 */
public final class EnvAttributes {
    private static final Map<ResourceLocation, EnvAttribute<?>> BY_ID = new LinkedHashMap<>();

    private EnvAttributes() {
    }

    public static final EnvAttribute<Integer> FOG_COLOR = register(
      "visual/fog_color", EnvAttribute.builder(AttributeTypes.RGB_COLOR).defaultValue(0).spatiallyInterpolated().syncable()
   );
    public static final EnvAttribute<Float> FOG_START_DISTANCE = register(
      "visual/fog_start_distance", EnvAttribute.builder(AttributeTypes.FLOAT).defaultValue(0.0F).spatiallyInterpolated().syncable()
   );
    public static final EnvAttribute<Float> FOG_END_DISTANCE = register(
      "visual/fog_end_distance",
      EnvAttribute.builder(AttributeTypes.FLOAT).defaultValue(1024.0F).valueRange(AttributeRange.NON_NEGATIVE_FLOAT).spatiallyInterpolated().syncable()
   );
    public static final EnvAttribute<Float> SKY_FOG_END_DISTANCE = register(
      "visual/sky_fog_end_distance",
      EnvAttribute.builder(AttributeTypes.FLOAT).defaultValue(512.0F).valueRange(AttributeRange.NON_NEGATIVE_FLOAT).spatiallyInterpolated().syncable()
   );
    public static final EnvAttribute<Float> CLOUD_FOG_END_DISTANCE = register(
      "visual/cloud_fog_end_distance",
      EnvAttribute.builder(AttributeTypes.FLOAT).defaultValue(2048.0F).valueRange(AttributeRange.NON_NEGATIVE_FLOAT).spatiallyInterpolated().syncable()
   );
    public static final EnvAttribute<Integer> WATER_FOG_COLOR = register(
      "visual/water_fog_color", EnvAttribute.builder(AttributeTypes.RGB_COLOR).defaultValue(-16448205).spatiallyInterpolated().syncable()
   );
    public static final EnvAttribute<Float> WATER_FOG_START_DISTANCE = register(
      "visual/water_fog_start_distance", EnvAttribute.builder(AttributeTypes.FLOAT).defaultValue(-8.0F).spatiallyInterpolated().syncable()
   );
    public static final EnvAttribute<Float> WATER_FOG_END_DISTANCE = register(
      "visual/water_fog_end_distance",
      EnvAttribute.builder(AttributeTypes.FLOAT).defaultValue(96.0F).valueRange(AttributeRange.NON_NEGATIVE_FLOAT).spatiallyInterpolated().syncable()
   );
    public static final EnvAttribute<Integer> SKY_COLOR = register(
      "visual/sky_color", EnvAttribute.builder(AttributeTypes.RGB_COLOR).defaultValue(0).spatiallyInterpolated().syncable()
   );
    public static final EnvAttribute<Integer> SUNRISE_SUNSET_COLOR = register(
      "visual/sunrise_sunset_color", EnvAttribute.builder(AttributeTypes.ARGB_COLOR).defaultValue(0).spatiallyInterpolated().syncable()
   );
    public static final EnvAttribute<Integer> CLOUD_COLOR = register(
      "visual/cloud_color", EnvAttribute.builder(AttributeTypes.ARGB_COLOR).defaultValue(0).spatiallyInterpolated().syncable()
   );
    public static final EnvAttribute<Float> CLOUD_HEIGHT = register(
      "visual/cloud_height", EnvAttribute.builder(AttributeTypes.FLOAT).defaultValue(192.33F).spatiallyInterpolated().syncable()
   );
    public static final EnvAttribute<Float> SUN_ANGLE = register(
      "visual/sun_angle", EnvAttribute.builder(AttributeTypes.ANGLE_DEGREES).defaultValue(0.0F).spatiallyInterpolated().syncable()
   );
    public static final EnvAttribute<Float> MOON_ANGLE = register(
      "visual/moon_angle", EnvAttribute.builder(AttributeTypes.ANGLE_DEGREES).defaultValue(0.0F).spatiallyInterpolated().syncable()
   );
    public static final EnvAttribute<Float> STAR_ANGLE = register(
      "visual/star_angle", EnvAttribute.builder(AttributeTypes.ANGLE_DEGREES).defaultValue(0.0F).spatiallyInterpolated().syncable()
   );
    public static final EnvAttribute<NMoonPhase> MOON_PHASE = register(
      "visual/moon_phase", EnvAttribute.builder(AttributeTypes.MOON_PHASE).defaultValue(NMoonPhase.FULL_MOON).syncable()
   );
    public static final EnvAttribute<Float> STAR_BRIGHTNESS = register(
      "visual/star_brightness",
      EnvAttribute.builder(AttributeTypes.FLOAT).defaultValue(0.0F).valueRange(AttributeRange.UNIT_FLOAT).spatiallyInterpolated().syncable()
   );
    public static final EnvAttribute<Integer> BLOCK_LIGHT_TINT = register(
      "visual/block_light_tint", EnvAttribute.builder(AttributeTypes.RGB_COLOR).defaultValue(-10100).spatiallyInterpolated().syncable()
   );
    public static final EnvAttribute<Integer> SKY_LIGHT_COLOR = register(
      "visual/sky_light_color", EnvAttribute.builder(AttributeTypes.RGB_COLOR).defaultValue(-1).spatiallyInterpolated().syncable()
   );
    public static final EnvAttribute<Float> SKY_LIGHT_FACTOR = register(
      "visual/sky_light_factor",
      EnvAttribute.builder(AttributeTypes.FLOAT).defaultValue(1.0F).valueRange(AttributeRange.UNIT_FLOAT).spatiallyInterpolated().syncable()
   );
    public static final EnvAttribute<Integer> NIGHT_VISION_COLOR = register(
      "visual/night_vision_color", EnvAttribute.builder(AttributeTypes.RGB_COLOR).defaultValue(-6710887).spatiallyInterpolated().syncable()
   );
    public static final EnvAttribute<Integer> AMBIENT_LIGHT_COLOR = register(
      "visual/ambient_light_color", EnvAttribute.builder(AttributeTypes.RGB_COLOR).defaultValue(-16777216).spatiallyInterpolated().syncable()
   );
    public static final EnvAttribute<ParticleOptions> DEFAULT_DRIPSTONE_PARTICLE = register(
      "visual/default_dripstone_particle",
      EnvAttribute.builder(AttributeTypes.PARTICLE).defaultValue(ParticleTypes.DRIPPING_DRIPSTONE_WATER).syncable()
   );
    public static final EnvAttribute<List<AmbientParticle>> AMBIENT_PARTICLES = register(
      "visual/ambient_particles", EnvAttribute.builder(AttributeTypes.AMBIENT_PARTICLES).defaultValue(List.of()).syncable()
   );
    public static final EnvAttribute<BackgroundMusic> BACKGROUND_MUSIC = register(
      "audio/background_music", EnvAttribute.builder(AttributeTypes.BACKGROUND_MUSIC).defaultValue(BackgroundMusic.EMPTY).syncable()
   );
    public static final EnvAttribute<Float> MUSIC_VOLUME = register(
      "audio/music_volume", EnvAttribute.builder(AttributeTypes.FLOAT).defaultValue(1.0F).valueRange(AttributeRange.UNIT_FLOAT).syncable()
   );
    public static final EnvAttribute<AmbientSounds> AMBIENT_SOUNDS = register(
      "audio/ambient_sounds", EnvAttribute.builder(AttributeTypes.AMBIENT_SOUNDS).defaultValue(AmbientSounds.EMPTY).syncable()
   );
    public static final EnvAttribute<Boolean> FIREFLY_BUSH_SOUNDS = register(
      "audio/firefly_bush_sounds", EnvAttribute.builder(AttributeTypes.BOOLEAN).defaultValue(false).syncable()
   );
    public static final EnvAttribute<Float> SKY_LIGHT_LEVEL = register(
      "gameplay/sky_light_level",
      EnvAttribute.builder(AttributeTypes.FLOAT).defaultValue(15.0F).valueRange(AttributeRange.ofFloat(0.0F, 15.0F)).notPositional().syncable()
   );
    public static final EnvAttribute<Boolean> CAN_START_RAID = register("gameplay/can_start_raid", EnvAttribute.builder(AttributeTypes.BOOLEAN).defaultValue(true));
    public static final EnvAttribute<Boolean> WATER_EVAPORATES = register(
      "gameplay/water_evaporates", EnvAttribute.builder(AttributeTypes.BOOLEAN).defaultValue(false).syncable()
   );
    public static final EnvAttribute<BedRule> BED_RULE = register(
      "gameplay/bed_rule", EnvAttribute.builder(AttributeTypes.BED_RULE).defaultValue(BedRule.CAN_SLEEP_WHEN_DARK)
   );
    /** 26.3-pre-1 {@code gameplay/straw_bed_rule} (straw bed: Wilderness Bound content). */
    public static final EnvAttribute<StrawBedRule> STRAW_BED_RULE = register(
      "gameplay/straw_bed_rule", EnvAttribute.builder(AttributeTypes.STRAW_BED_RULE).defaultValue(StrawBedRule.DESTROY_ON_LEAVE)
   );
    public static final EnvAttribute<Boolean> RESPAWN_ANCHOR_WORKS = register(
      "gameplay/respawn_anchor_works", EnvAttribute.builder(AttributeTypes.BOOLEAN).defaultValue(false)
   );
    public static final EnvAttribute<Boolean> NETHER_PORTAL_SPAWNS_PIGLINS = register(
      "gameplay/nether_portal_spawns_piglin", EnvAttribute.builder(AttributeTypes.BOOLEAN).defaultValue(false)
   );
    public static final EnvAttribute<Boolean> FAST_LAVA = register(
      "gameplay/fast_lava", EnvAttribute.builder(AttributeTypes.BOOLEAN).defaultValue(false).notPositional().syncable()
   );
    public static final EnvAttribute<Boolean> INCREASED_FIRE_BURNOUT = register(
      "gameplay/increased_fire_burnout", EnvAttribute.builder(AttributeTypes.BOOLEAN).defaultValue(false)
   );
    public static final EnvAttribute<NTriState> EYEBLOSSOM_OPEN = register(
      "gameplay/eyeblossom_open", EnvAttribute.builder(AttributeTypes.TRI_STATE).defaultValue(NTriState.DEFAULT)
   );
    public static final EnvAttribute<Float> TURTLE_EGG_HATCH_CHANCE = register(
      "gameplay/turtle_egg_hatch_chance", EnvAttribute.builder(AttributeTypes.FLOAT).defaultValue(0.002F).valueRange(AttributeRange.UNIT_FLOAT)
   );
    public static final EnvAttribute<Boolean> PIGLINS_ZOMBIFY = register(
      "gameplay/piglins_zombify", EnvAttribute.builder(AttributeTypes.BOOLEAN).defaultValue(true).syncable()
   );
    public static final EnvAttribute<Boolean> SNOW_GOLEM_MELTS = register(
      "gameplay/snow_golem_melts", EnvAttribute.builder(AttributeTypes.BOOLEAN).defaultValue(false)
   );
    public static final EnvAttribute<Boolean> CREAKING_ACTIVE = register(
      "gameplay/creaking_active", EnvAttribute.builder(AttributeTypes.BOOLEAN).defaultValue(false).syncable()
   );
    public static final EnvAttribute<Float> SURFACE_SLIME_SPAWN_CHANCE = register(
      "gameplay/surface_slime_spawn_chance", EnvAttribute.builder(AttributeTypes.FLOAT).defaultValue(0.0F).valueRange(AttributeRange.UNIT_FLOAT)
   );
    public static final EnvAttribute<Float> CAT_WAKING_UP_GIFT_CHANCE = register(
      "gameplay/cat_waking_up_gift_chance", EnvAttribute.builder(AttributeTypes.FLOAT).defaultValue(0.0F).valueRange(AttributeRange.UNIT_FLOAT)
   );
    public static final EnvAttribute<Boolean> BEES_STAY_IN_HIVE = register(
      "gameplay/bees_stay_in_hive", EnvAttribute.builder(AttributeTypes.BOOLEAN).defaultValue(false)
   );
    public static final EnvAttribute<Boolean> MONSTERS_BURN = register("gameplay/monsters_burn", EnvAttribute.builder(AttributeTypes.BOOLEAN).defaultValue(false));
    public static final EnvAttribute<Boolean> CAN_PILLAGER_PATROL_SPAWN = register(
      "gameplay/can_pillager_patrol_spawn", EnvAttribute.builder(AttributeTypes.BOOLEAN).defaultValue(true)
   );
    public static final EnvAttribute<Activity> VILLAGER_ACTIVITY = register(
      "gameplay/villager_activity", EnvAttribute.builder(AttributeTypes.ACTIVITY).defaultValue(Activity.IDLE)
   );
    public static final EnvAttribute<Activity> BABY_VILLAGER_ACTIVITY = register(
      "gameplay/baby_villager_activity", EnvAttribute.builder(AttributeTypes.ACTIVITY).defaultValue(Activity.IDLE)
   );

    public static final Codec<EnvAttribute<?>> CODEC = ResourceLocation.CODEC.comapFlatMap(id -> {
        EnvAttribute<?> attribute = BY_ID.get(id);
        return attribute != null ? DataResult.success(attribute) : DataResult.error(() -> "Unknown registry key in minecraft:environment_attribute: " + id);
    }, EnvAttribute::id);

    public static Map<ResourceLocation, EnvAttribute<?>> all() {
        return Collections.unmodifiableMap(BY_ID);
    }

    private static <Value> EnvAttribute<Value> register(String id, EnvAttribute.Builder<Value> builder) {
        ResourceLocation key = ResourceLocation.withDefaultNamespace(id);
        EnvAttribute<Value> attribute = builder.build(key);
        BY_ID.put(key, attribute);
        return attribute;
    }
}
