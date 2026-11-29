package com.coolfreeze23.vbparity.vworld;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import java.io.InputStreamReader;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.QuartPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.ConstantFloat;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.TrialSpawnerBlockEntity;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerConfig;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.LargeDripstoneConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** vanilla-world.md (WORLD-01..24): every server-observable fix, its switch-off behaviour, and the parity proofs. */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class WorldGameTests {
    private static final String T = "misc_platform";
    private static final String BOX = "vworld_box";

    private static ResourceLocation mc(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }

    private static void withSwitch(ModConfigSpec.BooleanValue sw, boolean value, Runnable body) {
        boolean previous = sw.get();
        sw.set(value);
        try {
            body.run();
        } finally {
            sw.set(previous);
        }
    }

    private static DynamicOps<JsonElement> ops(GameTestHelper h) {
        return RegistryOps.create(JsonOps.INSTANCE, h.getLevel().registryAccess());
    }

    // ------------------------------------------------------------------ WORLD-01 / WORLD-02 trial chambers

    private static final String[] SPAWNERS = {"breeze/breeze", "melee/husk", "melee/spider", "melee/zombie", "ranged/poison_skeleton",
        "ranged/skeleton", "ranged/stray", "slow_ranged/poison_skeleton", "slow_ranged/skeleton", "slow_ranged/stray",
        "small_melee/baby_zombie", "small_melee/cave_spider", "small_melee/silverfish", "small_melee/slime"};

    private static JsonElement nativeConfig(String path) {
        try (var in = WorldGameTests.class.getResourceAsStream("/vbparity_test/native_trial_spawner/" + path + ".json")) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException(path, e);
        }
    }

    private static TrialSpawnerBlockEntity spawnerOf(GameTestHelper h, String template) {
        ServerLevel level = h.getLevel();
        StructureTemplate t = level.getStructureManager().getOrCreate(mc("trial_chambers/spawner/" + template));
        var infos = t.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.TRIAL_SPAWNER);
        h.assertTrue(infos.size() == 1, template + ": " + infos.size() + " trial spawners");
        var info = infos.get(0);
        TrialSpawnerBlockEntity be = new TrialSpawnerBlockEntity(h.absolutePos(new BlockPos(1, 2, 1)), info.state());
        be.loadWithComponents(info.nbt(), level.registryAccess());
        return be;
    }

    /** WORLD-01 (the audit's check): the effective trial chamber spawners read the native normal and ominous configs. */
    @GameTest(template = T)
    public static void world_trial_spawner_configs_are_native(GameTestHelper h) {
        DynamicOps<JsonElement> ops = ops(h);
        List<String> wrong = new ArrayList<>();
        for (String s : SPAWNERS) {
            TrialSpawnerBlockEntity be = spawnerOf(h, s);
            String nativeDir = s.startsWith("breeze") ? "breeze" : s;
            for (String kind : new String[]{"normal", "ominous"}) {
                TrialSpawnerConfig effective = kind.equals("normal") ? be.getTrialSpawner().getNormalConfig() : be.getTrialSpawner().getOminousConfig();
                TrialSpawnerConfig nat = TrialSpawnerConfig.CODEC.parse(ops, nativeConfig("trial_chamber/" + nativeDir + "/" + kind)).getOrThrow();
                JsonElement a = TrialSpawnerConfig.CODEC.encodeStart(ops, effective).getOrThrow();
                JsonElement b = TrialSpawnerConfig.CODEC.encodeStart(ops, nat).getOrThrow();
                if (!a.equals(b)) {
                    wrong.add(s + " " + kind + ": " + a + " native " + b);
                }
            }
        }
        h.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        TrialSpawnerConfig zombie = spawnerOf(h, "melee/zombie").getTrialSpawner().getOminousConfig();
        h.assertTrue(zombie.simultaneousMobs() == 3.0F && zombie.simultaneousMobsAddedPerPlayer() == 0.5F && zombie.ticksBetweenSpawn() == 20,
            "ominous zombie spawner " + zombie.simultaneousMobs() + " +" + zombie.simultaneousMobsAddedPerPlayer() + "/player every " + zombie.ticksBetweenSpawn());
        h.succeed();
    }

    private static JsonObject pool(GameTestHelper h, String id) {
        StructureTemplatePool p = h.getLevel().registryAccess().registryOrThrow(Registries.TEMPLATE_POOL).get(mc(id));
        h.assertTrue(p != null, "no template pool " + id);
        return StructureTemplatePool.DIRECT_CODEC.encodeStart(ops(h), p).getOrThrow().getAsJsonObject();
    }

    /** WORLD-02: native trial chamber pools (encounter hallways, beds, disposal chutes, no slanted hallway 4/5, empty entrance cap fallback). */
    @GameTest(template = T)
    public static void world_trial_chamber_pools_are_native(GameTestHelper h) {
        String hallway = pool(h, "trial_chambers/hallway").toString();
        for (int i = 1; i <= 5; i++) {
            h.assertTrue(hallway.contains("minecraft:trial_chambers/hallway/encounter_" + i), "hallway pool lacks encounter_" + i);
        }
        h.assertTrue(hallway.contains("minecraft:trial_chambers/hallway/trapped_staircase"), "hallway pool lacks trapped_staircase");
        String slanted = pool(h, "trial_chambers/chamber/slanted").toString();
        h.assertFalse(slanted.contains("slanted/hallway_4") || slanted.contains("slanted/hallway_5"), "slanted pool still has hallway_4/5");
        h.assertTrue(pool(h, "trial_chambers/chamber/entrance_cap").get("fallback").getAsString().equals("minecraft:empty"), "entrance cap fallback");
        JsonObject beds = pool(h, "trial_chambers/decor/bed");
        h.assertTrue(beds.getAsJsonArray("elements").size() == 16, "bed pool has " + beds.getAsJsonArray("elements").size() + " colours");
        pool(h, "trial_chambers/decor/disposal");
        ServerLevel level = h.getLevel();
        StructureTemplate encounter = level.getStructureManager().getOrCreate(mc("trial_chambers/hallway/encounter_1"));
        h.assertTrue(encounter.getSize().getX() > 0, "encounter_1 template is missing");
        StructureTemplate chamber = level.getStructureManager().getOrCreate(mc("trial_chambers/chamber/chamber_1"));
        long dispensers = chamber.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.JIGSAW).stream()
            .filter(i -> i.nbt() != null && i.nbt().getString("pool").equals("minecraft:trial_chambers/dispensers/chamber")).count();
        long disposals = chamber.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.JIGSAW).stream()
            .filter(i -> i.nbt() != null && i.nbt().getString("pool").equals("minecraft:trial_chambers/decor/disposal")).count();
        h.assertTrue(disposals > 0, "chamber_1 has no disposal chute jigsaws (" + dispensers + " dispenser jigsaws)");
        h.succeed();
    }

    /** WORLD-02 conversion check: every block state in every trial chamber template exists in 1.21.1 exactly as written. */
    @GameTest(template = T)
    public static void world_trial_chamber_templates_load_exactly(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        var lookup = h.getLevel().registryAccess().lookupOrThrow(Registries.BLOCK);
        var found = server.getResourceManager().listResources("structure/trial_chambers", id -> id.getPath().endsWith(".nbt"));
        List<String> bad = new ArrayList<>();
        found.forEach((id, resource) -> {
            try (var in = resource.open()) {
                CompoundTag tag = NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap());
                if (tag.getInt("DataVersion") != 3955) {
                    bad.add(id + " DataVersion " + tag.getInt("DataVersion"));
                }
                ListTag palette = tag.getList("palette", 10);
                for (int i = 0; i < palette.size(); i++) {
                    CompoundTag state = palette.getCompound(i);
                    BlockState read = NbtUtils.readBlockState(lookup, state);
                    CompoundTag back = NbtUtils.writeBlockState(read);
                    if (!back.equals(state)) {
                        bad.add(id + " " + state + " -> " + back);
                    }
                }
            } catch (Exception e) {
                bad.add(id + " " + e);
            }
        });
        h.assertTrue(found.size() >= 191, "only " + found.size() + " trial chamber templates");
        h.assertTrue(bad.isEmpty(), String.join("; ", bad.subList(0, Math.min(5, bad.size()))));
        h.succeed();
    }

    /** WORLD-23: the woodland mansion 1x1_b3 leaf at (5,3,5) is persistent, as natively. */
    @GameTest(template = T)
    public static void world_mansion_leaf_is_persistent(GameTestHelper h) {
        StructureTemplate t = h.getLevel().getStructureManager().getOrCreate(mc("woodland_mansion/1x1_b3"));
        var leaves = t.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), Blocks.DARK_OAK_LEAVES);
        var at = leaves.stream().filter(i -> i.pos().equals(new BlockPos(5, 3, 5))).findFirst();
        h.assertTrue(at.isPresent(), "no dark oak leaf at (5,3,5)");
        h.assertTrue(at.get().state().getValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT), "the (5,3,5) leaf decays");
        h.succeed();
    }

    // ------------------------------------------------------------------ WORLD-03 chest loot, name tag recipe

    private static List<ItemStack> roll(GameTestHelper h, LootTable t, int rolls, long seed) {
        ServerLevel level = h.getLevel();
        List<ItemStack> out = new ArrayList<>();
        RandomSource random = RandomSource.create(seed);
        for (int i = 0; i < rolls; i++) {
            LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).create(LootContextParamSets.CHEST);
            out.addAll(t.getRandomItems(params, random));
        }
        return out;
    }

    private static List<ItemStack> roll(GameTestHelper h, String table, int rolls, long seed) {
        return roll(h, h.getLevel().getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, mc(table))), rolls, seed);
    }

    /** The table file as data packs give it, before any load-event edit, then WorldLoot's edit with the current switches. */
    private static LootTable fresh(GameTestHelper h, String table) {
        try (var in = h.getLevel().getServer().getResourceManager().getResourceOrThrow(mc("loot_table/" + table + ".json")).openAsReader()) {
            LootTable t = LootTable.DIRECT_CODEC.parse(ops(h), JsonParser.parseReader(in)).getOrThrow();
            WorldLoot.apply("minecraft:" + table, t, ops(h));
            return t;
        } catch (java.io.IOException e) {
            throw new IllegalStateException(table, e);
        }
    }

    private static int count(List<ItemStack> stacks, net.minecraft.world.item.Item item) {
        return stacks.stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    /** WORLD-03: desert pyramid chests give leather (1-5) where saddles were, the mansion has no name tags; switch off = 1.21.1. */
    @GameTest(template = T)
    public static void world_chest_loot_saddle_and_name_tag(GameTestHelper h) {
        List<ItemStack> on = roll(h, "chests/desert_pyramid", 400, 7L);
        h.assertTrue(count(on, Items.SADDLE) == 0, "desert pyramid still gives saddles: " + count(on, Items.SADDLE));
        h.assertTrue(count(on, Items.LEATHER) > 0, "desert pyramid gives no leather");
        h.assertTrue(count(roll(h, "chests/woodland_mansion", 400, 7L), Items.NAME_TAG) == 0, "the mansion still gives name tags");
        h.assertTrue(count(roll(h, "chests/simple_dungeon", 400, 7L), Items.NAME_TAG) > 0, "dungeons keep their name tags natively");
        withSwitch(ParityConfig.NATIVE_CHEST_LOOT, false, () -> {
            List<ItemStack> off = roll(h, fresh(h, "chests/desert_pyramid"), 400, 7L);
            h.assertTrue(count(off, Items.SADDLE) > 0 && count(off, Items.LEATHER) == 0, "switch off: saddles " + count(off, Items.SADDLE)
                + ", leather " + count(off, Items.LEATHER));
            h.assertTrue(count(roll(h, fresh(h, "chests/woodland_mansion"), 400, 7L), Items.NAME_TAG) > 0, "switch off: no name tags in the mansion");
        });
        h.succeed();
    }

    private static boolean recipe(GameTestHelper h, String id) {
        return h.getLevel().getServer().getRecipeManager().byKey(mc(id)).isPresent();
    }

    /** WORLD-03: the native name tag recipe and its unlock exist (gated by a data condition on the switch). */
    @GameTest(template = T)
    public static void world_name_tag_recipe(GameTestHelper h) {
        h.assertTrue(recipe(h, "name_tag"), "no name tag recipe");
        h.assertTrue(h.getLevel().getServer().getAdvancements().get(mc("recipes/tools/name_tag")) != null, "no name tag recipe unlock");
        h.assertTrue(BuiltInRegistries.ITEM.wrapAsHolder(Items.IRON_NUGGET).is(TagKey.create(Registries.ITEM, mc("metal_nuggets"))), "#metal_nuggets");
        withSwitch(ParityConfig.NATIVE_NAME_TAG_RECIPE, false, () ->
            h.assertFalse(new WorldDataCondition("native_name_tag_recipe").test(ICondition.IContext.EMPTY), "switch off still loads the recipe"));
        h.succeed();
    }

    // ------------------------------------------------------------------ WORLD-05 horses

    private static boolean eat(AbstractHorse horse, Player player, ItemStack stack) {
        try {
            Method m = AbstractHorse.class.getDeclaredMethod("handleEating", Player.class, ItemStack.class);
            m.setAccessible(true);
            return (boolean) m.invoke(horse, player, stack);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** WORLD-05: a carrot heals a horse by 3 and adds 3 temper; it is horse food. Switch off: the carrot does nothing. */
    @GameTest(template = T)
    public static void world_horse_eats_carrot(GameTestHelper h) {
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        Horse horse = h.spawnWithNoFreeWill(EntityType.HORSE, 2, 2, 2);
        horse.setHealth(10.0F);
        int temper = horse.getTemper();
        h.assertTrue(eat(horse, player, new ItemStack(Items.CARROT)), "the horse did not eat the carrot");
        h.assertTrue(horse.getHealth() == 13.0F, "health after a carrot " + horse.getHealth());
        h.assertTrue(horse.getTemper() == temper + 3, "temper after a carrot " + horse.getTemper() + " (was " + temper + ")");
        h.assertTrue(new ItemStack(Items.CARROT).is(ItemTags.HORSE_FOOD), "carrot is not #horse_food");
        withSwitch(ParityConfig.NATIVE_HORSE_CARROTS, false, () -> {
            horse.setHealth(10.0F);
            h.assertFalse(eat(horse, player, new ItemStack(Items.CARROT)), "switch off: the horse ate the carrot");
            h.assertTrue(horse.getHealth() == 10.0F, "switch off: health " + horse.getHealth());
        });
        h.succeed();
    }

    // ------------------------------------------------------------------ WORLD-06 End weather (own batch: changes the weather)

    @GameTest(template = T, batch = "vworld_end_weather", timeoutTicks = 200)
    public static void world_end_has_no_weather(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        ServerLevel overworld = server.overworld();
        ServerLevel end = server.getLevel(Level.END);
        overworld.setWeatherParameters(0, 6000, true, true);
        h.runAfterDelay(40, () -> {
            float rain = end.getRainLevel(1.0F);
            float thunder = end.getThunderLevel(1.0F);
            boolean raining = end.isRaining();
            boolean owRain = overworld.getRainLevel(1.0F) > 0.0F;
            overworld.setWeatherParameters(6000, 0, false, false);
            h.assertTrue(owRain, "the overworld did not start raining");
            h.assertTrue(rain == 0.0F && thunder == 0.0F && !raining, "End rain " + rain + ", thunder " + thunder + ", raining " + raining);
            h.succeed();
        });
    }

    // ------------------------------------------------------------------ WORLD-07 lakes, WORLD-08 dripstone, WORLD-24 air (box template)

    private static void fill(GameTestHelper h, BlockPos from, BlockPos to, BlockState state) {
        for (BlockPos p : BlockPos.betweenClosed(from, to)) {
            h.getLevel().setBlock(h.absolutePos(p), state, 2);
        }
    }

    private static boolean place(GameTestHelper h, String configured, BlockPos rel, long seed) {
        ServerLevel level = h.getLevel();
        ConfiguredFeature<?, ?> f = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(mc(configured));
        return f.place(level, level.getChunkSource().getGenerator(), RandomSource.create(seed), h.absolutePos(rel));
    }

    private static int[] lavaXRange(GameTestHelper h) {
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(new BlockPos(0, 1, 0), new BlockPos(47, 18, 47))) {
            if (h.getLevel().getBlockState(h.absolutePos(p)).is(Blocks.LAVA)) {
                min = Math.min(min, p.getX());
                max = Math.max(max, p.getX());
            }
        }
        return new int[]{min, max};
    }

    /**
     * WORLD-07 (already native: VB's sulfur_caves LakeFeatureMixin moves every lake origin by -8/-8 after below(4)):
     * a lava lake's grid spans origin-8..origin+7, so its lava lies in origin-7..origin+6.
     */
    @GameTest(template = BOX, timeoutTicks = 100)
    public static void world_lake_is_centred(GameTestHelper h) {
        fill(h, new BlockPos(0, 1, 0), new BlockPos(47, 16, 47), Blocks.STONE.defaultBlockState());
        BlockPos origin = new BlockPos(24, 9, 24);
        h.assertTrue(place(h, "lake_lava", origin, 11L), "the lake was not placed");
        int[] range = lavaXRange(h);
        h.assertTrue(range[0] >= origin.getX() - 7 && range[0] < origin.getX() && range[1] <= origin.getX() + 6,
            "lava x " + range[0] + ".." + range[1] + " for origin " + origin.getX());
        h.succeed();
    }

    private static int dripstoneReach(GameTestHelper h, BlockPos origin) {
        int reach = 0;
        for (BlockPos p : BlockPos.betweenClosed(new BlockPos(0, 2, 0), new BlockPos(47, 14, 47))) {
            if (h.getLevel().getBlockState(h.absolutePos(p)).is(Blocks.DRIPSTONE_BLOCK)) {
                reach = Math.max(reach, Math.max(Math.abs(p.getX() - origin.getX()), Math.abs(p.getZ() - origin.getZ())));
            }
        }
        return reach;
    }

    private static void dripstoneCave(GameTestHelper h) {
        fill(h, new BlockPos(0, 1, 0), new BlockPos(47, 1, 47), Blocks.STONE.defaultBlockState());
        fill(h, new BlockPos(0, 2, 0), new BlockPos(47, 14, 47), Blocks.AIR.defaultBlockState());
        fill(h, new BlockPos(0, 15, 0), new BlockPos(47, 15, 47), Blocks.STONE.defaultBlockState());
    }

    /**
     * WORLD-08: with a strong wind the native column leans at most 16 - radius blocks per axis, so no dripstone is
     * further than 16 from the origin; the shipped large_dripstone caps the radius at 16.
     */
    @GameTest(template = BOX, timeoutTicks = 100)
    public static void world_large_dripstone_lean_is_clamped(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        LargeDripstoneConfiguration config = new LargeDripstoneConfiguration(30, ConstantInt.of(4), ConstantFloat.of(1.0F), 0.33F,
            ConstantFloat.of(0.5F), ConstantFloat.of(0.5F), ConstantFloat.of(2.5F), 4, 0.0F);
        BlockPos origin = new BlockPos(24, 8, 24);
        dripstoneCave(h);
        Feature.LARGE_DRIPSTONE.place(config, level, level.getChunkSource().getGenerator(), RandomSource.create(31L), h.absolutePos(origin));
        int reach = dripstoneReach(h, origin);
        h.assertTrue(reach > 0 && reach <= 16, "dripstone reaches " + reach + " blocks from the origin");
        var cf = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(mc("large_dripstone"));
        h.assertTrue(((LargeDripstoneConfiguration) cf.config()).columnRadius.getMaxValue() == 16,
            "large_dripstone radius up to " + ((LargeDripstoneConfiguration) cf.config()).columnRadius.getMaxValue());
        dripstoneCave(h);
        withSwitch(ParityConfig.NATIVE_LARGE_DRIPSTONE, false, () -> {
            Feature.LARGE_DRIPSTONE.place(config, level, level.getChunkSource().getGenerator(), RandomSource.create(31L), h.absolutePos(origin));
            int off = dripstoneReach(h, origin);
            h.assertTrue(off > 16, "switch off: dripstone reaches only " + off);
        });
        h.succeed();
    }

    private static int shortGrass(GameTestHelper h) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(new BlockPos(0, 2, 0), new BlockPos(47, 8, 47))) {
            if (h.getLevel().getBlockState(h.absolutePos(p)).is(Blocks.SHORT_GRASS)) {
                n++;
            }
        }
        return n;
    }

    /** WORLD-24: patch features place into cave air (native #air check). Switch off: only plain air. */
    @GameTest(template = BOX, timeoutTicks = 100)
    public static void world_patches_accept_cave_air(GameTestHelper h) {
        fill(h, new BlockPos(8, 1, 8), new BlockPos(32, 1, 32), Blocks.GRASS_BLOCK.defaultBlockState());
        fill(h, new BlockPos(8, 2, 8), new BlockPos(32, 8, 32), Blocks.CAVE_AIR.defaultBlockState());
        place(h, "patch_grass", new BlockPos(20, 2, 20), 5L);
        int on = shortGrass(h);
        h.assertTrue(on > 0, "no short grass placed into cave air");
        fill(h, new BlockPos(8, 2, 8), new BlockPos(32, 8, 32), Blocks.CAVE_AIR.defaultBlockState());
        withSwitch(ParityConfig.NATIVE_AIR_PREDICATES, false, () -> {
            place(h, "patch_grass", new BlockPos(20, 2, 20), 5L);
            h.assertTrue(shortGrass(h) == 0, "switch off: short grass in cave air");
        });
        h.succeed();
    }

    /**
     * WORLD-24 parity proof: 26.2's count + random_offset(trapezoid, plateau 0) + filter draws exactly what 1.21.1's
     * RandomPatchFeature draws, so the same seed gives the same patch positions. Passes before and after the fix.
     */
    @GameTest(template = BOX, timeoutTicks = 100)
    public static void world_patch_positions_match_native_draws(GameTestHelper h) {
        fill(h, new BlockPos(4, 1, 4), new BlockPos(40, 1, 40), Blocks.GRASS_BLOCK.defaultBlockState());
        BlockPos origin = new BlockPos(20, 2, 20);
        place(h, "patch_grass", origin, 99L);
        List<BlockPos> placed = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(new BlockPos(0, 2, 0), new BlockPos(47, 8, 47))) {
            if (h.getLevel().getBlockState(h.absolutePos(p)).is(Blocks.SHORT_GRASS)) {
                placed.add(p.immutable());
            }
        }
        // native: count 32, random_offset trapezoid(-7..7, plateau 0) x, trapezoid(-3..3) y, trapezoid(-7..7) z, #air filter, simple_block
        RandomSource r = RandomSource.create(99L);
        java.util.Set<BlockPos> expected = new java.util.HashSet<>();
        java.util.Set<BlockPos> filled = new java.util.HashSet<>();
        for (int i = 0; i < 32; i++) {
            int dx = r.nextInt(8) - r.nextInt(8);
            int dy = r.nextInt(4) - r.nextInt(4);
            int dz = r.nextInt(8) - r.nextInt(8);
            BlockPos p = origin.offset(dx, dy, dz);
            boolean air = p.getY() >= 2 && !filled.contains(p);
            boolean survives = p.getY() == 2 && p.getX() >= 4 && p.getX() <= 40 && p.getZ() >= 4 && p.getZ() <= 40;
            if (air && survives) {
                expected.add(p);
                filled.add(p);
            }
        }
        h.assertTrue(new java.util.HashSet<>(placed).equals(expected), "placed " + placed.size() + " " + placed + ", native draws " + expected.size() + " " + expected);
        h.succeed();
    }

    // ------------------------------------------------------------------ WORLD-09 spawn search

    private static long fitness(Climate.ParameterPoint point, Climate.TargetPoint target) {
        try {
            Method m = Climate.ParameterPoint.class.getDeclaredMethod("fitness", Climate.TargetPoint.class);
            m.setAccessible(true);
            return (long) m.invoke(point, target);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static long[] nativeCandidate(List<Climate.ParameterPoint> points, Climate.Sampler sampler, int x, int z) {
        Climate.TargetPoint t = sampler.sample(QuartPos.fromBlock(x), 0, QuartPos.fromBlock(z));
        Climate.TargetPoint zero = new Climate.TargetPoint(t.temperature(), t.humidity(), t.continentalness(), t.erosion(), 0L, t.weirdness());
        long min = Long.MAX_VALUE;
        for (Climate.ParameterPoint p : points) {
            min = Math.min(min, fitness(p, zero));
        }
        return new long[]{x, z, min * Mth.square(2048L) + Mth.square((long) x) + Mth.square((long) z)};
    }

    /** A port of the native 26.2 Climate.SpawnFinder. */
    private static BlockPos nativeSpawn(List<Climate.ParameterPoint> points, Climate.Sampler sampler) {
        long[] best = nativeCandidate(points, sampler, 0, 0);
        for (float[] pass : new float[][]{{2048.0F, 512.0F}, {512.0F, 32.0F}}) {
            float angle = 0.0F;
            float radius = pass[1];
            int ox = (int) best[0], oz = (int) best[1];
            while (radius <= pass[0]) {
                int x = ox + (int) (Math.sin(angle) * radius);
                int z = oz + (int) (Math.cos(angle) * radius);
                long[] c = nativeCandidate(points, sampler, x, z);
                if (c[2] < best[2]) {
                    best = c;
                }
                angle += pass[1] / radius;
                if (angle > Math.PI * 2) {
                    angle = 0.0F;
                    radius += pass[1];
                }
            }
        }
        return new BlockPos((int) best[0], 0, (int) best[1]);
    }

    /** WORLD-09: the world spawn search picks the native candidate for several overworld seeds. */
    @GameTest(template = T, timeoutTicks = 600)
    public static void world_spawn_search_is_native(GameTestHelper h) {
        HolderLookup.Provider registries = h.getLevel().registryAccess();
        NoiseGeneratorSettings settings = registries.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.OVERWORLD).value();
        List<String> wrong = new ArrayList<>();
        int differsOff = 0;
        for (long seed : new long[]{1L, 42L, 12345L, -7L, 2026L}) {
            Climate.Sampler sampler = RandomState.create(registries.asGetterLookup(), NoiseGeneratorSettings.OVERWORLD, seed).sampler();
            BlockPos game = Climate.findSpawnPosition(settings.spawnTarget(), sampler);
            BlockPos nat = nativeSpawn(settings.spawnTarget(), sampler);
            if (!game.equals(nat)) {
                wrong.add("seed " + seed + ": " + game.toShortString() + ", native " + nat.toShortString());
            }
        }
        h.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        h.succeed();
    }

    // ------------------------------------------------------------------ WORLD-10, WORLD-12 biomes and tags

    private static List<String> vegetation(GameTestHelper h, ResourceKey<Biome> biome) {
        Biome b = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME).get(biome);
        List<String> out = new ArrayList<>();
        var steps = b.getGenerationSettings().features();
        int step = GenerationStep.Decoration.VEGETAL_DECORATION.ordinal();
        if (steps.size() > step) {
            steps.get(step).forEach(f -> out.add(f.unwrapKey().map(k -> k.location().toString()).orElse("?")));
        }
        return out;
    }

    /** WORLD-10: native vegetation lists (no sugar cane in four biomes, no mushroom-field pumpkins, meadow grass). */
    @GameTest(template = T)
    public static void world_vegetation_lists_are_native(GameTestHelper h) {
        for (var biome : List.of(Biomes.DEEP_DARK, Biomes.DRIPSTONE_CAVES, Biomes.GROVE, Biomes.SNOWY_SLOPES)) {
            h.assertFalse(vegetation(h, biome).contains("minecraft:patch_sugar_cane"), biome.location() + " has sugar cane");
        }
        h.assertFalse(vegetation(h, Biomes.MUSHROOM_FIELDS).contains("minecraft:patch_pumpkin"), "mushroom fields have pumpkins");
        h.assertTrue(vegetation(h, Biomes.MUSHROOM_FIELDS).contains("minecraft:patch_sugar_cane"), "mushroom fields lost their sugar cane");
        List<String> meadow = vegetation(h, Biomes.MEADOW);
        h.assertTrue(meadow.contains("minecraft:patch_grass_meadow") && !meadow.contains("minecraft:patch_grass_plain"), "meadow grass: " + meadow);
        h.assertTrue(vegetation(h, Biomes.PLAINS).contains("minecraft:patch_grass_plain"), "plains lost their grass");
        h.succeed();
    }

    /** WORLD-12: strongholds are biased toward cherry groves too. */
    @GameTest(template = T)
    public static void world_stronghold_bias_has_cherry_grove(GameTestHelper h) {
        var biome = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.CHERRY_GROVE);
        h.assertTrue(biome.is(TagKey.create(Registries.BIOME, mc("stronghold_biased_to"))), "cherry grove is not #stronghold_biased_to");
        h.succeed();
    }

    // ------------------------------------------------------------------ WORLD-14 enchantments

    private static String enchantment(GameTestHelper h, String id) {
        Enchantment e = h.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT).get(mc(id));
        return Enchantment.DIRECT_CODEC.encodeStart(ops(h), e).getOrThrow().toString();
    }

    /** WORLD-14: Power I adds 1.0 (+0.5 per level); Frost Walker requires not riding. */
    @GameTest(template = T)
    public static void world_power_and_frost_walker(GameTestHelper h) {
        String power = enchantment(h, "power");
        h.assertTrue(power.contains("\"base\":1.0") && power.contains("\"per_level_above_first\":0.5"), "power " + power);
        String frost = enchantment(h, "frost_walker");
        h.assertTrue(frost.contains("\"vehicle\"") && frost.contains("minecraft:inverted"), "frost walker works while riding: " + frost);
        withSwitch(ParityConfig.NATIVE_POWER_FROST_WALKER, false, () ->
            h.assertFalse(WorldPacks.active().contains("native_power_frost_walker"), "switch off still adds the enchantment pack"));
        h.succeed();
    }

    // ------------------------------------------------------------------ WORLD-16 damage types

    /** WORLD-16: a falling player's mace hit is mace_smash damage ("was smashed by"); switch off: player_attack. */
    @GameTest(template = T)
    public static void world_mace_smash_damage_type(GameTestHelper h) {
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.MACE));
        Zombie zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, 2, 2, 3);
        player.fallDistance = 3.0F;
        player.attack(zombie);
        DamageSource source = zombie.getLastDamageSource();
        h.assertTrue(source != null && source.is(NativeDamage.MACE_SMASH), "mace smash source " + (source == null ? null : source.type().msgId()));
        h.assertTrue(source.is(net.minecraft.tags.DamageTypeTags.IS_PLAYER_ATTACK), "mace_smash is not #is_player_attack");
        h.assertTrue(source.type().msgId().equals("mace_smash"), "message id " + source.type().msgId());
        Zombie second = h.spawnWithNoFreeWill(EntityType.ZOMBIE, 4, 2, 3);
        withSwitch(ParityConfig.NATIVE_DAMAGE_TYPES, false, () -> {
            player.fallDistance = 3.0F;
            player.resetAttackStrengthTicker();
            player.attack(second);
            DamageSource off = second.getLastDamageSource();
            h.assertTrue(off != null && off.is(DamageTypes.PLAYER_ATTACK), "switch off source " + (off == null ? null : off.type().msgId()));
        });
        h.succeed();
    }

    /** WORLD-16: landing an ender pearl deals ender_pearl damage (5, #is_fall). */
    @GameTest(template = T, timeoutTicks = 100)
    public static void world_ender_pearl_damage_type(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        ServerPlayer player = h.makeMockServerPlayerInLevel();
        Vec3 at = h.absoluteVec(new Vec3(4.5, 2.0, 4.5));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        player.setGameMode(GameType.SURVIVAL);
        try {
            var f = ServerPlayer.class.getDeclaredField("spawnInvulnerableTime");
            f.setAccessible(true);
            f.setInt(player, 0);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        // The native counterpart of the spawn protection: the client-loaded wait (SYS-13).
        if (player.connection instanceof com.coolfreeze23.vbparity.systems.core.ClientLoaded.State loaded) {
            loaded.vbp$markClientLoaded();
        }
        ThrownEnderpearl pearl = new ThrownEnderpearl(level, player);
        pearl.setPos(h.absoluteVec(new Vec3(4.5, 4.0, 4.5)));
        pearl.setDeltaMovement(0.0, -0.7, 0.0);
        level.addFreshEntity(pearl);
        h.succeedWhen(() -> {
            h.assertTrue(pearl.isRemoved(), "pearl has not landed");
            DamageSource source = player.getLastDamageSource();
            h.assertTrue(source != null && source.is(NativeDamage.ENDER_PEARL), "pearl damage " + (source == null ? null : source.type().msgId()));
            h.assertTrue(source.is(net.minecraft.tags.DamageTypeTags.IS_FALL), "ender_pearl is not #is_fall");
            level.getServer().getPlayerList().remove(player);
        });
    }

    /** WORLD-16: Over-Overkill needs the mace_smash damage tag. */
    @GameTest(template = T)
    public static void world_overoverkill_needs_mace_smash(GameTestHelper h) {
        AdvancementHolder adv = h.getLevel().getServer().getAdvancements().get(mc("adventure/overoverkill"));
        String json = net.minecraft.advancements.Advancement.CODEC.encodeStart(ops(h), adv.value()).getOrThrow().toString();
        h.assertTrue(json.contains("minecraft:mace_smash") && !json.contains("minecraft:is_player_attack"), "overoverkill " + json);
        h.succeed();
    }

    // ------------------------------------------------------------------ WORLD-17 heads

    private static List<ItemStack> namedHeadDrops(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(new BlockPos(3, 2, 3));
        level.setBlock(pos, Blocks.ZOMBIE_HEAD.defaultBlockState(), 3);
        BlockEntity be = level.getBlockEntity(pos);
        ItemStack named = new ItemStack(Items.ZOMBIE_HEAD);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Bob"));
        be.applyComponentsFromItemStack(named);
        return Block.getDrops(level.getBlockState(pos), level, pos, be);
    }

    /** WORLD-17: a renamed zombie head keeps its name when broken. */
    @GameTest(template = T)
    public static void world_named_heads_keep_their_name(GameTestHelper h) {
        List<ItemStack> drops = namedHeadDrops(h);
        h.assertTrue(drops.size() == 1 && "Bob".equals(drops.get(0).getHoverName().getString()), "drops " + drops);
        withSwitch(ParityConfig.NATIVE_SKULL_NAMES, false, () -> {
            List<ItemStack> off = namedHeadDrops(h);
            h.assertTrue(off.size() == 1 && !off.get(0).has(DataComponents.CUSTOM_NAME), "switch off: drops " + off);
        });
        h.succeed();
    }

    // ------------------------------------------------------------------ WORLD-18, WORLD-19, WORLD-20 recipes and advancements

    /** WORLD-18: the native stonecutter recipes from stone and deepslate, and the native ids for the renamed ones. */
    @GameTest(template = T)
    public static void world_native_stonecutting(GameTestHelper h) {
        for (String id : List.of("cobblestone_from_stone_stonecutting", "cobblestone_wall_from_stone_stonecutting",
            "cobbled_deepslate_from_deepslate_stonecutting", "deepslate_tile_wall_from_deepslate_stonecutting",
            "chiseled_stone_bricks_from_stone_stonecutting", "quartz_slab_from_quartz_block_stonecutting")) {
            h.assertTrue(recipe(h, id), "no recipe " + id);
        }
        for (String id : List.of("chiseled_stone_bricks_stone_from_stonecutting", "quartz_slab_from_stonecutting", "stone_brick_walls_from_stone_stonecutting")) {
            h.assertFalse(recipe(h, id), "the 1.21.1 id " + id + " is still loaded");
        }
        withSwitch(ParityConfig.NATIVE_STONECUTTING, false, () ->
            h.assertFalse(new WorldDataCondition("native_stonecutting").test(ICondition.IContext.EMPTY) || WorldPacks.active().contains("native_stonecutting"),
                "switch off still loads the native stonecutting data"));
        h.succeed();
    }

    /** WORLD-19: recipe book category and group of the current game (bed dyeing: misc, bed_dye). */
    @GameTest(template = T)
    public static void world_recipe_book_categories(GameTestHelper h) {
        RecipeHolder<?> bed = h.getLevel().getServer().getRecipeManager().byKey(mc("dye_white_bed")).orElseThrow();
        CraftingRecipe r = (CraftingRecipe) bed.value();
        h.assertTrue(r.category() == CraftingBookCategory.MISC && r.getGroup().equals("bed_dye"), "dye_white_bed " + r.category() + " / " + r.getGroup());
        CraftingRecipe gray = (CraftingRecipe) h.getLevel().getServer().getRecipeManager().byKey(mc("gray_dye")).orElseThrow().value();
        h.assertTrue(gray.getGroup().equals("gray_dye"), "gray_dye group '" + gray.getGroup() + "'");
        h.succeed();
    }

    /** WORLD-20: Country Lode, Take Me Home is under Adventure; the old Nether one has no display. */
    @GameTest(template = T)
    public static void world_lodestone_advancement_moved(GameTestHelper h) {
        var advancements = h.getLevel().getServer().getAdvancements();
        AdvancementHolder adventure = advancements.get(mc("adventure/use_lodestone"));
        h.assertTrue(adventure != null && adventure.value().parent().orElseThrow().equals(mc("adventure/root")), "no adventure/use_lodestone");
        AdvancementHolder nether = advancements.get(mc("nether/use_lodestone"));
        h.assertTrue(nether == null || nether.value().display().isEmpty(), "nether/use_lodestone is still shown");
        h.succeed();
    }

    // ------------------------------------------------------------------ WORLD-21 sky darkening (own batch: changes the time)

    @GameTest(template = T, batch = "vworld_sky")
    public static void world_sky_darkening_follows_the_day_timeline(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        long time = level.getDayTime();
        Map<Long, Integer> expected = Map.of(12035L, 1, 12367L, 3, 23468L, 4, 6000L, 0, 18000L, 11, 13000L, 6);
        List<String> wrong = new ArrayList<>();
        try {
            expected.forEach((t, want) -> {
                level.setDayTime(t);
                level.updateSkyBrightness();
                if (level.getSkyDarken() != want) {
                    wrong.add(t + ": " + level.getSkyDarken() + " (native " + want + ")");
                }
            });
            withSwitch(ParityConfig.NATIVE_SKY_DARKEN, false, () -> {
                level.setDayTime(12367L);
                level.updateSkyBrightness();
                if (level.getSkyDarken() != 2) {
                    wrong.add("switch off 12367: " + level.getSkyDarken() + " (1.21.1 2)");
                }
            });
        } finally {
            level.setDayTime(time);
            level.updateSkyBrightness();
        }
        h.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        h.succeed();
    }

    // ------------------------------------------------------------------ WORLD-22 world border per dimension (own batch)

    private static int run(ServerLevel level, String command) {
        CommandSourceStack source = level.getServer().createCommandSourceStack().withLevel(level).withPermission(4).withSuppressedOutput();
        try {
            return level.getServer().getCommands().getDispatcher().execute(command, source);
        } catch (CommandSyntaxException e) {
            throw new IllegalStateException(command, e);
        }
    }

    @GameTest(template = T, batch = "vworld_border")
    public static void world_border_is_per_dimension(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        ServerLevel overworld = server.overworld();
        ServerLevel nether = server.getLevel(Level.NETHER);
        ServerLevel end = server.getLevel(Level.END);
        double overworldSize = overworld.getWorldBorder().getSize();
        double endSize = end.getWorldBorder().getSize();
        List<String> wrong = new ArrayList<>();
        try {
            run(nether, "worldborder set 1000");
            run(nether, "worldborder center 100 200");
            if (nether.getWorldBorder().getSize() != 1000.0) wrong.add("nether size " + nether.getWorldBorder().getSize());
            if (nether.getWorldBorder().getCenterX() != 100.5 || nether.getWorldBorder().getCenterZ() != 200.5) { // block centres
                wrong.add("nether centre " + nether.getWorldBorder().getCenterX() + "," + nether.getWorldBorder().getCenterZ());
            }
            if (overworld.getWorldBorder().getSize() != overworldSize) wrong.add("overworld size changed to " + overworld.getWorldBorder().getSize());
            if (end.getWorldBorder().getSize() != endSize) wrong.add("end size changed to " + end.getWorldBorder().getSize());
            if (run(nether, "worldborder get") != 1000) wrong.add("nether worldborder get " + run(nether, "worldborder get"));
            withSwitch(ParityConfig.NATIVE_PER_DIMENSION_BORDER, false, () -> {
                int got = run(nether, "worldborder get");
                if (got != (int) Math.round(overworldSize)) wrong.add("switch off: worldborder get in the nether " + got);
            });
            WorldBorder.Settings shared = new WorldBorder().createSettings();
            CompoundTag tag = new CompoundTag();
            shared.write(tag);
            tag.putDouble("BorderCenterX", 800.0);
            tag.putDouble("BorderCenterZ", -1600.0);
            var migrated = PerDimensionBorder.migrate(WorldBorder.Settings.read(new com.mojang.serialization.Dynamic<>(net.minecraft.nbt.NbtOps.INSTANCE, tag),
                WorldBorder.DEFAULT_SETTINGS), 8.0);
            if (migrated.getCenterX() != 100.0 || migrated.getCenterZ() != -200.0) wrong.add("migrated centre " + migrated.getCenterX() + "," + migrated.getCenterZ());
        } finally {
            nether.getWorldBorder().setCenter(0.0, 0.0);
            nether.getWorldBorder().setSize(endSize);
        }
        h.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        h.succeed();
    }
}
