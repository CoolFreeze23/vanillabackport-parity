package com.coolfreeze23.vbparity.ldata;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.ldata.worldgen.NativeFeatureFields;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import io.netty.channel.embedded.EmbeddedChannel;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateAdvancementsPacket;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.Filterable;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.InactiveProfiler;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.GeodeBlockSettings;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.configurations.GeodeConfiguration;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSet;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.ChannelAttributes;

/** Leftover data items DATA-R01 (special recipe fields, show_notification), A07 (input), F05 (worldgen fields), L01 (slots), A02 (quiet update). */
@GameTestHolder(VBParity.MOD_ID)
@PrefixGameTestTemplate(false)
public class LdataGameTests {
    private static final String T = "misc_platform";

    // ------------------------------------------------------------------ helpers

    private static JsonElement json(String text) {
        return JsonParser.parseString(text);
    }

    private static RegistryOps<JsonElement> ops(ServerLevel level) {
        return RegistryOps.create(JsonOps.INSTANCE, level.registryAccess());
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("vbparity", path);
    }

    private static <T> T withSwitch(ModConfigSpec.BooleanValue sw, boolean value, Supplier<T> body) {
        boolean previous = sw.get();
        sw.set(value);
        try {
            return body.get();
        } finally {
            sw.set(previous);
        }
    }

    private static RecipeManager load(ServerLevel level, Map<ResourceLocation, JsonElement> recipes) {
        RecipeManager manager = new RecipeManager(level.registryAccess());
        manager.injectContext(ICondition.IContext.EMPTY, level.registryAccess());
        try {
            Method apply = RecipeManager.class.getDeclaredMethod("apply", Map.class, net.minecraft.server.packs.resources.ResourceManager.class,
                net.minecraft.util.profiling.ProfilerFiller.class);
            apply.setAccessible(true);
            apply.invoke(manager, new LinkedHashMap<>(recipes), level.getServer().getResourceManager(), InactiveProfiler.INSTANCE);
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("RecipeManager.apply: " + e);
        }
        return manager;
    }

    /** A server player with its own embedded channel whose client declares the given optional channels. */
    private record TestPlayer(ServerPlayer player, EmbeddedChannel channel) {
        List<Object> drain() {
            List<Object> out = new ArrayList<>();
            Object o;
            while ((o = this.channel.readOutbound()) != null) {
                out.add(o);
            }
            return out;
        }

        void remove() {
            if (!this.player.isRemoved()) {
                this.player.server.getPlayerList().remove(this.player);
            }
        }
    }

    private static TestPlayer player(GameTestHelper helper, String name, ResourceLocation... channels) {
        ServerLevel level = helper.getLevel();
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
        ServerPlayer player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        EmbeddedChannel channel = new EmbeddedChannel(connection);
        for (ResourceLocation c : channels) {
            ChannelAttributes.getOrCreateAdHocChannels(connection).add(c);
        }
        level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        return new TestPlayer(player, channel);
    }

    private static void clear(GameTestHelper h, int x0, int y0, int z0, int x1, int y1, int z1) {
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    h.getLevel().setBlock(h.absolutePos(new BlockPos(x, y, z)), Blocks.AIR.defaultBlockState(), 2 | 16);
                }
            }
        }
    }

    // ------------------------------------------------------------------ DATA-R01 (c) special recipe fields

    private static final String ROCKET = "{\"type\":\"minecraft:crafting_special_firework_rocket\",\"shell\":\"minecraft:bedrock\",\"fuel\":\"minecraft:gunpowder\","
        + "\"star\":\"minecraft:firework_star\",\"result\":{\"id\":\"minecraft:firework_rocket\",\"count\":5}}";
    private static final String BOOK = "{\"type\":\"minecraft:crafting_special_bookcloning\",\"source\":\"minecraft:written_book\",\"material\":\"minecraft:writable_book\","
        + "\"allowed_generations\":{\"min\":0,\"max\":2},\"result\":{\"id\":\"minecraft:written_book\"}}";
    private static final String POT = "{\"type\":\"minecraft:crafting_decorated_pot\",\"back\":\"minecraft:bedrock\",\"left\":\"minecraft:brick\","
        + "\"right\":\"minecraft:brick\",\"front\":\"minecraft:brick\",\"result\":{\"id\":\"minecraft:decorated_pot\",\"count\":2}}";

    /**
     * DATA-R01 (c): native special recipes with non-vanilla fields (a bedrock rocket shell giving 5, book cloning up to
     * generation 2, a pot whose back must be bedrock giving 2) craft with those values; switch off: the 1.21.1 classes.
     */
    @GameTest(template = T)
    public static void ldata_special_recipe_fields(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Map<ResourceLocation, JsonElement> map = new LinkedHashMap<>();
        map.put(id("ldata_rocket"), json(ROCKET));
        map.put(id("ldata_book"), json(BOOK));
        map.put(id("ldata_pot"), json(POT));
        map.put(id("ldata_bad_book"), json(BOOK.replace("\"max\":2", "\"max\":3")));
        RecipeManager on = withSwitch(ParityConfig.NATIVE_SPECIAL_RECIPE_FIELDS, true, () -> load(level, map));
        RecipeManager off = withSwitch(ParityConfig.NATIVE_SPECIAL_RECIPE_FIELDS, false, () -> load(level, map));

        CraftingInput bedrockRocket = CraftingInput.of(2, 1, List.of(new ItemStack(Items.BEDROCK), new ItemStack(Items.GUNPOWDER)));
        CraftingInput paperRocket = CraftingInput.of(2, 1, List.of(new ItemStack(Items.PAPER), new ItemStack(Items.GUNPOWDER)));
        ItemStack rocket = on.getRecipeFor(RecipeType.CRAFTING, bedrockRocket, level).map(r -> r.value().assemble(bedrockRocket, level.registryAccess()))
            .orElse(ItemStack.EMPTY);
        h.assertTrue(rocket.is(Items.FIREWORK_ROCKET) && rocket.getCount() == 5, "bedrock shell rocket: " + rocket);
        Fireworks fireworks = rocket.get(DataComponents.FIREWORKS);
        h.assertTrue(fireworks != null && fireworks.flightDuration() == 1, "rocket flight: " + fireworks);
        h.assertTrue(on.getRecipeFor(RecipeType.CRAFTING, paperRocket, level).isEmpty(), "paper still crafts the native rocket");
        h.assertTrue(off.getRecipeFor(RecipeType.CRAFTING, bedrockRocket, level).isEmpty(), "1.21.1 crafted a bedrock rocket (test not sensitive)");
        h.assertTrue(off.getRecipeFor(RecipeType.CRAFTING, paperRocket, level).isPresent(), "1.21.1 rocket missing with the switch off");

        ItemStack copyOfCopy = new ItemStack(Items.WRITTEN_BOOK);
        copyOfCopy.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough("t"), "a", 2, List.of(), true));
        CraftingInput book = CraftingInput.of(2, 1, List.of(copyOfCopy, new ItemStack(Items.WRITABLE_BOOK)));
        ItemStack copied = on.getRecipeFor(RecipeType.CRAFTING, book, level).map(r -> r.value().assemble(book, level.registryAccess())).orElse(ItemStack.EMPTY);
        WrittenBookContent content = copied.get(DataComponents.WRITTEN_BOOK_CONTENT);
        h.assertTrue(content != null && content.generation() == 3, "generation-2 copy: " + copied + " " + content);
        // 1.21.1 matches any written book and gives nothing for generation 2 at assemble
        ItemStack copiedOff = off.getRecipeFor(RecipeType.CRAFTING, book, level).map(r -> r.value().assemble(book, level.registryAccess())).orElse(ItemStack.EMPTY);
        h.assertTrue(copiedOff.isEmpty(), "1.21.1 copied a copy of a copy (test not sensitive): " + copiedOff);
        h.assertTrue(on.byKey(id("ldata_bad_book")).isEmpty(), "allowed_generations 0..3 loaded (native rejects it)");

        ItemStack brick = new ItemStack(Items.BRICK);
        CraftingInput pot = CraftingInput.of(3, 3, List.of(ItemStack.EMPTY, new ItemStack(Items.BEDROCK), ItemStack.EMPTY, brick.copy(), ItemStack.EMPTY,
            brick.copy(), ItemStack.EMPTY, brick.copy(), ItemStack.EMPTY));
        ItemStack pots = on.getRecipeFor(RecipeType.CRAFTING, pot, level).map(r -> r.value().assemble(pot, level.registryAccess())).orElse(ItemStack.EMPTY);
        h.assertTrue(pots.is(Items.DECORATED_POT) && pots.getCount() == 2, "bedrock-backed pot: " + pots);
        h.assertTrue(off.getRecipeFor(RecipeType.CRAFTING, pot, level).isEmpty(), "1.21.1 crafted a bedrock-backed pot (test not sensitive)");
        h.succeed();
    }

    // ------------------------------------------------------------------ DATA-R01 show_notification

    /**
     * DATA-R01: a shapeless recipe with {@code show_notification: false} is collected while recipes load, sent to a
     * client with the channel, and suppresses its unlock toast there; one with true is not. Switch off: nothing is sent.
     */
    @GameTest(template = T)
    public static void ldata_recipe_notifications(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Map<ResourceLocation, JsonElement> map = new LinkedHashMap<>();
        map.put(id("ldata_quiet"), json("{\"type\":\"minecraft:crafting_shapeless\",\"ingredients\":[\"minecraft:bedrock\"],\"result\":{\"id\":\"minecraft:dirt\"},"
            + "\"show_notification\":false}"));
        map.put(id("ldata_loud"), json("{\"type\":\"minecraft:crafting_shapeless\",\"ingredients\":[\"minecraft:barrier\"],\"result\":{\"id\":\"minecraft:dirt\"},"
            + "\"show_notification\":true}"));
        RecipeManager manager = load(level, map);
        h.assertTrue(manager.byKey(id("ldata_quiet")).isPresent(), "quiet recipe did not load");
        RecipeNotifications.Payload on = withSwitch(ParityConfig.NATIVE_RECIPE_NOTIFICATIONS, true, () -> RecipeNotifications.payload(manager));
        RecipeNotifications.Payload off = withSwitch(ParityConfig.NATIVE_RECIPE_NOTIFICATIONS, false, () -> RecipeNotifications.payload(manager));
        h.assertTrue(on.quiet().equals(List.of(id("ldata_quiet"))), "quiet ids: " + on.quiet());
        h.assertTrue(off.quiet().isEmpty(), "switch off still sends " + off.quiet());

        TestPlayer tp = player(h, "ldata-r01n", RecipeNotifications.Payload.TYPE.id());
        try {
            tp.drain();
            withSwitch(ParityConfig.NATIVE_RECIPE_NOTIFICATIONS, true, () -> {
                RecipeNotifications.send(tp.player());
                return null;
            });
            boolean sent = tp.drain().stream().anyMatch(p -> p instanceof ClientboundCustomPayloadPacket c && c.payload() instanceof RecipeNotifications.Payload);
            h.assertTrue(sent, "no recipe_notifications payload sent to a client with the channel");
        } finally {
            tp.remove();
        }
        RecipeNotifications.receive(on);
        try {
            h.assertTrue(RecipeNotifications.suppressed(id("ldata_quiet")) && !RecipeNotifications.suppressed(id("ldata_loud")),
                "client suppression: quiet " + RecipeNotifications.suppressed(id("ldata_quiet")) + ", loud " + RecipeNotifications.suppressed(id("ldata_loud")));
        } finally {
            RecipeNotifications.clearClient();
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ DATA-A07 input predicate

    /**
     * DATA-A07: the {@code input} predicate tests the keys the client reported (forward held while the player stands
     * still); a client with the channel that reported nothing reads all keys released. Switch off: 1.21.1 movement reading.
     */
    @GameTest(template = T)
    public static void ldata_input_predicate_reads_client_keys(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        EntityPredicate forward = EntityPredicate.CODEC.parse(ops(level), json("{\"minecraft:type_specific/player\":{\"input\":{\"forward\":true}}}")).getOrThrow();
        EntityPredicate notJumping = EntityPredicate.CODEC.parse(ops(level), json("{\"minecraft:type_specific/player\":{\"input\":{\"jump\":false}}}")).getOrThrow();
        TestPlayer tp = player(h, "ldata-a07", NativeInput.Payload.TYPE.id());
        try {
            ServerPlayer player = tp.player();
            player.zza = 0.0F;
            boolean silent = withSwitch(ParityConfig.NATIVE_INPUT_PREDICATE, true, () -> notJumping.matches(level, player.position(), player)
                && !forward.matches(level, player.position(), player));
            h.assertTrue(silent, "a client that sent nothing must read all keys released");
            NativeInput.receive(player, new NativeInput.Keys(true, false, false, false, false, false, false));
            boolean on = withSwitch(ParityConfig.NATIVE_INPUT_PREDICATE, true, () -> forward.matches(level, player.position(), player));
            boolean off = withSwitch(ParityConfig.NATIVE_INPUT_PREDICATE, false, () -> forward.matches(level, player.position(), player));
            h.assertTrue(on && !off, "forward key held, standing still: native " + on + ", 1.21.1 " + off);
        } finally {
            tp.remove();
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ DATA-A02 quiet update

    /**
     * DATA-A02: {@code /advancement grant … everything} to a client with the channel sends its progress as one normal
     * (non-reset) update inside the quiet payload, and no reset packet.
     */
    @GameTest(template = T)
    public static void ldata_grant_everything_quiet_update(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        TestPlayer tp = player(h, "ldata-a02", QuietAdvancements.Payload.TYPE.id());
        try {
            ServerPlayer player = tp.player();
            player.getAdvancements().flushDirty(player);
            tp.drain();
            withSwitch(ParityConfig.NATIVE_GRANT_EVERYTHING_QUIET, true, () -> {
                try {
                    return level.getServer().getCommands().getDispatcher().execute("advancement grant " + player.getGameProfile().getName() + " everything",
                        level.getServer().createCommandSourceStack().withSuppressedOutput());
                } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
                    throw new IllegalStateException(e);
                }
            });
            player.getAdvancements().flushDirty(player);
            List<Object> packets = tp.drain();
            AdvancementHolder story = level.getServer().getAdvancements().get(ResourceLocation.withDefaultNamespace("story/mine_stone"));
            h.assertTrue(player.getAdvancements().getOrStartProgress(story).isDone(), "grant everything did not grant");
            List<ClientboundUpdateAdvancementsPacket> quiet = new ArrayList<>();
            long resets = 0;
            for (Object p : packets) {
                if (p instanceof ClientboundCustomPayloadPacket c && c.payload() instanceof QuietAdvancements.Payload payload) {
                    quiet.add(payload.packet());
                } else if (p instanceof ClientboundUpdateAdvancementsPacket u && u.shouldReset()) {
                    resets++;
                }
            }
            h.assertTrue(resets == 0, resets + " reset packets sent to a client with the channel");
            h.assertTrue(quiet.size() == 1 && !quiet.get(0).shouldReset() && quiet.get(0).getProgress().containsKey(story.id()),
                "quiet update: " + quiet.size() + " payloads" + (quiet.isEmpty() ? "" : ", reset " + quiet.get(0).shouldReset()));
        } finally {
            tp.remove();
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ DATA-F05 worldgen config fields

    private static DataResult<ConfiguredFeature<?, ?>> withConfigFields(ServerLevel level, String feature, String path, Map<String, String> fields) {
        ConfiguredFeature<?, ?> cf = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(ResourceLocation.withDefaultNamespace(feature));
        if (cf == null) {
            throw new GameTestAssertException("no configured feature " + feature);
        }
        JsonObject encoded = ConfiguredFeature.DIRECT_CODEC.encodeStart(ops(level), cf).getOrThrow().getAsJsonObject();
        JsonObject target = encoded.getAsJsonObject("config");
        if (!path.isEmpty()) {
            target = target.getAsJsonObject(path);
        }
        for (Map.Entry<String, String> e : fields.entrySet()) {
            target.add(e.getKey(), json(e.getValue()));
        }
        return ConfiguredFeature.DIRECT_CODEC.parse(ops(level), encoded).map(c -> (ConfiguredFeature<?, ?>) c);
    }

    private static Object configOf(ConfiguredFeature<?, ?> cf) {
        return cf.config() instanceof GeodeConfiguration geode ? geode.geodeBlockSettings : cf.config();
    }

    /**
     * DATA-F05: the native fields of lake, large dripstone, root system, vegetation patch and geode configs (inline block
     * lists included) decode and reach the features; switch off: inline lists fail as in 1.21.1, other fields are ignored.
     */
    @GameTest(template = T)
    public static void ldata_worldgen_fields_decode(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        String bedrock = "{\"type\":\"minecraft:matching_blocks\",\"blocks\":\"minecraft:bedrock\"}";
        record Case(String feature, String path, Map<String, String> fields, Class<?> kind, boolean inline) {
        }
        List<Case> cases = List.of(
            new Case("lake_lava", "", Map.of("can_replace_with_barrier", bedrock), NativeFeatureFields.LakeFields.class, false),
            new Case("large_dripstone", "", Map.of("replaceable_blocks", "[\"minecraft:sponge\"]"), NativeFeatureFields.DripstoneFields.class, false),
            new Case("rooted_azalea_tree", "", Map.of("level_test_distance", "2", "max_level_deviation", "3", "root_replaceable", "[\"minecraft:sponge\"]"),
                NativeFeatureFields.RootFields.class, true),
            new Case("moss_patch", "", Map.of("replaceable", "[\"minecraft:sponge\"]"), NativeFeatureFields.VegetationFields.class, true),
            new Case("amethyst_geode", "blocks", Map.of("cannot_replace", "[\"minecraft:bedrock\"]", "invalid_blocks", "[\"minecraft:sponge\"]"),
                NativeFeatureFields.GeodeFields.class, true));
        for (Case c : cases) {
            DataResult<ConfiguredFeature<?, ?>> on = withSwitch(ParityConfig.NATIVE_WORLDGEN_CONFIG_FIELDS, true, () -> withConfigFields(level, c.feature, c.path, c.fields));
            h.assertTrue(on.result().isPresent(), c.feature + " with native fields failed: " + on.error().map(Object::toString).orElse(""));
            Object fields = NativeFeatureFields.of(configOf(on.getOrThrow()), c.kind);
            h.assertTrue(fields != null, c.feature + ": native fields not attached");
            DataResult<ConfiguredFeature<?, ?>> off = withSwitch(ParityConfig.NATIVE_WORLDGEN_CONFIG_FIELDS, false, () -> withConfigFields(level, c.feature, c.path, c.fields));
            if (c.inline) {
                h.assertTrue(off.error().isPresent(), c.feature + ": 1.21.1 decoded an inline list (test not sensitive)");
            } else {
                h.assertTrue(off.result().isPresent() && NativeFeatureFields.of(configOf(off.getOrThrow()), c.kind) == null, c.feature + ": fields with the switch off");
            }
        }
        // root system level test values
        NativeFeatureFields.RootFields root = NativeFeatureFields.of(configOf(withConfigFields(level, "rooted_azalea_tree", "",
            Map.of("level_test_distance", "2", "max_level_deviation", "3")).getOrThrow()), NativeFeatureFields.RootFields.class);
        h.assertTrue(root != null && root.levelTestDistance() == 2 && root.maxLevelDeviation() == 3, "root fields: " + root);
        // geode lists
        GeodeBlockSettings geode = (GeodeBlockSettings) configOf(withConfigFields(level, "amethyst_geode", "blocks",
            Map.of("invalid_blocks", "[\"minecraft:sponge\"]")).getOrThrow());
        NativeFeatureFields.GeodeFields geodeFields = NativeFeatureFields.of(geode, NativeFeatureFields.GeodeFields.class);
        h.assertTrue(geodeFields != null && geodeFields.invalidBlocks() != null && geodeFields.invalidBlocks().test(Blocks.SPONGE.defaultBlockState())
            && !geodeFields.invalidBlocks().test(Blocks.BEDROCK.defaultBlockState()), "geode invalid_blocks list: " + geodeFields);
        h.succeed();
    }

    private static final String MUSHROOM = "{\"type\":\"minecraft:huge_brown_mushroom\",\"config\":{"
        + "\"cap_provider\":{\"type\":\"minecraft:simple_state_provider\",\"state\":{\"Name\":\"minecraft:brown_mushroom_block\"}},"
        + "\"stem_provider\":{\"type\":\"minecraft:simple_state_provider\",\"state\":{\"Name\":\"minecraft:mushroom_stem\"}},"
        + "\"foliage_radius\":3,\"can_place_on\":{\"type\":\"minecraft:matching_blocks\",\"blocks\":\"minecraft:bedrock\"}}}";

    /** DATA-F05: a huge mushroom whose can_place_on matches bedrock grows on bedrock; switch off: 1.21.1 needs dirt or a grow block. */
    @GameTest(template = T)
    public static void ldata_huge_mushroom_can_place_on(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos floor = new BlockPos(4, 1, 4);
        BlockPos origin = floor.above();
        boolean[] grown = new boolean[2];
        for (int run = 0; run < 2; run++) {
            boolean on = run == 0;
            clear(h, 0, 1, 0, 8, 13, 8);
            h.setBlock(floor, Blocks.BEDROCK);
            ConfiguredFeature<?, ?> cf = withSwitch(ParityConfig.NATIVE_WORLDGEN_CONFIG_FIELDS, on,
                () -> ConfiguredFeature.DIRECT_CODEC.parse(ops(level), json(MUSHROOM)).getOrThrow());
            cf.place(level, level.getChunkSource().getGenerator(), RandomSource.create(7L), h.absolutePos(origin));
            grown[run] = level.getBlockState(h.absolutePos(origin)).is(Blocks.MUSHROOM_STEM);
        }
        clear(h, 0, 1, 0, 8, 13, 8);
        h.assertTrue(grown[0] && !grown[1], "mushroom on bedrock: native " + grown[0] + ", 1.21.1 " + grown[1]);
        h.succeed();
    }

    private static final String PATCH = "{\"type\":\"minecraft:vegetation_patch\",\"config\":{\"replaceable\":[\"minecraft:sponge\"],"
        + "\"ground_state\":{\"type\":\"minecraft:simple_state_provider\",\"state\":{\"Name\":\"minecraft:moss_block\"}},"
        + "\"vegetation_feature\":{\"feature\":{\"type\":\"minecraft:no_op\",\"config\":{}},\"placement\":[]},"
        + "\"surface\":\"floor\",\"depth\":1,\"extra_bottom_block_chance\":0.0,\"vertical_range\":5,\"vegetation_chance\":0.0,"
        + "\"xz_radius\":0,\"extra_edge_column_chance\":0.0}}";

    /** DATA-F05: a vegetation patch with an inline replaceable list replaces a listed block; switch off: the config does not load (1.21.1 tag only). */
    @GameTest(template = T)
    public static void ldata_vegetation_patch_inline_replaceable(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos floor = new BlockPos(4, 1, 4);
        clear(h, 0, 1, 0, 8, 6, 8);
        h.setBlock(floor, Blocks.SPONGE);
        DataResult<ConfiguredFeature<?, ?>> off = withSwitch(ParityConfig.NATIVE_WORLDGEN_CONFIG_FIELDS, false,
            () -> ConfiguredFeature.DIRECT_CODEC.parse(ops(level), json(PATCH)).map(c -> (ConfiguredFeature<?, ?>) c));
        h.assertTrue(off.error().isPresent(), "1.21.1 decoded an inline replaceable list (test not sensitive)");
        ConfiguredFeature<?, ?> cf = withSwitch(ParityConfig.NATIVE_WORLDGEN_CONFIG_FIELDS, true,
            () -> ConfiguredFeature.DIRECT_CODEC.parse(ops(level), json(PATCH)).getOrThrow());
        cf.place(level, level.getChunkSource().getGenerator(), RandomSource.create(7L), h.absolutePos(floor.above()));
        boolean moss = level.getBlockState(h.absolutePos(floor)).is(Blocks.MOSS_BLOCK);
        clear(h, 0, 1, 0, 8, 6, 8);
        h.assertTrue(moss, "the listed sponge was not replaced by the patch");
        h.succeed();
    }

    // ------------------------------------------------------------------ DATA-L01 slots entry

    /**
     * DATA-L01: a {@code minecraft:slots} entry drops copies of a chest's diamond slots (slot_range container.*, filtered
     * to diamonds, limit_slots 1) and leaves the chest as it was. 1.21.1 has no such entry type.
     */
    @GameTest(template = T)
    public static void ldata_slots_loot_entry(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = new BlockPos(1, 2, 1);
        clear(h, 1, 2, 1, 1, 2, 1);
        h.setBlock(pos, Blocks.CHEST);
        ChestBlockEntity chest = (ChestBlockEntity) h.getBlockEntity(pos);
        chest.setItem(0, new ItemStack(Items.STICK, 3));
        chest.setItem(1, new ItemStack(Items.DIAMOND, 2));
        chest.setItem(2, new ItemStack(Items.DIAMOND, 1));
        LootTable table = LootTable.DIRECT_CODEC.parse(ops(level), json("{\"pools\":[{\"rolls\":1,\"entries\":[{\"type\":\"minecraft:slots\",\"slot_source\":"
            + "{\"type\":\"minecraft:limit_slots\",\"limit\":1,\"slot_source\":{\"type\":\"minecraft:filtered\",\"item_filter\":{\"items\":\"minecraft:diamond\"},"
            + "\"slot_source\":{\"type\":\"minecraft:slot_range\",\"source\":\"block_entity\",\"slots\":\"container.*\"}}}}]}]}")).getOrThrow();
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.BLOCK_ENTITY, chest)
            .create(LootContextParamSet.builder().optional(LootContextParams.BLOCK_ENTITY).build());
        List<ItemStack> drops = table.getRandomItems(params);
        int diamonds = drops.stream().filter(s -> s.is(Items.DIAMOND)).mapToInt(ItemStack::getCount).sum();
        int others = drops.stream().filter(s -> !s.is(Items.DIAMOND)).mapToInt(ItemStack::getCount).sum();
        h.assertTrue(diamonds == 2 && others == 0, "slots drops: " + drops);
        h.assertTrue(chest.getItem(1).getCount() == 2 && chest.getItem(0).getCount() == 3, "the chest's slots changed");
        // group shorthand: a list of sources
        LootTable group = LootTable.DIRECT_CODEC.parse(ops(level), json("{\"pools\":[{\"rolls\":1,\"entries\":[{\"type\":\"minecraft:slots\",\"slot_source\":"
            + "[{\"type\":\"minecraft:slot_range\",\"source\":\"block_entity\",\"slots\":\"container.0\"},"
            + "{\"type\":\"minecraft:slot_range\",\"source\":\"block_entity\",\"slots\":\"container.2\"}]}]}]}")).getOrThrow();
        List<ItemStack> groupDrops = group.getRandomItems(params);
        int total = groupDrops.stream().mapToInt(ItemStack::getCount).sum();
        h.assertTrue(total == 4, "group of slot 0 and 2: " + groupDrops);
        chest.clearContent();
        clear(h, 1, 2, 1, 1, 2, 1);
        h.succeed();
    }
}
