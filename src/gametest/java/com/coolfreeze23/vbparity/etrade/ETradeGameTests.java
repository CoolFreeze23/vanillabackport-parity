package com.coolfreeze23.vbparity.etrade;

import com.blackgear.vanillabackport.common.level.entities.mob.monster.sulfur_cube.SulfurCube;
import com.blackgear.vanillabackport.common.registries.blocks.ModBlocks;
import com.blackgear.vanillabackport.common.registries.entities.ModEntityTypes;
import com.coolfreeze23.vbparity.etrade.golden.AgeLock;
import com.coolfreeze23.vbparity.etrade.golden.GoldenDandelion;
import com.coolfreeze23.vbparity.etrade.trade.NativeTradeSet;
import com.coolfreeze23.vbparity.etrade.trade.NativeVillagerTrade;
import com.coolfreeze23.vbparity.etrade.trade.NativeWanderingTrades;
import com.coolfreeze23.vbparity.etrade.trade.TradeFunctions;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Panda;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.animal.frog.Tadpole;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.animal.horse.SkeletonHorse;
import net.minecraft.world.entity.animal.horse.TraderLlama;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.SuspiciousStewEffects;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.RandomSequence;
import net.neoforged.neoforge.common.BasicItemListing;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * GameTests for the native wandering trader offers (AI-VAR-D1 / ED-1), wolf food (AI-VAR-D3), the golden dandelion
 * and age lock (AI-SLF-D3 / AI-VAR-D2) and the composter roll (ED-3). Tests that switch a config value off do all their
 * work in one call and switch it back, so no other test sees the change.
 */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class ETradeGameTests {
    private static final String T = "misc_platform";

    // Native 26.2 tags/villager_trade/wandering_trader/*.json with the 26.3-pre-1 Wilderness Bound entries.
    static final List<String> NATIVE_BUYING = List.of(
        "water_bottle_emerald", "water_bucket_emerald", "milk_bucket_emerald", "fermented_spider_eye_emerald",
        "baked_potato_emerald", "hay_block_emerald");
    static final List<String> NATIVE_UNCOMMON = List.of(
        "emerald_packed_ice", "emerald_blue_ice", "emerald_gunpowder", "emerald_podzol", "emerald_acacia_log",
        "emerald_birch_log", "emerald_dark_oak_log", "emerald_jungle_log", "emerald_oak_log", "emerald_spruce_log",
        "emerald_cherry_log", "emerald_mangrove_log", "emerald_pale_oak_log", "emerald_poplar_log",
        "emerald_enchanted_iron_pickaxe", "emerald_long_invisibility_potion");
    static final List<String> NATIVE_COMMON = List.of(
        "emerald_white_dye", "emerald_orange_dye", "emerald_magenta_dye", "emerald_light_blue_dye", "emerald_yellow_dye",
        "emerald_lime_dye", "emerald_pink_dye", "emerald_gray_dye", "emerald_light_gray_dye", "emerald_cyan_dye",
        "emerald_purple_dye", "emerald_blue_dye", "emerald_brown_dye", "emerald_green_dye", "emerald_red_dye",
        "emerald_black_dye", "emerald_fish_bucket", "emerald_pufferfish_bucket", "emerald_sea_pickle", "emerald_slime_ball",
        "emerald_glowstone", "emerald_nautilus_shell", "emerald_fern", "emerald_sugar_cane", "emerald_pumpkin", "emerald_kelp",
        "emerald_cactus", "emerald_dandelion", "emerald_poppy", "emerald_blue_orchid", "emerald_allium", "emerald_azure_bluet",
        "emerald_red_tulip", "emerald_orange_tulip", "emerald_white_tulip", "emerald_pink_tulip", "emerald_oxeye_daisy",
        "emerald_cornflower", "emerald_lily_of_the_valley", "emerald_open_eyeblossom", "emerald_wheat_seeds",
        "emerald_beetroot_seeds", "emerald_pumpkin_seeds", "emerald_melon_seeds", "emerald_acacia_sapling",
        "emerald_birch_sapling", "emerald_dark_oak_sapling", "emerald_jungle_sapling", "emerald_oak_sapling",
        "emerald_spruce_sapling", "emerald_cherry_sapling", "emerald_pale_oak_sapling", "emerald_mangrove_propagule",
        "emerald_poplar_sapling", "emerald_brain_coral_block", "emerald_bubble_coral_block", "emerald_fire_coral_block",
        "emerald_horn_coral_block", "emerald_tube_coral_block", "emerald_vine", "emerald_pale_hanging_moss",
        "emerald_brown_mushroom", "emerald_red_mushroom", "emerald_lily_pad", "emerald_small_dripleaf", "emerald_sand",
        "emerald_red_sand", "emerald_pointed_dripstone", "emerald_sulfur_spike", "emerald_rooted_dirt", "emerald_moss_block",
        "emerald_pale_moss_block", "emerald_wildflowers", "emerald_dry_tall_grass", "emerald_firefly_bush",
        "emerald_golden_dandelion", "emerald_name_tag", "emerald_shelf_mushroom");

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static void withSwitch(ModConfigSpec.BooleanValue value, boolean on, Runnable body) {
        boolean old = value.get();
        value.set(on);
        try {
            body.run();
        } finally {
            value.set(old);
        }
    }

    // ------------------------------------------------------------------------------------------------ trades

    private static Registry<NativeVillagerTrade> trades(ServerLevel level) {
        return level.registryAccess().registryOrThrow(ETradeRegistry.VILLAGER_TRADE);
    }

    private static NativeVillagerTrade trade(ServerLevel level, String name) {
        NativeVillagerTrade t = trades(level).get(ResourceLocation.withDefaultNamespace("wandering_trader/" + name));
        check(t != null, "no trade wandering_trader/" + name);
        return t;
    }

    private static LootContext context(ServerLevel level, WanderingTrader trader, RandomSource random) {
        return new LootContext.Builder(new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, trader.position())
                .withParameter(LootContextParams.THIS_ENTITY, trader)
                .withParameter(TradeFunctions.ADDITIONAL_COST_COMPONENT_ALLOWED, Unit.INSTANCE)
                .create(TradeFunctions.VILLAGER_TRADE))
            .withOptionalRandomSource(random).create(Optional.empty());
    }

    static String describe(MerchantOffer o) {
        return o.getBaseCostA() + "/" + o.getCostB() + " -> " + o.getResult() + " " + o.getResult().getComponentsPatch()
            + " uses " + o.getMaxUses() + " xp " + o.getXp() + " mult " + o.getPriceMultiplier();
    }

    private static List<String> ids(HolderSet<NativeVillagerTrade> set) {
        List<String> out = new ArrayList<>();
        for (Holder<NativeVillagerTrade> h : set) {
            out.add(h.unwrapKey().orElseThrow().location().getPath().substring("wandering_trader/".length()));
        }
        return out;
    }

    private static NativeTradeSet set(ServerLevel level, ResourceKey<NativeTradeSet> key) {
        return NativeWanderingTrades.tradeSet(level, key).orElseThrow(() -> new GameTestAssertException("missing trade set " + key));
    }

    /** The trade tags hold exactly the native entries, in native order (26.2 + the 26.3 Wilderness Bound ones). */
    @GameTest(template = T)
    public static void etrade_trade_tags_native_order(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        check(ids(set(level, NativeWanderingTrades.BUYING).trades()).equals(NATIVE_BUYING), "buying tag: " + ids(set(level, NativeWanderingTrades.BUYING).trades()));
        check(ids(set(level, NativeWanderingTrades.UNCOMMON).trades()).equals(NATIVE_UNCOMMON), "uncommon tag: " + ids(set(level, NativeWanderingTrades.UNCOMMON).trades()));
        check(ids(set(level, NativeWanderingTrades.COMMON).trades()).equals(NATIVE_COMMON), "common tag: " + ids(set(level, NativeWanderingTrades.COMMON).trades()));
        check(!set(level, NativeWanderingTrades.COMMON).allowDuplicates(), "common set allows duplicates");
        check(set(level, NativeWanderingTrades.BUYING).randomSequence().equals(Optional.of(ResourceLocation.withDefaultNamespace("trade_set/wandering_trader/buying"))),
            "buying random sequence");
        // No other mod adds listings in this test run, so VB's, the add-on's and vanilla's listings are all recognised.
        check(NativeWanderingTrades.extraCommon().isEmpty() && NativeWanderingTrades.extraUncommon().isEmpty(),
            "event listings counted as foreign: " + NativeWanderingTrades.extraCommon().size() + "/" + NativeWanderingTrades.extraUncommon().size());
        helper.succeed();
    }

    /** Prices, counts, uses, xp and multipliers from the native trade files. */
    @GameTest(template = T)
    public static void etrade_trade_values_native(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        WanderingTrader trader = EntityType.WANDERING_TRADER.create(level);
        LootContext ctx = context(level, trader, RandomSource.create(1));
        expect(trade(level, "water_bottle_emerald").getOffer(ctx), Items.POTION, 1, Items.EMERALD, 1, 2, 0.05F);
        MerchantOffer water = trade(level, "water_bottle_emerald").getOffer(ctx);
        check(water.getItemCostA().test(PotionContents.createItemStack(Items.POTION, Potions.WATER)), "water bottle wants a water potion");
        check(!water.getItemCostA().test(PotionContents.createItemStack(Items.POTION, Potions.AWKWARD)), "water bottle accepts any potion");
        expect(trade(level, "hay_block_emerald").getOffer(ctx), Items.HAY_BLOCK, 1, Items.EMERALD, 1, 2, 0.05F);
        expect(trade(level, "emerald_golden_dandelion").getOffer(ctx), Items.EMERALD, 2, GoldenDandelion.item(), 1, 12, 0.05F);
        expect(trade(level, "emerald_pale_oak_log").getOffer(ctx), Items.EMERALD, 1, ModBlocks.PALE_OAK_LOG.get().asItem(), 8, 4, 0.05F);
        expect(trade(level, "emerald_poplar_log").getOffer(ctx), Items.EMERALD, 1, ModBlocks.POPLAR_LOG.get().asItem(), 8, 4, 0.05F);
        expect(trade(level, "emerald_poplar_sapling").getOffer(ctx), Items.EMERALD, 5, ModBlocks.POPLAR_SAPLING.get().asItem(), 1, 8, 0.05F);
        expect(trade(level, "emerald_shelf_mushroom").getOffer(ctx), Items.EMERALD, 1, ModBlocks.SHELF_MUSHROOM.get().asItem(), 3, 12, 0.05F);
        expect(trade(level, "emerald_open_eyeblossom").getOffer(ctx), Items.EMERALD, 1, ModBlocks.OPEN_EYEBLOSSOM.get().asItem(), 1, 7, 0.05F);
        expect(trade(level, "emerald_fish_bucket").getOffer(ctx), Items.EMERALD, 3, Items.TROPICAL_FISH_BUCKET, 1, 4, 0.05F);
        expect(trade(level, "emerald_name_tag").getOffer(ctx), Items.EMERALD, 1, Items.NAME_TAG, 1, 5, 0.05F);
        MerchantOffer potion = trade(level, "emerald_long_invisibility_potion").getOffer(ctx);
        expect(potion, Items.EMERALD, 5, Items.POTION, 1, 1, 0.05F);
        check(potion.getResult().get(DataComponents.POTION_CONTENTS).is(Potions.LONG_INVISIBILITY), "long invisibility potion");
        // Enchanted pickaxe: 1 + the enchanting levels (5-19) emeralds, discarded when no enchantment applies.
        int seen = 0;
        for (int seed = 0; seed < 40; seed++) {
            RandomSource sim = RandomSource.create(seed);
            int levels = 5 + sim.nextInt(15);
            MerchantOffer pick = trade(level, "emerald_enchanted_iron_pickaxe").getOffer(context(level, trader, RandomSource.create(seed)));
            if (pick != null) {
                seen++;
                check(pick.getResult().isEnchanted(), "pickaxe offer without enchantments");
                check(pick.getBaseCostA().getCount() == 1 + levels, "pickaxe price " + pick.getBaseCostA().getCount() + " for " + levels + " levels");
                check(pick.getMaxUses() == 1 && pick.getXp() == 1 && pick.getPriceMultiplier() == 0.2F, "pickaxe uses/xp/mult " + describe(pick));
                check(!pick.getResult().has(ETradeRegistry.ADDITIONAL_TRADE_COST), "additional trade cost left on the pickaxe");
            }
        }
        check(seen > 30, "pickaxe offers: " + seen);
        helper.succeed();
    }

    private static void expect(MerchantOffer offer, Item costItem, int cost, Item result, int count, int uses, float mult) {
        check(offer != null, "no offer for " + result);
        boolean ok = offer.getBaseCostA().is(costItem) && offer.getBaseCostA().getCount() == cost && offer.getCostB().isEmpty()
            && offer.getResult().is(result) && offer.getResult().getCount() == count && offer.getMaxUses() == uses && offer.getXp() == 1
            && offer.getPriceMultiplier() == mult && offer.getUses() == 0 && offer.getDemand() == 0;
        check(ok, "offer " + describe(offer) + " is not " + cost + " " + costItem + " -> " + count + " " + result + " x" + uses + " mult " + mult);
    }

    /** Draws as native: buying, uncommon, common from fresh named sequences, without duplicates. */
    private static List<String> simulate(ServerLevel level, WanderingTrader trader, List<VillagerTrades.ItemListing> extraCommon) {
        List<String> out = new ArrayList<>();
        String[] sets = {"buying", "uncommon", "common"};
        List<List<String>> pools = List.of(NATIVE_BUYING, NATIVE_UNCOMMON, NATIVE_COMMON);
        int[] amounts = {2, 2, 5};
        for (int s = 0; s < 3; s++) {
            RandomSource random = new RandomSequence(level.getServer().overworld().getSeed(),
                ResourceLocation.withDefaultNamespace("trade_set/wandering_trader/" + sets[s])).random();
            LootContext ctx = context(level, trader, random);
            List<Object> pool = new ArrayList<>(pools.get(s));
            if (s == 2) {
                pool.addAll(extraCommon);
            }
            int found = 0;
            while (found < amounts[s] && !pool.isEmpty()) {
                Object entry = pool.remove(random.nextInt(pool.size()));
                MerchantOffer offer = entry instanceof String name ? trade(level, name).getOffer(ctx)
                    : ((VillagerTrades.ItemListing) entry).getOffer(trader, random);
                if (offer != null) {
                    out.add(describe(offer));
                    found++;
                }
            }
        }
        return out;
    }

    private static void resetSequences(ServerLevel level) {
        for (String s : new String[] {"buying", "uncommon", "common"}) {
            level.getServer().overworld().getRandomSequences().reset(ResourceLocation.withDefaultNamespace("trade_set/wandering_trader/" + s));
        }
    }

    private static List<String> offers(WanderingTrader trader) {
        List<String> out = new ArrayList<>();
        for (MerchantOffer o : trader.getOffers()) {
            out.add(describe(o));
        }
        return out;
    }

    /** A trader's offers equal native's: 2 + 2 + 5 from the per-world sequences, in that order; the next trader continues them. */
    @GameTest(template = T)
    public static void etrade_trader_offers_from_world_sequences(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        resetSequences(level);
        WanderingTrader first = EntityType.WANDERING_TRADER.create(level);
        first.moveTo(helper.absoluteVec(new Vec3(4.5, 2, 4.5)));
        List<String> expected = simulate(level, first, List.of());
        List<String> actual = offers(first);
        check(actual.size() == 9, "trader has " + actual.size() + " offers, native has 9: " + actual);
        check(actual.equals(expected), "offers differ from native:\n  " + actual + "\nnative:\n  " + expected);
        // A second trader continues the same sequences (they are per world, not per trader).
        WanderingTrader second = EntityType.WANDERING_TRADER.create(level);
        List<String> again = offers(second);
        check(again.size() == 9 && !again.equals(actual), "second trader repeats the first: " + again);
        resetSequences(level);
        check(offers(EntityType.WANDERING_TRADER.create(level)).equals(actual), "a reset sequence does not repeat the first trader");
        helper.succeed();
    }

    /** Listings other mods add through WandererTradesEvent join the end of the pools and are drawn the same way. */
    @GameTest(template = T)
    public static void etrade_trader_other_mod_listings(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        VillagerTrades.ItemListing modded = new BasicItemListing(1, new ItemStack(Items.DIAMOND), 3, 7, 0.5F);
        List<VillagerTrades.ItemListing> oldCommon = NativeWanderingTrades.extraCommon();
        List<VillagerTrades.ItemListing> oldUncommon = NativeWanderingTrades.extraUncommon();
        try {
            NativeWanderingTrades.setExtras(List.of(modded), List.of(modded));
            List<NativeWanderingTrades.Entry> pool = NativeWanderingTrades.pool(set(level, NativeWanderingTrades.COMMON), NativeWanderingTrades.extraCommon());
            check(pool.size() == 79, "common pool with one modded listing: " + pool.size());
            WanderingTrader trader = EntityType.WANDERING_TRADER.create(level);
            MerchantOffer offer = pool.get(78).getOffer(context(level, trader, RandomSource.create(0)), trader);
            check(offer != null && offer.getResult().is(Items.DIAMOND) && offer.getXp() == 7, "modded listing offer " + (offer == null ? null : describe(offer)));
            NativeWanderingTrades.setExtras(List.of(modded), List.of());
            resetSequences(level);
            List<String> expected = simulate(level, trader, List.of(modded));
            check(offers(trader).equals(expected), "offers with a modded listing differ from the native draw");
        } finally {
            NativeWanderingTrades.setExtras(oldCommon, oldUncommon);
        }
        helper.succeed();
    }

    /**
     * Switch off: 1.21.1's offers from the trader's own random (5 generic + 1 rare; the GameTest world has every feature
     * flag, so 1.21.1 takes its trade_rebalance branch there). The world sequences are not touched.
     */
    @GameTest(template = T)
    public static void etrade_trader_switch_off(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        resetSequences(level);
        withSwitch(ParityConfig.NATIVE_WANDERING_TRADER, false, () -> {
            MerchantOffers offers = EntityType.WANDERING_TRADER.create(level).getOffers();
            int expected = 6;
            if (level.enabledFeatures().contains(net.minecraft.world.flag.FeatureFlags.TRADE_REBALANCE)) {
                expected = VillagerTrades.EXPERIMENTAL_WANDERING_TRADER_TRADES.stream().mapToInt(p -> p.getRight()).sum();
            }
            check(offers.size() == expected, "switch off: " + offers.size() + " offers, 1.21.1 has " + expected);
        });
        WanderingTrader trader = EntityType.WANDERING_TRADER.create(level);
        check(offers(trader).equals(simulate(level, trader, List.of())), "switch off drew from the native sequences");
        helper.succeed();
    }

    // ------------------------------------------------------------------------------------------------ wolves

    private static Wolf tameWolf(GameTestHelper helper, Player owner) {
        Wolf wolf = helper.spawn(EntityType.WOLF, new Vec3(4.5, 2, 4.5));
        wolf.setNoAi(true);
        wolf.tame(owner);
        return wolf;
    }

    /** Native wolf_food: fish and rabbit stew heal 2x nutrition, breed and grow puppies; the stew leaves its bowl. */
    @GameTest(template = T)
    public static void etrade_wolf_eats_fish_and_stew(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Wolf wolf = tameWolf(helper, player);
        for (Item fish : new Item[] {Items.COD, Items.COOKED_COD, Items.SALMON, Items.COOKED_SALMON, Items.TROPICAL_FISH, Items.PUFFERFISH, Items.RABBIT_STEW}) {
            check(wolf.isFood(new ItemStack(fish)), fish + " is not wolf food");
        }
        check(wolf.isFood(new ItemStack(Items.BEEF)), "beef is not wolf food");
        check(!wolf.isFood(new ItemStack(Items.BREAD)), "bread is wolf food");
        wolf.setHealth(10.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COD, 2));
        wolf.interact(player, InteractionHand.MAIN_HAND);
        check(wolf.getHealth() == 14.0F, "cod heals " + (wolf.getHealth() - 10.0F) + ", native 2 x 2");
        check(player.getMainHandItem().getCount() == 1, "cod not eaten");
        wolf.setHealth(5.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.RABBIT_STEW));
        wolf.interact(player, InteractionHand.MAIN_HAND);
        check(wolf.getHealth() == 25.0F || wolf.getHealth() == wolf.getMaxHealth(), "rabbit stew heals to " + wolf.getHealth());
        check(player.getMainHandItem().is(Items.BOWL), "stew feeding leaves " + player.getMainHandItem() + ", native the bowl");
        // Breeding: a healthy tame adult falls in love with salmon; rabbit stew also hands back the bowl there.
        wolf.setHealth(wolf.getMaxHealth());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.RABBIT_STEW));
        wolf.interact(player, InteractionHand.MAIN_HAND);
        check(wolf.isInLove(), "rabbit stew does not set the wolf in love");
        check(player.getMainHandItem().is(Items.BOWL), "breeding with stew leaves " + player.getMainHandItem());
        Wolf puppy = tameWolf(helper, player);
        puppy.setBaby(true);
        puppy.setHealth(puppy.getMaxHealth());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SALMON));
        puppy.interact(player, InteractionHand.MAIN_HAND);
        check(puppy.getAge() > -24000, "salmon does not grow a puppy: age " + puppy.getAge());
        helper.succeed();
    }

    @GameTest(template = T)
    public static void etrade_wolf_food_switch_off(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Wolf wolf = tameWolf(helper, player);
        withSwitch(ParityConfig.NATIVE_WOLF_FOOD, false, () -> {
            check(!wolf.isFood(new ItemStack(Items.COD)) && !wolf.isFood(new ItemStack(Items.RABBIT_STEW)), "switch off: wolves still eat fish");
            check(wolf.isFood(new ItemStack(Items.MUTTON)), "switch off: wolves stop eating meat");
        });
        helper.succeed();
    }

    // ------------------------------------------------------------------------------------------------ composter

    private static int composterLevelAfter(ServerLevel level, BlockPos pos, ItemStack stack, long seed) {
        level.setBlockAndUpdate(pos, Blocks.COMPOSTER.defaultBlockState().setValue(ComposterBlock.LEVEL, 3));
        level.getRandom().setSeed(seed);
        BlockState after = ComposterBlock.insertItem(null, level.getBlockState(pos), level, stack.copy(), pos);
        return after.getValue(ComposterBlock.LEVEL);
    }

    /** Wilderness Bound items: 26.3's integer roll {@code nextInt(100) < n}; 26.2 items: {@code nextDouble() < chance}. */
    @GameTest(template = T)
    public static void etrade_composter_native_roll(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(4, 2, 4));
        Object[][] wb = {
            {ModBlocks.POPLAR_SAPLING.get(), 30}, {ModBlocks.RED_POPLAR_LEAVES.get(), 30}, {ModBlocks.RED_SHRUB.get(), 30},
            {ModBlocks.SHELF_MUSHROOM.get(), 65}, {ModBlocks.STRAW_BED.get(), 85}};
        for (Object[] e : wb) {
            ItemStack stack = new ItemStack((Block) e[0]);
            int n = (Integer) e[1];
            int differing = 0;
            for (long seed = 0; seed < 400; seed++) {
                boolean nativeHit = RandomSource.create(seed).nextInt(100) < n;
                boolean oldHit = RandomSource.create(seed).nextDouble() < n / 100.0;
                int got = composterLevelAfter(level, pos, stack, seed);
                check(got == (nativeHit ? 4 : 3), stack + " seed " + seed + ": level " + got + ", native roll " + nativeHit);
                if (nativeHit != oldHit) {
                    differing++;
                }
            }
            check(differing > 0, stack + ": no seed tells the rolls apart");
        }
        // A 26.2 item keeps nextDouble.
        ItemStack paleSapling = new ItemStack(ModBlocks.PALE_OAK_SAPLING.get());
        for (long seed = 0; seed < 200; seed++) {
            boolean hit = RandomSource.create(seed).nextDouble() < 0.3F;
            check(composterLevelAfter(level, pos, paleSapling, seed) == (hit ? 4 : 3), "pale oak sapling seed " + seed);
        }
        // Switch off: the Wilderness Bound items roll nextDouble too.
        withSwitch(ParityConfig.NATIVE_COMPOSTER_ROLL, false, () -> {
            ItemStack sapling = new ItemStack(ModBlocks.POPLAR_SAPLING.get());
            for (long seed = 0; seed < 200; seed++) {
                boolean hit = RandomSource.create(seed).nextDouble() < 0.3F;
                check(composterLevelAfter(level, pos, sapling, seed) == (hit ? 4 : 3), "switch off: poplar sapling seed " + seed);
            }
        });
        helper.succeed();
    }

    // ------------------------------------------------------------------------------------------------ golden dandelion

    /** Native item, blocks, recipes, tags, loot, flammability and pot. */
    @GameTest(template = T)
    public static void etrade_golden_dandelion_content(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Item item = GoldenDandelion.item();
        check(item != Items.AIR, "no minecraft:golden_dandelion item");
        Block block = GoldenDandelion.block();
        check(block instanceof FlowerBlock, "golden dandelion block " + block);
        SuspiciousStewEffects effects = ((FlowerBlock) block).getSuspiciousEffects();
        check(effects.effects().size() == 1 && effects.effects().get(0).effect().is(MobEffects.SATURATION) && effects.effects().get(0).duration() == 7,
            "stew effect " + effects);
        BlockState state = block.defaultBlockState();
        check(state.getDestroySpeed(level, BlockPos.ZERO) == 0.0F, "not instabreak");
        check(((FireBlock) Blocks.FIRE).getIgniteOdds(state) == 60 && ((FireBlock) Blocks.FIRE).getBurnOdds(state) == 100, "flammability");
        check(state.is(BlockTags.SMALL_FLOWERS) && new ItemStack(item).is(ItemTags.SMALL_FLOWERS), "not a small flower");
        check(new ItemStack(item).is(ItemTags.PIGLIN_LOVED), "not piglin_loved");
        Block potted = BuiltInRegistries.BLOCK.get(GoldenDandelion.POTTED_ID);
        check(potted instanceof FlowerPotBlock pot && pot.getPotted() == block, "potted golden dandelion " + potted);
        check(potted.defaultBlockState().is(BlockTags.FLOWER_POTS), "potted not in flower_pots");
        check(((FlowerPotBlock) Blocks.FLOWER_POT).getFullPotsView().get(GoldenDandelion.ID) != null, "empty pot does not take the golden dandelion");
        for (String r : new String[] {"golden_dandelion", "yellow_dye_from_golden_dandelion", "suspicious_stew_from_golden_dandelion"}) {
            Optional<RecipeHolder<?>> recipe = level.getRecipeManager().byKey(ResourceLocation.withDefaultNamespace(r));
            check(recipe.isPresent(), "missing recipe " + r);
        }
        check(level.getRecipeManager().byKey(ResourceLocation.withDefaultNamespace("golden_dandelion")).get().value()
            .getResultItem(level.registryAccess()).is(item), "golden dandelion recipe result");
        check(!level.getServer().reloadableRegistries().getLootTable(block.getLootTable()).getRandomItems(
            new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO).withParameter(LootContextParams.TOOL, ItemStack.EMPTY)
                .withParameter(LootContextParams.BLOCK_STATE, state).create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.BLOCK)).isEmpty(),
            "golden dandelion drops nothing");
        check(!new Bee(EntityType.BEE, level).isFood(new ItemStack(item)), "bees eat golden dandelions");
        helper.succeed();
    }

    private static Player holding(GameTestHelper helper, Item item) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 16));
        return player;
    }

    private static void steps(Entity mob, int ticks) {
        for (int i = 0; i < ticks; i++) {
            ((net.minecraft.world.entity.LivingEntity) mob).aiStep();
        }
    }

    /** A golden dandelion locks a baby: no growth, no feeding, 40-tick cooldown, persistence; a second use unlocks and resets the age. */
    @GameTest(template = T)
    public static void etrade_age_lock_toggle(GameTestHelper helper) {
        Cow cow = helper.spawn(EntityType.COW, new Vec3(4.5, 2, 4.5));
        cow.setNoAi(true);
        cow.setBaby(true);
        cow.setAge(-1000);
        Player player = holding(helper, GoldenDandelion.item());
        check(cow.interact(player, InteractionHand.MAIN_HAND).consumesAction(), "golden dandelion does nothing");
        check(AgeLock.isAgeLocked(cow), "baby not age locked");
        check(cow.getAge() == -24000, "lock does not reset the age: " + cow.getAge());
        check(cow.isPersistenceRequired(), "locked baby not persistent");
        check(player.getMainHandItem().getCount() == 15, "golden dandelion not used up");
        cow.interact(player, InteractionHand.MAIN_HAND);
        check(AgeLock.isAgeLocked(cow) && player.getMainHandItem().getCount() == 15, "toggled again inside the 40-tick cooldown");
        steps(cow, 60);
        check(cow.getAge() == -24000, "locked baby grew to " + cow.getAge());
        Player feeder = holding(helper, Items.WHEAT);
        cow.interact(feeder, InteractionHand.MAIN_HAND);
        check(feeder.getMainHandItem().getCount() == 16 && cow.getAge() == -24000, "locked baby ate wheat");
        check(cow.interact(player, InteractionHand.MAIN_HAND).consumesAction() && !AgeLock.isAgeLocked(cow), "second use does not unlock");
        check(cow.getAge() == -24000, "unlock does not reset the age");
        steps(cow, 41);
        check(cow.getAge() == -24000 + 41, "unlocked baby does not grow: " + cow.getAge());
        cow.setAge(0);
        check(!cow.interact(player, InteractionHand.MAIN_HAND).consumesAction() && !AgeLock.isAgeLocked(cow), "adults can be age locked");
        helper.succeed();
    }

    /** AgeLocked is saved and loaded; zombie horses, skeleton horses and villagers cannot be locked. */
    @GameTest(template = T)
    public static void etrade_age_lock_saved_and_excluded(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Pig pig = helper.spawn(EntityType.PIG, new Vec3(4.5, 2, 4.5));
        pig.setBaby(true);
        Player player = holding(helper, GoldenDandelion.item());
        pig.interact(player, InteractionHand.MAIN_HAND);
        CompoundTag tag = pig.saveWithoutId(new CompoundTag());
        check(tag.getBoolean("AgeLocked"), "AgeLocked not saved: " + tag);
        Pig copy = EntityType.PIG.create(level);
        copy.load(tag);
        check(AgeLock.isAgeLocked(copy) && copy.isBaby(), "AgeLocked not loaded");
        for (EntityType<? extends AgeableMob> type : List.of(EntityType.VILLAGER, EntityType.ZOMBIE_HORSE, EntityType.SKELETON_HORSE)) {
            AgeableMob mob = helper.spawn(type, new Vec3(4.5, 2, 4.5));
            mob.setBaby(true);
            mob.interact(player, InteractionHand.MAIN_HAND);
            check(!AgeLock.isAgeLocked(mob), type + " got age locked");
        }
        // Native SkeletonHorse.canAgeUp() is false: its foals stay foals.
        SkeletonHorse foal = helper.spawn(EntityType.SKELETON_HORSE, new Vec3(4.5, 2, 4.5));
        foal.setBaby(true);
        int age = foal.getAge();
        steps(foal, 20);
        check(foal.getAge() == age, "skeleton horse foal grew");
        helper.succeed();
    }

    /** The mobs whose 1.21.1 interaction never reached the age lock: horse, camel, panda; and their feeding gates. */
    @GameTest(template = T)
    public static void etrade_age_lock_horse_camel_panda_sheep(GameTestHelper helper) {
        Player player = holding(helper, GoldenDandelion.item());
        Horse horse = helper.spawn(EntityType.HORSE, new Vec3(4.5, 2, 4.5));
        horse.setNoAi(true);
        horse.setBaby(true);
        horse.interact(player, InteractionHand.MAIN_HAND);
        check(AgeLock.isAgeLocked(horse), "baby horse not locked (1.21.1 makes it mad)");
        int horseAge = horse.getAge();
        Player hay = holding(helper, Items.HAY_BLOCK);
        horse.interact(hay, InteractionHand.MAIN_HAND);
        check(horse.getAge() == horseAge, "locked foal grew from hay");
        Camel camel = helper.spawn(EntityType.CAMEL, new Vec3(4.5, 2, 4.5));
        camel.setNoAi(true);
        camel.setBaby(true);
        camel.interact(player, InteractionHand.MAIN_HAND);
        check(AgeLock.isAgeLocked(camel), "baby camel not locked");
        int camelAge = camel.getAge();
        camel.interact(holding(helper, Items.CACTUS), InteractionHand.MAIN_HAND);
        check(camel.getAge() == camelAge, "locked camel grew from cactus");
        Panda panda = helper.spawn(EntityType.PANDA, new Vec3(4.5, 2, 4.5));
        panda.setNoAi(true);
        panda.setBaby(true);
        panda.interact(player, InteractionHand.MAIN_HAND);
        check(AgeLock.isAgeLocked(panda), "baby panda not locked");
        Player bamboo = holding(helper, Items.BAMBOO);
        check(!panda.interact(bamboo, InteractionHand.MAIN_HAND).consumesAction() && bamboo.getMainHandItem().getCount() == 16,
            "locked panda takes bamboo");
        Sheep sheep = helper.spawn(EntityType.SHEEP, new Vec3(4.5, 2, 4.5));
        sheep.setNoAi(true);
        sheep.setBaby(true);
        sheep.interact(player, InteractionHand.MAIN_HAND);
        int sheepAge = sheep.getAge();
        sheep.ate();
        check(AgeLock.isAgeLocked(sheep) && sheep.getAge() == sheepAge, "locked lamb grew from grass");
        TraderLlama llama = helper.spawn(EntityType.TRADER_LLAMA, new Vec3(4.5, 2, 4.5));
        llama.setBaby(true);
        llama.interact(player, InteractionHand.MAIN_HAND);
        check(AgeLock.isAgeLocked(llama), "trader llama not locked");
        try {
            Method canDespawn = TraderLlama.class.getDeclaredMethod("canDespawn");
            canDespawn.setAccessible(true);
            check(!(Boolean) canDespawn.invoke(llama), "locked trader llama can despawn");
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("canDespawn: " + e);
        }
        helper.succeed();
    }

    /** Tadpole: own lock (age reset to 0), no growth, no slime ball feeding, kept in the bucket. */
    @GameTest(template = T)
    public static void etrade_age_lock_tadpole(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Tadpole tadpole = helper.spawn(EntityType.TADPOLE, new Vec3(4.5, 2, 4.5));
        tadpole.setNoAi(true);
        Player player = holding(helper, GoldenDandelion.item());
        tadpole.interact(player, InteractionHand.MAIN_HAND);
        check(AgeLock.isAgeLocked(tadpole), "tadpole not locked");
        check(tadpole.saveWithoutId(new CompoundTag()).getInt("Age") == 0, "lock does not reset the tadpole age");
        steps(tadpole, 30);
        check(tadpole.saveWithoutId(new CompoundTag()).getInt("Age") == 0, "locked tadpole grew");
        Player slime = holding(helper, Items.SLIME_BALL);
        tadpole.interact(slime, InteractionHand.MAIN_HAND);
        check(slime.getMainHandItem().getCount() == 16, "locked tadpole ate");
        check(tadpole.saveWithoutId(new CompoundTag()).getBoolean("AgeLocked"), "tadpole AgeLocked not saved");
        ItemStack bucket = new ItemStack(Items.TADPOLE_BUCKET);
        tadpole.saveToBucketTag(bucket);
        CompoundTag data = bucket.get(DataComponents.BUCKET_ENTITY_DATA).copyTag();
        check(data.getBoolean("AgeLocked"), "bucket lacks AgeLocked: " + data);
        Tadpole released = EntityType.TADPOLE.create(level);
        released.loadFromBucketTag(data);
        check(AgeLock.isAgeLocked(released), "AgeLocked not loaded from the bucket");
        helper.succeed();
    }

    /** Axolotl and sulfur cube buckets keep the lock; a locked baby sulfur cube does not eat slime balls; hive time skips locked bees. */
    @GameTest(template = T)
    public static void etrade_age_lock_buckets_and_hive(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = holding(helper, GoldenDandelion.item());
        Axolotl axolotl = helper.spawn(EntityType.AXOLOTL, new Vec3(4.5, 2, 4.5));
        axolotl.setBaby(true);
        axolotl.interact(player, InteractionHand.MAIN_HAND);
        ItemStack axBucket = new ItemStack(Items.AXOLOTL_BUCKET);
        axolotl.saveToBucketTag(axBucket);
        check(axBucket.get(DataComponents.BUCKET_ENTITY_DATA).copyTag().getBoolean("AgeLocked"), "axolotl bucket lacks AgeLocked");
        SulfurCube cube = helper.spawn(ModEntityTypes.SULFUR_CUBE.get(), new Vec3(4.5, 2, 4.5));
        cube.setNoAi(true);
        cube.setBaby(true);
        cube.interact(player, InteractionHand.MAIN_HAND);
        check(AgeLock.isAgeLocked(cube), "baby sulfur cube not locked");
        Player slime = holding(helper, Items.SLIME_BALL);
        int cubeAge = cube.getAge();
        cube.interact(slime, InteractionHand.MAIN_HAND);
        check(slime.getMainHandItem().getCount() == 16 && cube.getAge() == cubeAge, "locked sulfur cube ate a slime ball");
        ItemStack cubeBucket = new ItemStack(Items.BUCKET);
        cube.saveToBucketTag(cubeBucket);
        check(cubeBucket.get(DataComponents.BUCKET_ENTITY_DATA).copyTag().getBoolean("age_locked"), "sulfur cube bucket lacks age_locked");
        // Bees: time in the hive counts towards growing up only when not locked.
        for (boolean lock : new boolean[] {true, false}) {
            Bee bee = EntityType.BEE.create(level);
            bee.setBaby(true);
            if (lock) {
                ((com.coolfreeze23.vbparity.etrade.golden.AgeLockable) bee).vbp$setAgeLocked(true);
            }
            CompoundTag beeTag = new CompoundTag();
            bee.save(beeTag);
            Entity out = new BeehiveBlockEntity.Occupant(CustomData.of(beeTag), 1000, 600).createEntity(level, helper.absolutePos(new BlockPos(4, 2, 4)));
            check(out instanceof Bee, "hive released " + out);
            int expected = lock ? -24000 : -23000;
            check(((Bee) out).getAge() == expected, (lock ? "locked" : "unlocked") + " bee age after 1000 hive ticks: " + ((Bee) out).getAge());
        }
        helper.succeed();
    }

    /** Switch off: golden dandelions do nothing to babies, and a locked baby grows again. */
    @GameTest(template = T)
    public static void etrade_age_lock_switch_off(GameTestHelper helper) {
        Cow locked = helper.spawn(EntityType.COW, new Vec3(4.5, 2, 4.5));
        locked.setNoAi(true);
        locked.setBaby(true);
        Player player = holding(helper, GoldenDandelion.item());
        locked.interact(player, InteractionHand.MAIN_HAND);
        Cow other = helper.spawn(EntityType.COW, new Vec3(4.5, 2, 4.5));
        other.setNoAi(true);
        other.setBaby(true);
        withSwitch(ParityConfig.GOLDEN_DANDELION, false, () -> {
            other.interact(player, InteractionHand.MAIN_HAND);
            check(!AgeLock.isAgeLocked(other), "switch off: golden dandelion still locks");
            int age = locked.getAge();
            steps(locked, 10);
            check(locked.getAge() == age + 10, "switch off: a locked baby does not grow");
            check(!new ParityConfigCondition("golden_dandelion").test(null), "switch off: the recipe condition is still true");
        });
        helper.succeed();
    }
}
