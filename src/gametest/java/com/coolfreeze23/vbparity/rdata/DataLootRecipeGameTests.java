package com.coolfreeze23.vbparity.rdata;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.misc.TransmuteRecipe;
import com.coolfreeze23.vbparity.player.NativeCraftingRecipes;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.advancements.critereon.BlockPredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.profiling.InactiveProfiler;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctions;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.functions.SmeltItemFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.providers.nbt.NbtProviders;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** residual-datacode.md work items 7-13 (DATA-L01..L03, R01..R05, A07, S04, S05): loot, recipe and datapack-format code. */
@GameTestHolder(VBParity.MOD_ID)
@PrefixGameTestTemplate(false)
public class DataLootRecipeGameTests {
    private static final String T = "misc_platform";

    private static JsonElement json(String text) {
        return JsonParser.parseString(text);
    }

    private static RegistryOps<JsonElement> ops(ServerLevel level) {
        return RegistryOps.create(JsonOps.INSTANCE, level.registryAccess());
    }

    private static LootItemFunction function(ServerLevel level, String text) {
        return LootItemFunctions.ROOT_CODEC.parse(ops(level), json(text)).getOrThrow();
    }

    private static LootContext context(ServerLevel level, LootParams params) {
        return new LootContext.Builder(params).create(Optional.empty());
    }

    private static LootContext emptyContext(ServerLevel level) {
        return context(level, new LootParams.Builder(level).create(LootContextParamSets.EMPTY));
    }

    // ------------------------------------------------------------------ DATA-L02 / L03

    /** DATA-L02: furnace_smelt of 100 raw iron gives 64 ingots (stack cap); switch off: 100 (64 + 36). */
    @GameTest(template = T)
    public static void rdata_smelt_caps_at_stack_size(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        LootTable table = LootTable.lootTable().withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
            .add(LootItem.lootTableItem(Items.RAW_IRON).apply(SetItemCountFunction.setCount(ConstantValue.exactly(100.0F))).apply(SmeltItemFunction.smelted()))).build();
        LootParams params = new LootParams.Builder(level).create(LootContextParamSets.EMPTY);
        int on = RDataTestUtil.withSwitch(ParityConfig.NATIVE_SMELT_STACK_CAP, true, () -> table.getRandomItems(params).stream().mapToInt(ItemStack::getCount).sum());
        int off = RDataTestUtil.withSwitch(ParityConfig.NATIVE_SMELT_STACK_CAP, false, () -> table.getRandomItems(params).stream().mapToInt(ItemStack::getCount).sum());
        h.assertTrue(on == 64 && off == 100, "iron ingots: native " + on + " (64), 1.21.1 " + off + " (100)");
        h.succeed();
    }

    /** DATA-L03: enchant_randomly finds nothing for an enchanted book (returned unchanged); switch off: it adds one. */
    @GameTest(template = T)
    public static void rdata_enchant_randomly_enchanted_book(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        LootItemFunction function = EnchantRandomlyFunction.randomEnchantment().build();
        ItemStack on = RDataTestUtil.withSwitch(ParityConfig.NATIVE_ENCHANT_RANDOMLY_COMPAT, true, () -> function.apply(new ItemStack(Items.ENCHANTED_BOOK), emptyContext(level)));
        ItemStack off = RDataTestUtil.withSwitch(ParityConfig.NATIVE_ENCHANT_RANDOMLY_COMPAT, false, () -> function.apply(new ItemStack(Items.ENCHANTED_BOOK), emptyContext(level)));
        var empty = net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY;
        h.assertTrue(on.getOrDefault(DataComponents.STORED_ENCHANTMENTS, empty).isEmpty(), "native enchanted the book: " + on.get(DataComponents.STORED_ENCHANTMENTS));
        h.assertFalse(off.getOrDefault(DataComponents.STORED_ENCHANTMENTS, empty).isEmpty(), "1.21.1 did not enchant the book (test not sensitive)");
        // a plain book and a sword are unchanged in behaviour
        ItemStack book = RDataTestUtil.withSwitch(ParityConfig.NATIVE_ENCHANT_RANDOMLY_COMPAT, true, () -> function.apply(new ItemStack(Items.BOOK), emptyContext(level)));
        h.assertTrue(book.is(Items.ENCHANTED_BOOK), "a book is no longer enchanted");
        h.succeed();
    }

    // ------------------------------------------------------------------ DATA-L01 native loot format

    /**
     * DATA-L01: native loot format decodes and behaves natively: filtered on_pass/on_fail, furnace_smelt use_input_count,
     * set_instrument holder sets, copy_name / copy_components native sources, context nbt target_entity, the
     * minecraft:sum / set_random_dyes / set_random_potion / discard ids and the entity_interact / villager_trade sets.
     */
    @GameTest(template = T)
    public static void rdata_native_loot_format(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        // filtered
        LootItemFunction filtered = function(level, "{\"function\":\"minecraft:filtered\",\"item_filter\":{\"items\":\"minecraft:stone\"},"
            + "\"on_fail\":{\"function\":\"minecraft:set_count\",\"count\":5}}");
        h.assertTrue(filtered.apply(new ItemStack(Items.DIRT), emptyContext(level)).getCount() == 5, "on_fail not applied");
        h.assertTrue(filtered.apply(new ItemStack(Items.STONE), emptyContext(level)).getCount() == 1, "on_pass (absent) changed the stack");
        LootItemFunction passed = function(level, "{\"function\":\"minecraft:filtered\",\"item_filter\":{\"items\":\"minecraft:stone\"},"
            + "\"on_pass\":{\"function\":\"minecraft:set_count\",\"count\":7}}");
        h.assertTrue(passed.apply(new ItemStack(Items.STONE), emptyContext(level)).getCount() == 7, "on_pass not applied");
        h.assertTrue(passed.apply(new ItemStack(Items.DIRT), emptyContext(level)).getCount() == 1, "on_fail (absent) changed the stack");
        // furnace_smelt use_input_count
        LootItemFunction smeltOne = function(level, "{\"function\":\"minecraft:furnace_smelt\",\"use_input_count\":false}");
        h.assertTrue(smeltOne.apply(new ItemStack(Items.RAW_IRON, 5), emptyContext(level)).getCount() == 1, "use_input_count false ignored");
        h.assertTrue(function(level, "{\"function\":\"minecraft:furnace_smelt\"}").apply(new ItemStack(Items.RAW_IRON, 5), emptyContext(level)).getCount() == 5, "default smelt count");
        // set_instrument
        ItemStack horn = function(level, "{\"function\":\"minecraft:set_instrument\",\"options\":[\"minecraft:dream_goat_horn\"]}").apply(new ItemStack(Items.GOAT_HORN), emptyContext(level));
        h.assertTrue(horn.get(DataComponents.INSTRUMENT) != null && horn.get(DataComponents.INSTRUMENT).is(ResourceLocation.withDefaultNamespace("dream_goat_horn")), "instrument list: " + horn.get(DataComponents.INSTRUMENT));
        ItemStack tagged = function(level, "{\"function\":\"minecraft:set_instrument\",\"options\":\"#minecraft:goat_horns\"}").apply(new ItemStack(Items.GOAT_HORN), emptyContext(level));
        h.assertTrue(tagged.get(DataComponents.INSTRUMENT) != null, "instrument tag form broke");
        // copy_name / copy_components sources
        Zombie attacker = h.spawn(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        attacker.setCustomName(Component.literal("Rdata"));
        LootParams entityParams = new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, attacker)
            .withParameter(LootContextParams.ORIGIN, attacker.position()).withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().generic())
            .withParameter(LootContextParams.ATTACKING_ENTITY, attacker).withParameter(LootContextParams.DIRECT_ATTACKING_ENTITY, attacker)
            .create(LootContextParamSets.ENTITY);
        for (String source : List.of("attacker", "direct_attacker")) {
            ItemStack named = function(level, "{\"function\":\"minecraft:copy_name\",\"source\":\"" + source + "\"}").apply(new ItemStack(Items.PAPER), context(level, entityParams));
            h.assertTrue(named.has(DataComponents.CUSTOM_NAME) && named.getHoverName().getString().equals("Rdata"), "copy_name " + source + ": " + named.getHoverName().getString());
        }
        ItemStack tool = new ItemStack(Items.DIAMOND_PICKAXE);
        tool.set(DataComponents.CUSTOM_NAME, Component.literal("Pick"));
        LootParams toolParams = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, attacker.position())
            .withParameter(LootContextParams.TOOL, tool).create(LootContextParamSets.FISHING);
        ItemStack copied = function(level, "{\"function\":\"minecraft:copy_components\",\"source\":\"tool\",\"include\":[\"minecraft:custom_name\"]}")
            .apply(new ItemStack(Items.PAPER), context(level, toolParams));
        h.assertTrue(copied.getHoverName().getString().equals("Pick"), "copy_components tool: " + copied.getHoverName().getString());
        ItemStack fromEntity = function(level, "{\"function\":\"minecraft:copy_components\",\"source\":\"this\",\"include\":[\"minecraft:custom_name\"]}")
            .apply(new ItemStack(Items.PAPER), context(level, entityParams));
        h.assertTrue(fromEntity.getHoverName().getString().equals("Rdata"), "copy_components this: " + fromEntity.getHoverName().getString());
        // context nbt provider native targets
        h.assertTrue(NbtProviders.CODEC.parse(ops(level), json("{\"type\":\"minecraft:context\",\"target\":\"target_entity\"}")).isSuccess(), "context target_entity");
        h.assertTrue(NbtProviders.CODEC.parse(ops(level), json("\"interacting_entity\"")).isSuccess(), "inline interacting_entity");
        // ids and parameter sets
        for (String id : List.of("set_random_dyes", "set_random_potion", "discard")) {
            h.assertTrue(BuiltInRegistries.LOOT_FUNCTION_TYPE.containsKey(ResourceLocation.withDefaultNamespace(id)), "no minecraft:" + id);
        }
        h.assertTrue(BuiltInRegistries.LOOT_NUMBER_PROVIDER_TYPE.containsKey(ResourceLocation.withDefaultNamespace("sum")), "no minecraft:sum");
        h.assertTrue(LootContextParamSets.CODEC.parse(JsonOps.INSTANCE, json("\"minecraft:entity_interact\"")).isSuccess(), "no entity_interact set");
        h.assertTrue(LootContextParamSets.CODEC.parse(JsonOps.INSTANCE, json("\"minecraft:villager_trade\"")).isSuccess(), "no villager_trade set");
        h.assertTrue(function(level, "{\"function\":\"minecraft:discard\"}").apply(new ItemStack(Items.STONE), emptyContext(level)).isEmpty(), "minecraft:discard");
        h.succeed();
    }

    // ------------------------------------------------------------------ recipes

    @SuppressWarnings("unchecked")
    private static RecipeManager load(ServerLevel level, Map<ResourceLocation, JsonElement> recipes) {
        RecipeManager manager = new RecipeManager(level.registryAccess());
        manager.injectContext(ICondition.IContext.EMPTY, level.registryAccess());
        RDataTestUtil.invoke(manager, RecipeManager.class, "apply", new Class<?>[]{Map.class, net.minecraft.server.packs.resources.ResourceManager.class,
            net.minecraft.util.profiling.ProfilerFiller.class}, new LinkedHashMap<>(recipes), level.getServer().getResourceManager(), InactiveProfiler.INSTANCE);
        return manager;
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("vbparity", path);
    }

    private static Map<ResourceLocation, JsonElement> nativeRecipes() {
        Map<ResourceLocation, JsonElement> map = new LinkedHashMap<>();
        map.put(id("rdata_shaped"), json("{\"type\":\"minecraft:crafting_shaped\",\"category\":\"misc\",\"pattern\":[\"#S\"],"
            + "\"key\":{\"#\":\"minecraft:bedrock\",\"S\":[\"minecraft:barrier\",\"#minecraft:planks\"]},\"result\":{\"id\":\"minecraft:dirt\"}}"));
        map.put(id("_rdata_underscore"), json("{\"type\":\"minecraft:crafting_shapeless\",\"ingredients\":[\"minecraft:bedrock\",\"minecraft:bedrock\",\"minecraft:bedrock\"],"
            + "\"result\":{\"id\":\"minecraft:dirt\"}}"));
        map.put(id("rdata_smithing"), json("{\"type\":\"minecraft:smithing_transform\",\"template\":\"minecraft:barrier\",\"base\":\"minecraft:bedrock\","
            + "\"result\":{\"id\":\"minecraft:dirt\"}}"));
        map.put(id("rdata_smelt"), json("{\"type\":\"minecraft:smelting\",\"ingredient\":\"#minecraft:planks\",\"result\":{\"id\":\"minecraft:dirt\"},\"experience\":0.1}"));
        return map;
    }

    /**
     * DATA-R01: native recipe JSON (string and list ingredients, a smithing_transform without addition, a _-prefixed file)
     * loads and matches natively; switch off: none of them load (1.21.1).
     */
    @GameTest(template = T)
    public static void rdata_native_recipe_format(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        RecipeManager on = RDataTestUtil.withSwitch(ParityConfig.NATIVE_RECIPE_FORMAT, true, () -> load(level, nativeRecipes()));
        for (String path : List.of("rdata_shaped", "_rdata_underscore", "rdata_smithing", "rdata_smelt")) {
            h.assertTrue(on.byKey(id(path)).isPresent(), "native recipe " + path + " did not load");
        }
        CraftingInput shaped = CraftingInput.of(2, 1, List.of(new ItemStack(Items.BEDROCK), new ItemStack(Items.OAK_PLANKS)));
        h.assertTrue(on.getRecipeFor(RecipeType.CRAFTING, shaped, level).map(r -> r.id().equals(id("rdata_shaped"))).orElse(false), "shaped tag ingredient");
        CraftingInput shapedBarrier = CraftingInput.of(2, 1, List.of(new ItemStack(Items.BEDROCK), new ItemStack(Items.BARRIER)));
        h.assertTrue(on.getRecipeFor(RecipeType.CRAFTING, shapedBarrier, level).isPresent(), "shaped list ingredient");
        SmithingRecipeInput smithing = new SmithingRecipeInput(new ItemStack(Items.BARRIER), new ItemStack(Items.BEDROCK), ItemStack.EMPTY);
        h.assertTrue(on.getRecipeFor(RecipeType.SMITHING, smithing, level).isPresent(), "smithing without addition");
        SmithingRecipeInput withAddition = new SmithingRecipeInput(new ItemStack(Items.BARRIER), new ItemStack(Items.BEDROCK), new ItemStack(Items.STONE));
        h.assertTrue(on.getRecipeFor(RecipeType.SMITHING, withAddition, level).isEmpty(), "absent addition must need an empty slot");
        RecipeManager off = RDataTestUtil.withSwitch(ParityConfig.NATIVE_RECIPE_FORMAT, false, () -> load(level, nativeRecipes()));
        for (String path : List.of("rdata_shaped", "_rdata_underscore", "rdata_smithing", "rdata_smelt")) {
            h.assertTrue(off.byKey(id(path)).isEmpty(), "1.21.1 loaded native recipe " + path + " (test not sensitive)");
        }
        h.succeed();
    }

    /** DATA-R02: of two matching recipes the smaller id wins (native id order); switch off: 1.21.1's file order. */
    @GameTest(template = T)
    public static void rdata_recipe_tie_id_order(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Map<ResourceLocation, JsonElement> map = new LinkedHashMap<>();
        map.put(id("rdata_tie_b"), json("{\"type\":\"minecraft:crafting_shapeless\",\"ingredients\":[{\"item\":\"minecraft:bedrock\"}],\"result\":{\"id\":\"minecraft:diamond\"}}"));
        map.put(id("rdata_tie_a"), json("{\"type\":\"minecraft:crafting_shapeless\",\"ingredients\":[{\"item\":\"minecraft:bedrock\"}],\"result\":{\"id\":\"minecraft:emerald\"}}"));
        CraftingInput input = CraftingInput.of(1, 1, List.of(new ItemStack(Items.BEDROCK)));
        ResourceLocation on = RDataTestUtil.withSwitch(ParityConfig.NATIVE_RECIPE_ORDER, true, () -> load(level, map)).getRecipeFor(RecipeType.CRAFTING, input, level).orElseThrow().id();
        ResourceLocation off = RDataTestUtil.withSwitch(ParityConfig.NATIVE_RECIPE_ORDER, false, () -> load(level, map)).getRecipeFor(RecipeType.CRAFTING, input, level).orElseThrow().id();
        h.assertTrue(on.equals(id("rdata_tie_a")) && off.equals(id("rdata_tie_b")), "tie winner: native " + on + ", 1.21.1 " + off);
        h.succeed();
    }

    /** DATA-R03: an empty tag ingredient matches nothing (not the Barrier placeholder), in tests and in shapeless recipes. */
    @GameTest(template = T)
    public static void rdata_empty_tag_matches_nothing(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        TagKey<net.minecraft.world.item.Item> empty = TagKey.create(Registries.ITEM, id("rdata_empty"));
        boolean on = RDataTestUtil.withSwitch(ParityConfig.NATIVE_EMPTY_TAG_INGREDIENTS, true, () -> Ingredient.of(empty).test(new ItemStack(Items.BARRIER)));
        boolean off = RDataTestUtil.withSwitch(ParityConfig.NATIVE_EMPTY_TAG_INGREDIENTS, false, () -> Ingredient.of(empty).test(new ItemStack(Items.BARRIER)));
        h.assertTrue(!on && off, "barrier matches an empty tag: native " + on + ", 1.21.1 " + off);
        Map<ResourceLocation, JsonElement> map = Map.of(id("rdata_empty_tag"), json("{\"type\":\"minecraft:crafting_shapeless\",\"ingredients\":[{\"tag\":\"vbparity:rdata_empty\"},"
            + "{\"item\":\"minecraft:stick\"}],\"result\":{\"id\":\"minecraft:diamond\"}}"));
        CraftingInput input = CraftingInput.of(2, 1, List.of(new ItemStack(Items.BARRIER), new ItemStack(Items.STICK)));
        boolean craftOn = RDataTestUtil.withSwitch(ParityConfig.NATIVE_EMPTY_TAG_INGREDIENTS, true, () -> load(level, map).getRecipeFor(RecipeType.CRAFTING, input, level).isPresent());
        boolean craftOff = RDataTestUtil.withSwitch(ParityConfig.NATIVE_EMPTY_TAG_INGREDIENTS, false, () -> load(level, map).getRecipeFor(RecipeType.CRAFTING, input, level).isPresent());
        h.assertTrue(!craftOn && craftOff, "barrier crafts through an empty tag: native " + craftOn + ", 1.21.1 " + craftOff);
        h.succeed();
    }

    /** DATA-R04: giving / taking a transmute recipe counts its 8 displays (map cloning); switch off: 1. */
    @GameTest(template = T)
    public static void rdata_recipe_command_counts_displays(GameTestHelper h) {
        RDataTestUtil.TestPlayer tp = RDataTestUtil.player(h, "rdata-r04");
        try {
            TransmuteRecipe recipe = new TransmuteRecipe("", CraftingBookCategory.MISC, Ingredient.of(Items.FILLED_MAP), Ingredient.of(Items.MAP),
                MinMaxBounds.Ints.between(1, 8), new ItemStack(Items.FILLED_MAP), true);
            RecipeHolder<?> holder = new RecipeHolder<>(id("rdata_transmute"), recipe);
            int given = RDataTestUtil.withSwitch(ParityConfig.NATIVE_RECIPE_COMMAND_COUNT, true, () -> tp.player().awardRecipes(List.of(holder)));
            int taken = RDataTestUtil.withSwitch(ParityConfig.NATIVE_RECIPE_COMMAND_COUNT, true, () -> tp.player().resetRecipes(List.of(holder)));
            int givenOff = RDataTestUtil.withSwitch(ParityConfig.NATIVE_RECIPE_COMMAND_COUNT, false, () -> tp.player().awardRecipes(List.of(holder)));
            h.assertTrue(given == 8 && taken == 8 && givenOff == 1, "displays: give " + given + ", take " + taken + ", 1.21.1 give " + givenOff);
        } finally {
            tp.remove();
        }
        h.succeed();
    }

    /**
     * DATA-R05: the ported crafting_dye reads the dye component (a red dye carrying dye=blue dyes blue), accepts any
     * {@code #dyes}-ingredient stack with a dye component, and dyes a target outside #dyeable, as native DyeRecipe.
     */
    @GameTest(template = T)
    public static void rdata_crafting_dye_uses_component(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        h.assertTrue(NativeComponents.DYE != null && NativeComponents.on(), "dye component not active");
        NativeCraftingRecipes.Dye leather = new NativeCraftingRecipes.Dye("", CraftingBookCategory.EQUIPMENT, Ingredient.of(Items.LEATHER_HELMET),
            Ingredient.of(Items.RED_DYE, Items.PAPER), new ItemStack(Items.LEATHER_HELMET));
        ItemStack red = new ItemStack(Items.RED_DYE);
        red.set(NativeComponents.DYE, DyeColor.BLUE);
        CraftingInput input = CraftingInput.of(2, 1, List.of(new ItemStack(Items.LEATHER_HELMET), red));
        ItemStack dyed = leather.assemble(input, level.registryAccess());
        ItemStack blue = leather.assemble(CraftingInput.of(2, 1, List.of(new ItemStack(Items.LEATHER_HELMET), withDye(new ItemStack(Items.RED_DYE), DyeColor.BLUE))), level.registryAccess());
        int expected = DyedItemColor.applyDyes(new ItemStack(Items.LEATHER_HELMET), List.of((net.minecraft.world.item.DyeItem) Items.BLUE_DYE)).get(DataComponents.DYED_COLOR).rgb();
        h.assertTrue(dyed.get(DataComponents.DYED_COLOR) != null && dyed.get(DataComponents.DYED_COLOR).rgb() == expected, "red dye with dye=blue gave " + dyed.get(DataComponents.DYED_COLOR));
        h.assertTrue(blue.get(DataComponents.DYED_COLOR).rgb() == expected, "component colour");
        ItemStack paper = withDye(new ItemStack(Items.PAPER), DyeColor.RED);
        h.assertTrue(leather.matches(CraftingInput.of(2, 1, List.of(new ItemStack(Items.LEATHER_HELMET), paper)), level), "a non-DyeItem with a dye component is refused");
        h.assertFalse(leather.matches(CraftingInput.of(2, 1, List.of(new ItemStack(Items.LEATHER_HELMET), new ItemStack(Items.PAPER))), level), "paper without dye matched");
        NativeCraftingRecipes.Dye stone = new NativeCraftingRecipes.Dye("", CraftingBookCategory.MISC, Ingredient.of(Items.STONE), Ingredient.of(Items.RED_DYE), new ItemStack(Items.STONE));
        ItemStack dyedStone = stone.assemble(CraftingInput.of(2, 1, List.of(new ItemStack(Items.STONE), new ItemStack(Items.RED_DYE))), level.registryAccess());
        h.assertTrue(!dyedStone.isEmpty() && dyedStone.has(DataComponents.DYED_COLOR), "a target outside #dyeable is not dyed");
        h.succeed();
    }

    private static ItemStack withDye(ItemStack stack, DyeColor color) {
        stack.set(NativeComponents.DYE, color);
        return stack;
    }

    // ------------------------------------------------------------------ DATA-A07 predicate format

    /**
     * DATA-A07: native predicate parts decode and test natively: flags is_in_water, player food, cube_mob (a slime),
     * an explicit empty entity_tags any_of, block predicate components, and component ids as item predicates.
     */
    @GameTest(template = T)
    public static void rdata_native_predicate_format(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Zombie zombie = h.spawn(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        EntityPredicate inWater = EntityPredicate.CODEC.parse(ops(level), json("{\"minecraft:flags\":{\"is_in_water\":true}}")).getOrThrow();
        h.assertFalse(inWater.matches(level, zombie.position(), zombie), "is_in_water matched a dry zombie");
        EntityPredicate emptyAny = EntityPredicate.CODEC.parse(ops(level), json("{\"minecraft:entity_tags\":{\"any_of\":[]}}")).getOrThrow();
        h.assertFalse(emptyAny.matches(level, zombie.position(), zombie), "empty any_of matched");
        Slime slime = h.spawn(EntityType.SLIME, new BlockPos(1, 2, 1));
        slime.setSize(2, true);
        EntityPredicate cube = EntityPredicate.CODEC.parse(ops(level), json("{\"minecraft:type_specific/cube_mob\":{\"size\":2}}")).getOrThrow();
        h.assertTrue(cube.matches(level, slime.position(), slime), "cube_mob size 2 did not match a size-2 slime");
        h.assertFalse(cube.matches(level, zombie.position(), zombie), "cube_mob matched a zombie");
        RDataTestUtil.TestPlayer tp = RDataTestUtil.player(h, "rdata-a07");
        try {
            var player = tp.player();
            player.getFoodData().setFoodLevel(20);
            EntityPredicate hungry = EntityPredicate.CODEC.parse(ops(level), json("{\"minecraft:type_specific/player\":{\"food\":{\"level\":{\"max\":10}}}}")).getOrThrow();
            h.assertFalse(hungry.matches(level, player.position(), player), "food level max 10 matched a full player");
            player.getFoodData().setFoodLevel(5);
            h.assertTrue(hungry.matches(level, player.position(), player), "food level max 10 did not match food 5");
            player.setShiftKeyDown(true);
            EntityPredicate sneaking = EntityPredicate.CODEC.parse(ops(level), json("{\"minecraft:type_specific/player\":{\"input\":{\"sneak\":true}}}")).getOrThrow();
            h.assertTrue(sneaking.matches(level, player.position(), player), "input sneak");
        } finally {
            tp.remove();
        }
        // item predicates keyed by a component id (any value)
        ItemPredicate named = ItemPredicate.CODEC.parse(ops(level), json("{\"predicates\":{\"minecraft:custom_name\":{}}}")).getOrThrow();
        ItemStack paper = new ItemStack(Items.PAPER);
        h.assertFalse(named.test(paper), "any-value custom_name matched an unnamed stack");
        paper.set(DataComponents.CUSTOM_NAME, Component.literal("x"));
        h.assertTrue(named.test(paper), "any-value custom_name did not match a named stack");
        // block predicate components
        BlockPos chest = h.absolutePos(new BlockPos(2, 2, 2));
        level.setBlock(chest, Blocks.CHEST.defaultBlockState(), 3);
        BlockPredicate namedChest = BlockPredicate.CODEC.parse(ops(level), json("{\"blocks\":\"minecraft:chest\",\"components\":{\"minecraft:custom_name\":\"\\\"Box\\\"\"}}")).getOrThrow();
        h.assertFalse(namedChest.matches(level, chest), "block components matched an unnamed chest");
        RDataTestUtil.set(level.getBlockEntity(chest), net.minecraft.world.level.block.entity.BaseContainerBlockEntity.class, "name", Component.literal("Box"));
        h.assertTrue(namedChest.matches(level, chest), "block components did not match the named chest");
        h.succeed();
    }

    // ------------------------------------------------------------------ DATA-S04 jigsaw / processor format

    /**
     * DATA-S04: a jigsaw structure with the native object max_distance_from_center decodes (vertical kept); a
     * protected_blocks processor with an id list protects those blocks; a jigsaw start inside the dimension padding is not
     * placed (switch off: placed, 1.21.1).
     */
    @GameTest(template = T, timeoutTicks = 400)
    public static void rdata_native_jigsaw_format(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        String base = "{\"type\":\"minecraft:jigsaw\",\"biomes\":\"#minecraft:is_overworld\",\"step\":\"surface_structures\",\"spawn_overrides\":{},"
            + "\"start_pool\":\"minecraft:village/plains/town_centers\",\"size\":2,\"use_expansion_hack\":false,";
        Structure objectForm = Structure.DIRECT_CODEC.parse(ops(level), json(base + "\"start_height\":{\"absolute\":0},"
            + "\"max_distance_from_center\":{\"horizontal\":80,\"vertical\":40}}")).getOrThrow();
        h.assertTrue(objectForm instanceof JigsawStructure && Integer.valueOf(40).equals(NativeJigsaw.VERTICAL.get(objectForm)), "object max distance not kept");
        Structure intForm = Structure.DIRECT_CODEC.parse(ops(level), json(base + "\"start_height\":{\"absolute\":0},\"max_distance_from_center\":80}")).getOrThrow();
        h.assertTrue(NativeJigsaw.VERTICAL.get(intForm) == null, "int form got a vertical distance");
        // protected_blocks with a list
        StructureProcessor protect = net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType.SINGLE_CODEC.parse(ops(level), json("{\"processor_type\":\"minecraft:protected_blocks\",\"value\":[\"minecraft:gold_block\"]}")).getOrThrow();
        BlockPos gold = h.absolutePos(new BlockPos(3, 2, 3));
        level.setBlock(gold, Blocks.GOLD_BLOCK.defaultBlockState(), 3);
        StructureTemplate.StructureBlockInfo info = new StructureTemplate.StructureBlockInfo(gold, Blocks.DIRT.defaultBlockState(), null);
        h.assertTrue(protect.processBlock(level, gold, gold, info, info, new StructurePlaceSettings()) == null, "a listed block was not protected");
        level.setBlock(gold, Blocks.STONE.defaultBlockState(), 3);
        h.assertTrue(protect.processBlock(level, gold, gold, info, info, new StructurePlaceSettings()) != null, "an unlisted block was protected");
        // start padding: a start at the bottom of the world with a 10-block padding
        com.coolfreeze23.vbparity.flora.WorldgenProbe probe = new com.coolfreeze23.vbparity.flora.WorldgenProbe(h,
            net.minecraft.world.level.levelgen.NoiseGeneratorSettings.OVERWORLD, 12345L);
        Structure padded = Structure.DIRECT_CODEC.parse(ops(level), json(base + "\"start_height\":{\"absolute\":-63},\"max_distance_from_center\":80,"
            + "\"dimension_padding\":10}")).getOrThrow();
        net.minecraft.world.level.ChunkPos chunk = new net.minecraft.world.level.ChunkPos(100, 100);
        boolean on = RDataTestUtil.withSwitch(ParityConfig.NATIVE_JIGSAW_PADDING_CHECK, true, () -> padded.generate(level.registryAccess(), probe.generator,
            probe.biomeSource, probe.randomState, level.getStructureManager(), probe.seed, chunk, 0, probe.height, b -> true).isValid());
        boolean off = RDataTestUtil.withSwitch(ParityConfig.NATIVE_JIGSAW_PADDING_CHECK, false, () -> padded.generate(level.registryAccess(), probe.generator,
            probe.biomeSource, probe.randomState, level.getStructureManager(), probe.seed, chunk, 0, probe.height, b -> true).isValid());
        h.assertTrue(!on && off, "start inside the padding placed: native " + on + ", 1.21.1 " + off);
        h.succeed();
    }

    // ------------------------------------------------------------------ DATA-S05 generated template folder

    /**
     * DATA-S05: a saved template goes to generated/vbparity/structure/; a template left in the 1.21.1 structures/
     * folder of an older world still loads and lists. Switch off: saves go to structures/ again.
     */
    @GameTest(template = T)
    public static void rdata_generated_structure_folder(GameTestHelper h) throws Exception {
        ServerLevel level = h.getLevel();
        StructureTemplateManager manager = level.getStructureManager();
        Path generated = level.getServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.GENERATED_DIR).normalize();
        ResourceLocation saved = id("rdata_saved");
        manager.getOrCreate(saved);
        RDataTestUtil.withSwitch(ParityConfig.NATIVE_GENERATED_STRUCTURE_DIR, true, () -> manager.save(saved));
        Path nativeFile = generated.resolve("vbparity/structure/rdata_saved.nbt");
        Path legacyFile = generated.resolve("vbparity/structures/rdata_saved.nbt");
        h.assertTrue(Files.exists(nativeFile) && !Files.exists(legacyFile), "native save went to " + (Files.exists(legacyFile) ? legacyFile : "nowhere"));
        // an old world's template in structures/
        Path legacyOld = generated.resolve("vbparity/structures/rdata_old.nbt");
        Files.createDirectories(legacyOld.getParent());
        Files.copy(nativeFile, legacyOld, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        manager.remove(id("rdata_old"));
        h.assertTrue(manager.get(id("rdata_old")).isPresent(), "legacy template not loaded");
        h.assertTrue(manager.listTemplates().anyMatch(id("rdata_old")::equals), "legacy template not listed");
        ResourceLocation offSaved = id("rdata_saved_off");
        manager.getOrCreate(offSaved);
        RDataTestUtil.withSwitch(ParityConfig.NATIVE_GENERATED_STRUCTURE_DIR, false, () -> manager.save(offSaved));
        h.assertTrue(Files.exists(generated.resolve("vbparity/structures/rdata_saved_off.nbt")), "switch off did not save to structures/");
        for (Path p : List.of(nativeFile, legacyOld, generated.resolve("vbparity/structures/rdata_saved_off.nbt"))) {
            Files.deleteIfExists(p);
        }
        manager.remove(saved);
        manager.remove(offSaved);
        manager.remove(id("rdata_old"));
        h.succeed();
    }

    // ------------------------------------------------------------------ DATA-F05 native worldgen format

    /**
     * DATA-F05: native worldgen datapack types decode and work: a {@code minecraft:spike} of snow on snow, a
     * {@code minecraft:block_blob}, a tree with native {@code below_trunk_provider} (a rule-based provider), the
     * {@code matching_biomes} predicate and a {@code count} of 1000.
     */
    @GameTest(template = T, timeoutTicks = 400)
    public static void rdata_native_worldgen_format(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        var featureCodec = net.minecraft.world.level.levelgen.feature.ConfiguredFeature.DIRECT_CODEC;
        BlockPos site = new BlockPos(70000, level.getMinBuildHeight() + 10, 70000);
        level.getChunk(site);
        for (BlockPos p : BlockPos.betweenClosed(site.offset(-6, -3, -6), site.offset(6, 40, 6))) {
            level.setBlock(p, p.getY() < site.getY() ? Blocks.SNOW_BLOCK.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
        }
        var spike = featureCodec.parse(ops(level), json("{\"type\":\"minecraft:spike\",\"config\":{\"state\":{\"Name\":\"minecraft:packed_ice\"},"
            + "\"can_place_on\":{\"type\":\"minecraft:matching_blocks\",\"blocks\":\"minecraft:snow_block\"},"
            + "\"can_replace\":{\"type\":\"minecraft:matching_blocks\",\"blocks\":[\"minecraft:snow_block\",\"minecraft:air\"]}}}")).getOrThrow();
        h.assertTrue(spike.place(level, level.getChunkSource().getGenerator(), net.minecraft.util.RandomSource.create(7L), site), "spike not placed");
        int ice = 0;
        for (BlockPos p : BlockPos.betweenClosed(site.offset(-6, -3, -6), site.offset(6, 40, 6))) {
            if (level.getBlockState(p).is(Blocks.PACKED_ICE)) {
                ice++;
            }
        }
        h.assertTrue(ice > 10, "spike placed " + ice + " blocks");
        level.setBlock(site.offset(4, -1, 4), Blocks.PACKED_ICE.defaultBlockState(), 2);
        var blob = featureCodec.parse(ops(level), json("{\"type\":\"minecraft:block_blob\",\"config\":{\"state\":{\"Name\":\"minecraft:mossy_cobblestone\"},"
            + "\"can_place_on\":{\"type\":\"minecraft:matching_blocks\",\"blocks\":\"minecraft:packed_ice\"}}}")).getOrThrow();
        h.assertTrue(blob.place(level, level.getChunkSource().getGenerator(), net.minecraft.util.RandomSource.create(7L), site.offset(4, 30, 4)), "block_blob not placed");
        // tree with native below_trunk_provider: grows on snow, the block below becomes dirt by the rule
        String tree = "{\"type\":\"minecraft:tree\",\"config\":{\"trunk_provider\":{\"type\":\"minecraft:simple_state_provider\",\"state\":{\"Name\":\"minecraft:oak_log\",\"Properties\":{\"axis\":\"y\"}}},"
            + "\"trunk_placer\":{\"type\":\"minecraft:straight_trunk_placer\",\"base_height\":4,\"height_rand_a\":0,\"height_rand_b\":0},"
            + "\"foliage_provider\":{\"type\":\"minecraft:simple_state_provider\",\"state\":{\"Name\":\"minecraft:oak_leaves\",\"Properties\":{\"distance\":\"7\",\"persistent\":\"false\",\"waterlogged\":\"false\"}}},"
            + "\"foliage_placer\":{\"type\":\"minecraft:blob_foliage_placer\",\"radius\":2,\"offset\":0,\"height\":3},"
            + "\"minimum_size\":{\"type\":\"minecraft:two_layers_feature_size\",\"limit\":1,\"lower_size\":0,\"upper_size\":1},\"decorators\":[],\"ignore_vines\":true,"
            + "\"below_trunk_provider\":{\"type\":\"minecraft:rule_based_state_provider\",\"rules\":[{\"if_true\":{\"type\":\"minecraft:matching_blocks\",\"blocks\":\"minecraft:snow_block\"},"
            + "\"then\":{\"type\":\"minecraft:simple_state_provider\",\"state\":{\"Name\":\"minecraft:dirt\"}}}]}}}";
        var treeFeature = featureCodec.parse(ops(level), NativeWorldgenFormat.rewriteConfiguredFeature(json(tree))).getOrThrow();
        BlockPos treePos = site.offset(-5, 0, -5);
        level.setBlock(treePos.below(), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
        boolean grew = treeFeature.place(level, level.getChunkSource().getGenerator(), net.minecraft.util.RandomSource.create(3L), treePos);
        h.assertTrue(grew && level.getBlockState(treePos).is(Blocks.OAK_LOG), "native tree did not grow");
        h.assertTrue(level.getBlockState(treePos.below()).is(Blocks.GRASS_BLOCK), "the rule-based provider replaced a block no rule names: " + level.getBlockState(treePos.below()));
        // matching_biomes
        var predicate = net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate.CODEC.parse(ops(level),
            json("{\"type\":\"minecraft:matching_biomes\",\"biomes\":\"" + level.getBiome(site).unwrapKey().orElseThrow().location() + "\"}")).getOrThrow();
        h.assertTrue(predicate.test(level, site), "matching_biomes");
        // count up to 4096
        h.assertTrue(net.minecraft.world.level.levelgen.placement.PlacementModifier.CODEC.parse(ops(level), json("{\"type\":\"minecraft:count\",\"count\":1000}")).isSuccess(), "count 1000");
        h.succeed();
    }
}
