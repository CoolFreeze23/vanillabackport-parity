package com.coolfreeze23.vbparity.sweep.env;

import com.coolfreeze23.vbparity.misc.EndClock;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.time.ServerClocks;
import com.coolfreeze23.vbparity.systems.time.TimeRegistries;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.lang.reflect.Method;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.TurtleEggBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.providers.number.NumberProviders;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Environment attributes (sweep.env): the native data loads, vanilla dimension types and biomes give the native maps,
 * the day timeline drives sky darkness, datapack fields and timelines are read, and every server hook follows the
 * attribute value (checked by overriding the attribute with a top constant layer where vanilla data gives the 1.21.1
 * answer). All run in their own batch: they move the overworld clock for a moment.
 */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class SweepEnvGameTests {
    private static final String T = "mayhem_small";
    private static final String B = "sweep_env";

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static <V> V withSwitch(ModConfigSpec.BooleanValue value, boolean on, Supplier<V> body) {
        boolean previous = value.get();
        value.set(on);
        try {
            return body.get();
        } finally {
            value.set(previous);
        }
    }

    /** Runs a body at a given overworld day time, restoring the time and the sky darkness afterwards. */
    private static void atDayTime(GameTestHelper helper, long dayTime, Consumer<ServerLevel> body) {
        ServerLevel level = helper.getLevel();
        ServerLevel overworld = level.getServer().overworld();
        long previous = overworld.getDayTime();
        try {
            overworld.setDayTime(dayTime);
            EnvRuntime.invalidateAllTicks(level.getServer());
            body.accept(level);
        } finally {
            overworld.setDayTime(previous);
            EnvRuntime.invalidateAllTicks(level.getServer());
            level.updateSkyBrightness();
        }
    }

    /** Runs a body with one attribute forced by a top layer on the test level. */
    private static <V> void withAttribute(GameTestHelper helper, EnvAttribute<V> attribute, V value, Runnable body) {
        ServerLevel level = helper.getLevel();
        EnvRuntime.override(level, EnvAttributeMap.builder().set(attribute, value).build());
        try {
            body.run();
        } finally {
            EnvRuntime.clearOverride(level);
        }
    }

    private static JsonElement json(String text) {
        return JsonParser.parseString(text);
    }

    private static JsonElement encode(ServerLevel level, EnvAttributeMap map) {
        return EnvAttributeMap.CODEC.encodeStart(RegistryOps.create(JsonOps.INSTANCE, level.registryAccess()), map).getOrThrow();
    }

    private static EnvAttributeMap parse(ServerLevel level, String text) {
        return EnvAttributeMap.CODEC.parse(RegistryOps.create(JsonOps.INSTANCE, level.registryAccess()), json(text)).getOrThrow();
    }

    private static void sameMap(ServerLevel level, String what, EnvAttributeMap actual, String nativeJson) {
        JsonElement expected = encode(level, parse(level, nativeJson));
        JsonElement got = encode(level, actual);
        check(expected.equals(got), what + ": expected native " + expected + " but got " + got);
    }

    // ---------------------------------------------------------------- data

    @GameTest(template = T, batch = B)
    public static void sweep_env_attributes_and_timelines_load(GameTestHelper helper) {
        check(EnvAttributes.all().size() == 49, "48 native 26.2 environment attributes + 26.3 straw_bed_rule, got " + EnvAttributes.all().size());
        var timelines = ServerClocks.timelineRegistry(helper.getLevel().getServer());
        check(timelines != null, "no timeline registry");
        var day = timelines.get(TimeRegistries.DAY);
        check(day != null && day.tracks().size() == 18, "the day timeline has 18 typed tracks, got " + (day == null ? null : day.tracks().size()));
        check(day.tracks().containsKey(EnvAttributes.SKY_LIGHT_LEVEL) && day.tracks().containsKey(EnvAttributes.SUN_ANGLE), "day tracks sky light and sun angle");
        var moon = timelines.get(ResourceLocation.withDefaultNamespace("moon"));
        check(moon != null && moon.tracks().size() == 2 && moon.periodTicks().orElse(0) == 192000, "the moon timeline: 2 tracks, period 192000");
        var bad = TimeRegistries.TimelineDef.DIRECT_CODEC.parse(RegistryOps.create(JsonOps.INSTANCE, helper.getLevel().registryAccess()),
                json("{\"clock\":\"minecraft:overworld\",\"tracks\":{\"minecraft:visual/no_such_thing\":{\"keyframes\":[{\"ticks\":0,\"value\":1}]}}}"));
        check(bad.error().isPresent(), "an unknown attribute in a track must fail the timeline, as natively");
        var badModifier = TimeRegistries.TimelineDef.DIRECT_CODEC.parse(RegistryOps.create(JsonOps.INSTANCE, helper.getLevel().registryAccess()),
                json("{\"clock\":\"minecraft:overworld\",\"tracks\":{\"minecraft:gameplay/monsters_burn\":{\"modifier\":\"multiply\",\"keyframes\":[{\"ticks\":0,\"value\":true}]}}}"));
        check(badModifier.error().isPresent(), "a modifier the attribute type does not allow must fail, as natively");
        helper.succeed();
    }

    @GameTest(template = T, batch = B)
    public static void sweep_env_vanilla_dimension_types_give_native_maps(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EnvData data = EnvRuntime.serverData(level.getServer());
        String overworld = "{\"minecraft:audio/ambient_sounds\":{\"mood\":{\"block_search_extent\":8,\"offset\":2.0,\"sound\":\"minecraft:ambient.cave\",\"tick_delay\":6000}},"
                + "\"minecraft:audio/background_music\":{\"creative\":{\"max_delay\":24000,\"min_delay\":12000,\"sound\":\"minecraft:music.creative\"},\"default\":{\"max_delay\":24000,\"min_delay\":12000,\"sound\":\"minecraft:music.game\"}},"
                + "\"minecraft:gameplay/bed_rule\":{\"can_set_spawn\":\"always\",\"can_sleep\":\"when_dark\",\"error_message\":{\"translate\":\"block.minecraft.bed.no_sleep\"}},"
                + "\"minecraft:gameplay/nether_portal_spawns_piglin\":true,\"minecraft:gameplay/respawn_anchor_works\":false,\"minecraft:gameplay/straw_bed_rule\":{\"can_set_spawn\":\"never\",\"can_sleep\":\"when_dark\",\"destroy_on_leave\":true,\"error_message\":{\"translate\":\"block.minecraft.bed.no_sleep\"}},"
                + "\"minecraft:visual/ambient_light_color\":\"#0a0a0a\",\"minecraft:visual/cloud_color\":\"#ccffffff\",\"minecraft:visual/cloud_height\":192.33,"
                + "\"minecraft:visual/fog_color\":\"#c0d8ff\",\"minecraft:visual/sky_color\":\"#78a7ff\"}";
        String nether = "{\"minecraft:gameplay/bed_rule\":{\"can_set_spawn\":\"never\",\"can_sleep\":\"never\",\"explodes\":true},"
                + "\"minecraft:gameplay/can_start_raid\":false,\"minecraft:gameplay/fast_lava\":true,\"minecraft:gameplay/piglins_zombify\":false,"
                + "\"minecraft:gameplay/respawn_anchor_works\":true,\"minecraft:gameplay/sky_light_level\":4.0,\"minecraft:gameplay/snow_golem_melts\":true,\"minecraft:gameplay/straw_bed_rule\":{\"can_set_spawn\":\"never\",\"can_sleep\":\"never\",\"destroy_on_use\":true},"
                + "\"minecraft:gameplay/water_evaporates\":true,\"minecraft:visual/ambient_light_color\":\"#302821\","
                + "\"minecraft:visual/default_dripstone_particle\":{\"type\":\"minecraft:dripping_dripstone_lava\"},\"minecraft:visual/fog_end_distance\":96.0,"
                + "\"minecraft:visual/fog_start_distance\":10.0,\"minecraft:visual/sky_light_color\":\"#7a7aff\",\"minecraft:visual/sky_light_factor\":0.0}";
        String end = "{\"minecraft:audio/ambient_sounds\":{\"mood\":{\"block_search_extent\":8,\"offset\":2.0,\"sound\":\"minecraft:ambient.cave\",\"tick_delay\":6000}},"
                + "\"minecraft:audio/background_music\":{\"default\":{\"max_delay\":24000,\"min_delay\":6000,\"replace_current_music\":true,\"sound\":\"minecraft:music.end\"}},"
                + "\"minecraft:gameplay/bed_rule\":{\"can_set_spawn\":\"never\",\"can_sleep\":\"never\",\"explodes\":true},\"minecraft:gameplay/respawn_anchor_works\":false,\"minecraft:gameplay/straw_bed_rule\":{\"can_set_spawn\":\"never\",\"can_sleep\":\"never\",\"destroy_on_use\":true},"
                + "\"minecraft:visual/ambient_light_color\":\"#3f473f\",\"minecraft:visual/fog_color\":\"#181318\",\"minecraft:visual/sky_color\":\"#000000\","
                + "\"minecraft:visual/sky_light_color\":\"#ac60cd\",\"minecraft:visual/sky_light_factor\":0.0}";
        sameMap(level, "overworld", data.dimensions.get(BuiltinDimensionTypes.OVERWORLD.location()).attributes(), overworld);
        sameMap(level, "overworld_caves", data.dimensions.get(BuiltinDimensionTypes.OVERWORLD_CAVES.location()).attributes(), overworld);
        sameMap(level, "the_nether", data.dimensions.get(BuiltinDimensionTypes.NETHER.location()).attributes(), nether);
        sameMap(level, "the_end", data.dimensions.get(BuiltinDimensionTypes.END.location()).attributes(), end);
        check(data.dimensions.get(BuiltinDimensionTypes.OVERWORLD.location()).timelines().size() == 4, "the overworld runs #in_overworld (4 timelines)");
        check(data.dimensions.get(BuiltinDimensionTypes.NETHER.location()).timelines().equals(java.util.List.of(ResourceLocation.withDefaultNamespace("villager_schedule"))),
                "the nether runs #in_nether (#universal = villager_schedule)");
        check(data.dimensions.get(BuiltinDimensionTypes.END.location()).defaultClock().equals(Optional.of(TimeRegistries.THE_END.location())), "the End's clock");
        helper.succeed();
    }

    @GameTest(template = T, batch = B)
    public static void sweep_env_vanilla_biomes_give_native_maps(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EnvData data = EnvRuntime.serverData(level.getServer());
        sameMap(level, "plains", data.biomes.get(Biomes.PLAINS.location()), "{\"minecraft:visual/sky_color\":\"#78a7ff\"}");
        sameMap(level, "desert", data.biomes.get(Biomes.DESERT.location()),
                "{\"minecraft:audio/background_music\":{\"default\":{\"max_delay\":24000,\"min_delay\":12000,\"sound\":\"minecraft:music.overworld.desert\"}},"
                        + "\"minecraft:gameplay/snow_golem_melts\":true,\"minecraft:visual/sky_color\":\"#6eb1ff\"}");
        sameMap(level, "swamp", data.biomes.get(Biomes.SWAMP.location()),
                "{\"minecraft:audio/background_music\":{\"default\":{\"max_delay\":24000,\"min_delay\":12000,\"sound\":\"minecraft:music.overworld.swamp\"}},"
                        + "\"minecraft:gameplay/increased_fire_burnout\":true,\"minecraft:visual/sky_color\":\"#78a7ff\",\"minecraft:visual/water_fog_color\":\"#232317\","
                        + "\"minecraft:visual/water_fog_end_distance\":{\"argument\":0.85,\"modifier\":\"multiply\"}}");
        sameMap(level, "mushroom_fields", data.biomes.get(Biomes.MUSHROOM_FIELDS.location()),
                "{\"minecraft:gameplay/can_pillager_patrol_spawn\":false,\"minecraft:gameplay/increased_fire_burnout\":true,\"minecraft:visual/sky_color\":\"#77a8ff\"}");
        sameMap(level, "lukewarm_ocean", data.biomes.get(Biomes.LUKEWARM_OCEAN.location()),
                "{\"minecraft:audio/background_music\":{\"creative\":{\"max_delay\":24000,\"min_delay\":12000,\"sound\":\"minecraft:music.creative\"},"
                        + "\"default\":{\"max_delay\":24000,\"min_delay\":12000,\"sound\":\"minecraft:music.game\"},\"underwater\":{\"max_delay\":24000,\"min_delay\":12000,\"sound\":\"minecraft:music.under_water\"}},"
                        + "\"minecraft:visual/sky_color\":\"#7ba4ff\",\"minecraft:visual/water_fog_color\":\"#041633\"}");
        sameMap(level, "frozen_ocean", data.biomes.get(Biomes.FROZEN_OCEAN.location()),
                "{\"minecraft:visual/sky_color\":\"#7fa1ff\"}");
        sameMap(level, "pale_garden", data.biomes.get(ResourceLocation.withDefaultNamespace("pale_garden")),
                "{\"minecraft:audio/background_music\":{},\"minecraft:audio/music_volume\":0.0,\"minecraft:visual/fog_color\":\"#817770\","
                        + "\"minecraft:visual/sky_color\":\"#b9b9b9\",\"minecraft:visual/water_fog_color\":\"#556980\"}");
        check(!data.biomes.get(Biomes.BASALT_DELTAS.location()).get(EnvAttributes.AMBIENT_PARTICLES).argument().toString().isEmpty(), "basalt deltas has ambient particles");
        check(data.biomes.get(Biomes.NETHER_WASTES.location()).get(EnvAttributes.SKY_COLOR) == null, "nether biomes have no sky colour (native)");
        helper.succeed();
    }

    // ---------------------------------------------------------------- the day timeline drives the sky light

    /** Native sky_light_level: 15 x the day track (linear keyframes 133:1, 11867:1, 13670:0.26666668, 22330:0.26666668, period 24000). */
    private static int nativeSkyDarken(long dayTime) {
        int[] ticks = {133, 11867, 13670, 22330};
        float[] values = {1.0F, 1.0F, 0.26666668F, 0.26666668F};
        long t = Math.floorMod(dayTime, 24000L);
        int fromT;
        int toT;
        float from;
        float to;
        if (t < ticks[0]) {
            fromT = ticks[3] - 24000; toT = ticks[0]; from = values[3]; to = values[0];
        } else if (t >= ticks[3]) {
            fromT = ticks[3]; toT = ticks[0] + 24000; from = values[3]; to = values[0];
        } else {
            int i = 0;
            while (t >= ticks[i + 1]) {
                i++;
            }
            fromT = ticks[i]; toT = ticks[i + 1]; from = values[i]; to = values[i + 1];
        }
        float multiplier;
        if (t <= fromT) {
            multiplier = from;
        } else if (t >= toT) {
            multiplier = to;
        } else {
            float alpha = (float) (t - fromT) / (toT - fromT);
            multiplier = from + alpha * (to - from);
        }
        return (int) (15.0F - 15.0F * multiplier);
    }

    /** 1.21.1 Level.updateSkyBrightness without weather. */
    private static int legacySkyDarken(ServerLevel level, long dayTime) {
        double d2 = 0.5 + 2.0 * net.minecraft.util.Mth.clamp((double) net.minecraft.util.Mth.cos(level.dimensionType().timeOfDay(dayTime) * (float) (Math.PI * 2)), -0.25, 0.25);
        return (int) ((1.0 - d2) * 11.0);
    }

    @GameTest(template = T, batch = B)
    public static void sweep_env_sky_darken_follows_day_timeline(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        if (level.getRainLevel(1.0F) > 0.0F || level.getThunderLevel(1.0F) > 0.0F) {
            helper.succeed();
            return;
        }
        int[] differ = {0};
        for (long t = 11800L; t <= 24200L; t += 20L) {
            long time = t;
            atDayTime(helper, time, l -> {
                l.updateSkyBrightness();
                int expected = nativeSkyDarken(time);
                check(l.getSkyDarken() == expected, "day time " + time + ": sky darken " + l.getSkyDarken() + ", native " + expected);
                if (expected != legacySkyDarken(l, time)) {
                    differ[0]++;
                }
            });
        }
        check(differ[0] > 0, "expected day times where the native keyframes and the 1.21.1 curve differ");
        withAttribute(helper, EnvAttributes.SKY_LIGHT_LEVEL, 7.0F, () -> {
            level.updateSkyBrightness();
            check(level.getSkyDarken() == 8, "sky_light_level 7 gives sky darkness 8, got " + level.getSkyDarken());
        });
        level.updateSkyBrightness();
        helper.succeed();
    }

    @GameTest(template = T, batch = B)
    public static void sweep_env_switch_off_keeps_legacy_sky(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // The attribute system and vworld's fixed native sky (native_sky_darken) both off: 1.21.1's curve.
        withSwitch(ParityConfig.NATIVE_ENVIRONMENT_ATTRIBUTES, false, () -> withSwitch(ParityConfig.NATIVE_SKY_DARKEN, false, () -> {
            check(EnvRuntime.system(level) == null, "no attribute system with the switch off");
            for (long t = 11800L; t <= 24200L; t += 20L) {
                long time = t;
                atDayTime(helper, time, l -> {
                    l.updateSkyBrightness();
                    if (l.getRainLevel(1.0F) == 0.0F && l.getThunderLevel(1.0F) == 0.0F) {
                        check(l.getSkyDarken() == legacySkyDarken(l, time), "switch off, day time " + time + ": 1.21.1 sky darken expected");
                    }
                });
            }
            return null;
        }));
        level.updateSkyBrightness();
        helper.succeed();
    }

    // ---------------------------------------------------------------- datapack fields

    @GameTest(template = T, batch = B)
    public static void sweep_env_datapack_dimension_type_fields(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, level.registryAccess());
        JsonObject file = DimensionType.DIRECT_CODEC.encodeStart(ops, level.dimensionType()).getOrThrow().getAsJsonObject();
        file.add("attributes", json("{\"minecraft:gameplay/bed_rule\":{\"can_sleep\":\"always\",\"can_set_spawn\":\"never\"},\"minecraft:gameplay/sky_light_level\":7.0}"));
        file.addProperty("timelines", "#minecraft:in_nether");
        file.addProperty("default_clock", "minecraft:the_end");
        DimensionType type = DimensionType.DIRECT_CODEC.parse(ops, file).getOrThrow();
        EnvData.DimEnv dim = EnvData.forDimension(ResourceKey.create(Registries.DIMENSION_TYPE, ResourceLocation.fromNamespaceAndPath("vbparity", "test")), type, level.registryAccess());
        BedRule rule = dim.attributes().applyModifier(EnvAttributes.BED_RULE, BedRule.EXPLODES);
        check(rule.canSleep() == BedRule.Rule.ALWAYS && rule.canSetSpawn() == BedRule.Rule.NEVER, "the file's bed_rule, got " + rule);
        check(dim.attributes().applyModifier(EnvAttributes.SKY_LIGHT_LEVEL, 15.0F) == 7.0F, "the file's sky_light_level");
        check(dim.timelines().equals(java.util.List.of(ResourceLocation.withDefaultNamespace("villager_schedule"))), "the file's timelines, got " + dim.timelines());
        check(dim.defaultClock().equals(Optional.of(TimeRegistries.THE_END.location())), "the file's default_clock");
        helper.succeed();
    }

    @GameTest(template = T, batch = B)
    public static void sweep_env_datapack_biome_attributes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, level.registryAccess());
        Biome plains = level.registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS);
        JsonObject file = Biome.DIRECT_CODEC.encodeStart(ops, plains).getOrThrow().getAsJsonObject();
        file.add("attributes", json("{\"minecraft:visual/sky_color\":\"#123456\",\"minecraft:gameplay/snow_golem_melts\":true}"));
        Biome decoded = Biome.DIRECT_CODEC.parse(ops, file).getOrThrow();
        EnvAttributeMap map = EnvData.forBiome(Holder.direct(decoded), level.registryAccess());
        check(map.applyModifier(EnvAttributes.SKY_COLOR, 0) == 0xFF123456, "the file's sky colour");
        check(map.applyModifier(EnvAttributes.SNOW_GOLEM_MELTS, false), "the file's snow_golem_melts");
        helper.succeed();
    }

    @GameTest(template = T, batch = B)
    public static void sweep_env_network_form_keeps_syncable_only(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EnvData data = EnvRuntime.serverData(level.getServer());
        EnvData copy = EnvData.fromNetwork(data.toNetwork(level.registryAccess()), level.registryAccess());
        EnvAttributeMap overworld = copy.dimensions.get(BuiltinDimensionTypes.OVERWORLD.location()).attributes();
        check(overworld.contains(EnvAttributes.CLOUD_HEIGHT) && overworld.contains(EnvAttributes.SKY_COLOR), "syncable dimension attributes reach the client");
        check(!overworld.contains(EnvAttributes.BED_RULE), "bed_rule is not syncable");
        check(copy.timelines.get(TimeRegistries.DAY).tracks().size() == 13, "13 of the day's 18 tracks are syncable, got " + copy.timelines.get(TimeRegistries.DAY).tracks().size());
        check(copy.biomes.get(Biomes.SWAMP.location()).contains(EnvAttributes.WATER_FOG_END_DISTANCE), "biome attributes reach the client");
        helper.succeed();
    }

    // ---------------------------------------------------------------- the hooks follow the attribute

    private static Optional<?> respawnAt(ServerLevel level, BlockPos pos) {
        try {
            Method m = ServerPlayer.class.getDeclaredMethod("findRespawnAndUseSpawnBlock", ServerLevel.class, BlockPos.class, float.class, boolean.class, boolean.class);
            m.setAccessible(true);
            return (Optional<?>) m.invoke(null, level, pos, 0.0F, false, true);
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("findRespawnAndUseSpawnBlock: " + e);
        }
    }

    @GameTest(template = T, batch = B)
    public static void sweep_env_bed_and_anchor_rules_from_attributes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos head = helper.absolutePos(new BlockPos(2, 2, 2));
        BlockPos foot = head.relative(Direction.SOUTH);
        level.setBlock(foot, Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH).setValue(BedBlock.PART, BedPart.FOOT), 18);
        level.setBlock(head, Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH).setValue(BedBlock.PART, BedPart.HEAD), 18);
        check(respawnAt(level, head).isPresent(), "an overworld bed is a respawn point");
        withAttribute(helper, EnvAttributes.BED_RULE, new BedRule(BedRule.Rule.ALWAYS, BedRule.Rule.NEVER, false, Optional.empty()),
                () -> check(respawnAt(level, head).isEmpty(), "a bed_rule that cannot set spawn makes the bed no respawn point"));
        BlockPos anchor = helper.absolutePos(new BlockPos(4, 2, 2));
        level.setBlock(anchor, Blocks.RESPAWN_ANCHOR.defaultBlockState().setValue(RespawnAnchorBlock.CHARGE, 2), 18);
        check(respawnAt(level, anchor).isEmpty(), "an overworld anchor does not work");
        withAttribute(helper, EnvAttributes.RESPAWN_ANCHOR_WORKS, true,
                () -> check(respawnAt(level, anchor).isPresent(), "respawn_anchor_works makes the anchor a respawn point"));
        helper.succeed();
    }

    @GameTest(template = T, batch = B)
    public static void sweep_env_water_and_lava_from_attributes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));
        withAttribute(helper, EnvAttributes.WATER_EVAPORATES, true, () -> {
            ((BucketItem) Items.WATER_BUCKET).emptyContents(null, level, pos, null, new ItemStack(Items.WATER_BUCKET));
            check(!level.getFluidState(pos).is(Fluids.WATER), "water_evaporates: an emptied water bucket leaves no water");
        });
        check(Fluids.LAVA.getTickDelay(level) == 30, "overworld lava ticks every 30");
        withAttribute(helper, EnvAttributes.FAST_LAVA, true, () ->
                check(Fluids.LAVA.getTickDelay(level) == 10, "fast_lava: lava ticks every 10"));
        helper.succeed();
    }

    @GameTest(template = T, batch = B)
    public static void sweep_env_mobs_follow_attributes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Piglin piglin = helper.spawn(EntityType.PIGLIN, new BlockPos(2, 2, 2));
        check(piglin.isConverting(), "an overworld piglin converts");
        withAttribute(helper, EnvAttributes.PIGLINS_ZOMBIFY, false, () -> check(!piglin.isConverting(), "piglins_zombify false: no conversion"));
        piglin.discard();

        Bee bee = helper.spawn(EntityType.BEE, new BlockPos(3, 2, 3));
        withAttribute(helper, EnvAttributes.BEES_STAY_IN_HIVE, true, () -> check(wantsHive(bee), "bees_stay_in_hive: the bee wants its hive"));
        withAttribute(helper, EnvAttributes.BEES_STAY_IN_HIVE, false, () -> check(!wantsHive(bee), "bees_stay_in_hive false: no night or rain test of its own"));
        bee.discard();

        Villager villager = helper.spawn(EntityType.VILLAGER, new BlockPos(4, 2, 4));
        withAttribute(helper, EnvAttributes.VILLAGER_ACTIVITY, Activity.REST, () -> {
            villager.getBrain().updateActivityFromSchedule(level.getDayTime(), level.getGameTime() + 100000L);
            check(villager.getBrain().isActive(Activity.REST), "villager_activity rest: the villager rests");
        });
        villager.discard();
        helper.succeed();
    }

    private static boolean wantsHive(Bee bee) {
        try {
            Method m = Bee.class.getDeclaredMethod("wantsToEnterHive");
            m.setAccessible(true);
            return (boolean) m.invoke(bee);
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("wantsToEnterHive: " + e);
        }
    }

    @GameTest(template = T, batch = B)
    public static void sweep_env_turtle_egg_chance_from_attribute(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));
        level.setBlock(pos.below(), Blocks.SAND.defaultBlockState(), 18);
        level.setBlock(pos, Blocks.TURTLE_EGG.defaultBlockState(), 18);
        withAttribute(helper, EnvAttributes.TURTLE_EGG_HATCH_CHANCE, 1.0F, () -> {
            for (int i = 0; i < 2; i++) {
                BlockState state = level.getBlockState(pos);
                state.randomTick(level, pos, level.getRandom());
            }
        });
        int hatch = level.getBlockState(pos).getValue(TurtleEggBlock.HATCH);
        check(hatch == 2, "turtle_egg_hatch_chance 1: two random ticks hatch the egg twice, got " + hatch);
        helper.succeed();
    }

    // ---------------------------------------------------------------- vanilla data outside the overworld

    @GameTest(template = T, batch = B)
    public static void sweep_env_eyeblossom_follows_attribute(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));
        Block closed = com.blackgear.vanillabackport.common.registries.blocks.ModBlocks.CLOSED_EYEBLOSSOM.get();
        Block open = com.blackgear.vanillabackport.common.registries.blocks.ModBlocks.OPEN_EYEBLOSSOM.get();
        level.setBlock(pos.below(), Blocks.GRASS_BLOCK.defaultBlockState(), 18);
        level.setBlock(pos, closed.defaultBlockState(), 18);
        atDayTime(helper, 6000L, l -> withAttribute(helper, EnvAttributes.EYEBLOSSOM_OPEN, NTriState.TRUE, () -> {
            l.getBlockState(pos).tick(l, pos, l.getRandom());
            check(l.getBlockState(pos).is(open), "eyeblossom_open true at noon: the eyeblossom opens");
        }));
        atDayTime(helper, 6000L, l -> withAttribute(helper, EnvAttributes.EYEBLOSSOM_OPEN, NTriState.DEFAULT, () -> {
            l.getBlockState(pos).tick(l, pos, l.getRandom());
            check(l.getBlockState(pos).is(open), "eyeblossom_open default: the eyeblossom keeps its state");
        }));
        helper.succeed();
    }

    @GameTest(template = T, batch = B)
    public static void sweep_env_nether_local_difficulty_full_moon(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerLevel nether = server.getLevel(Level.NETHER);
        check(nether != null, "the test server has a nether");
        BlockPos pos = new BlockPos(0, 64, 0);
        nether.getChunk(pos);
        Difficulty previous = server.getWorldData().getDifficulty();
        server.setDifficulty(Difficulty.HARD, true);
        try {
            // Day 4 of the moon cycle: new moon. 1.21.1 counts it in the nether too; native has no moon there (full).
            atDayTime(helper, 4L * 24000L + 6000L, l -> {
                DifficultyInstance actual = nether.getCurrentDifficultyAt(pos);
                long inhabited = nether.getChunkAt(pos).getInhabitedTime();
                DifficultyInstance full = new DifficultyInstance(Difficulty.HARD, nether.getDayTime(), inhabited, 1.0F);
                DifficultyInstance dark = new DifficultyInstance(Difficulty.HARD, nether.getDayTime(), inhabited, 0.0F);
                check(full.getEffectiveDifficulty() != dark.getEffectiveDifficulty(), "test setup: the moon matters at this time");
                check(actual.getEffectiveDifficulty() == full.getEffectiveDifficulty(),
                        "nether local difficulty uses the default full moon: " + actual.getEffectiveDifficulty() + " vs " + full.getEffectiveDifficulty());
            });
        } finally {
            server.setDifficulty(previous, true);
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- loot

    private static LootContext lootContext(ServerLevel level, Vec3 origin) {
        return new LootContext.Builder(new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, origin).create(LootContextParamSets.COMMAND))
                .create(Optional.empty());
    }

    @GameTest(template = T, batch = B)
    public static void sweep_env_loot_environment_attribute_types(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, level.registryAccess());
        LootItemCondition burn = LootItemCondition.DIRECT_CODEC.parse(ops,
                json("{\"condition\":\"minecraft:environment_attribute_check\",\"attribute\":\"minecraft:gameplay/monsters_burn\",\"value\":true}")).getOrThrow();
        var light = NumberProviders.CODEC.parse(ops, json("{\"type\":\"minecraft:environment_attribute\",\"attribute\":\"minecraft:gameplay/sky_light_level\"}")).getOrThrow();
        Vec3 origin = Vec3.atCenterOf(helper.absolutePos(new BlockPos(1, 2, 1)));
        atDayTime(helper, 6000L, l -> {
            check(burn.test(lootContext(l, origin)), "monsters burn at noon");
            if (l.getRainLevel(1.0F) == 0.0F) {
                check(light.getFloat(lootContext(l, origin)) == 15.0F, "sky light level 15 at noon");
            }
        });
        atDayTime(helper, 18000L, l -> check(!burn.test(lootContext(l, origin)), "monsters don't burn at midnight"));
        check(NumberProviders.CODEC.parse(ops, json("{\"type\":\"minecraft:environment_attribute\",\"attribute\":\"minecraft:gameplay/bed_rule\"}")).error().isPresent(),
                "a non-numeric attribute is refused by the number provider, as natively");
        helper.succeed();
    }

    @GameTest(template = T, batch = B)
    public static void sweep_env_time_check_reads_its_clock(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, level.registryAccess());
        LootItemCondition check = LootItemCondition.DIRECT_CODEC.parse(ops,
                json("{\"condition\":\"minecraft:time_check\",\"clock\":\"minecraft:the_end\",\"value\":{\"min\":7,\"max\":7}}")).getOrThrow();
        EndClock.Data end = EndClock.data(level.getServer());
        long previous = end.totalTicks;
        try {
            end.totalTicks = 7L;
            atDayTime(helper, 1234L, l -> check(check.test(lootContext(l, Vec3.ZERO)), "time_check with clock the_end reads the End clock (7)"));
            end.totalTicks = 8L;
            atDayTime(helper, 7L, l -> check(!check.test(lootContext(l, Vec3.ZERO)), "the overworld day time is not the End clock"));
        } finally {
            end.totalTicks = previous;
        }
        JsonElement written = LootItemCondition.DIRECT_CODEC.encodeStart(ops, check).getOrThrow();
        check(written.getAsJsonObject().has("clock"), "the clock is written back");
        LootItemCondition legacy = LootItemCondition.DIRECT_CODEC.parse(ops,
                json("{\"condition\":\"minecraft:time_check\",\"value\":{\"min\":1234,\"max\":1234}}")).getOrThrow();
        atDayTime(helper, 1234L, l -> check(legacy.test(lootContext(l, Vec3.ZERO)), "1.21.1 data without a clock keeps using the day time"));
        helper.succeed();
    }
}
