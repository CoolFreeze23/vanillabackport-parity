package com.coolfreeze23.vbparity.village;

import com.coolfreeze23.vbparity.etrade.ETradeRegistry;
import com.coolfreeze23.vbparity.etrade.trade.NativeTradeSet;
import com.coolfreeze23.vbparity.etrade.trade.NativeVillagerTrade;
import com.coolfreeze23.vbparity.etrade.trade.TradeFunctions;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.RandomSequence;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.GiveGiftToHero;
import net.minecraft.world.entity.ai.behavior.GoToWantedItem;
import net.minecraft.world.entity.ai.behavior.TradeWithVillager;
import net.minecraft.world.entity.ai.behavior.ValidateNearbyPoi;
import net.minecraft.world.entity.ai.goal.GolemRandomStrollInVillageGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.animal.horse.TraderLlama;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Pillager;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.npc.WanderingTraderSpawner;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.BasicItemListing;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * GameTests for the native villagers, villager trading, raids, patrols and wandering trader (vanilla-passive.md
 * PAS-VB-*, PAS-VT-*, PAS-RD-*, PAS-GW-16 d). Tests that switch a config value off do that work in one call and switch
 * it back, so no other test sees the change.
 */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class VillageGameTests {
    private static final String T = "village_platform";

    // ------------------------------------------------------------------------------------------------ helpers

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

    private static Field field(Class<?> owner, String name) {
        try {
            Field f = owner.getDeclaredField(name);
            f.setAccessible(true);
            return f;
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("reflection: " + e);
        }
    }

    private static Object get(Object target, Class<?> owner, String name) {
        try {
            return field(owner, name).get(target);
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("reflection: " + e);
        }
    }

    private static void set(Object target, Class<?> owner, String name, Object value) {
        try {
            field(owner, name).set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("reflection: " + e);
        }
    }

    private static Object invoke(Object target, Class<?> owner, String name, Class<?>[] types, Object... args) {
        try {
            Method m = owner.getDeclaredMethod(name, types);
            m.setAccessible(true);
            return m.invoke(target, args);
        } catch (java.lang.reflect.InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException re) {
                throw re;
            }
            throw new GameTestAssertException("invoke " + name + ": " + e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("reflection: " + e);
        }
    }

    private static Villager villager(GameTestHelper helper, double x, double z, VillagerProfession profession, int level) {
        Villager v = helper.spawn(EntityType.VILLAGER, new Vec3(x, 2, z));
        v.setVillagerData(v.getVillagerData().setProfession(profession).setLevel(level));
        return v;
    }

    private static Villager noAiVillager(GameTestHelper helper, double x, double z, VillagerProfession profession, int level) {
        Villager v = villager(helper, x, z, profession, level);
        v.setNoAi(true);
        return v;
    }

    // ------------------------------------------------------------------------------------------------ PAS-VB-01

    /** Exposes the protected start/tick of the behaviour. */
    static final class TestTradeWithVillager extends TradeWithVillager {
        void run(ServerLevel level, Villager owner, long time) {
            this.start(level, owner, time);
            this.tick(level, owner, time);
        }
    }

    private static int wheatAfterGossip(GameTestHelper helper, double z) {
        Villager farmer = noAiVillager(helper, 4.5, z, VillagerProfession.FARMER, 1);
        Villager librarian = noAiVillager(helper, 5.5, z, VillagerProfession.LIBRARIAN, 1);
        farmer.getInventory().addItem(new ItemStack(Items.WHEAT, 40));
        farmer.getBrain().setMemory(MemoryModuleType.INTERACTION_TARGET, librarian);
        new TestTradeWithVillager().run(helper.getLevel(), farmer, helper.getLevel().getGameTime());
        int left = farmer.getInventory().countItem(Items.WHEAT);
        farmer.discard();
        librarian.discard();
        return left;
    }

    /** A farmer with more than 32 wheat throws half of it to the (non-farmer) villager it meets. */
    @GameTest(template = T)
    public static void village_farmer_throws_wheat(GameTestHelper helper) {
        int left = wheatAfterGossip(helper, 4.5);
        check(left == 20, "farmer kept " + left + " of 40 wheat; native throws 20");
        helper.succeed();
    }

    @GameTest(template = T)
    public static void village_farmer_throws_wheat_switch_off(GameTestHelper helper) {
        withSwitch(ParityConfig.NATIVE_VILLAGER_WHEAT_SHARING, false, () -> {
            int left = wheatAfterGossip(helper, 4.5);
            check(left == 40, "1.21.1 farmer gave wheat to a librarian: " + left);
        });
        helper.succeed();
    }

    // ------------------------------------------------------------------------------------------------ PAS-VB-02, 03

    private static BlockPos bed(GameTestHelper helper, BlockPos foot, boolean occupied) {
        BlockState footState = Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH)
            .setValue(BedBlock.PART, BedPart.FOOT).setValue(BedBlock.OCCUPIED, occupied);
        BlockPos head = foot.relative(Direction.SOUTH);
        helper.setBlock(foot, footState);
        helper.setBlock(head, footState.setValue(BedBlock.PART, BedPart.HEAD));
        return helper.absolutePos(head);
    }

    /** A villager never claims a bed that is occupied (native validateBedPoi). */
    @GameTest(template = T, timeoutTicks = 200)
    public static void village_bed_claim_skips_occupied(GameTestHelper helper) {
        bed(helper, new BlockPos(12, 2, 12), true);
        Villager v = villager(helper, 6.5, 6.5, VillagerProfession.NONE, 1);
        helper.runAtTickTime(160, () -> {
            check(v.getBrain().getMemory(MemoryModuleType.HOME).isEmpty(), "villager claimed an occupied bed");
            helper.succeed();
        });
    }

    /** Control: a free bed is claimed; with the switch off (1.21.1) an occupied one is claimed too. */
    @GameTest(template = T, timeoutTicks = 200)
    public static void village_bed_claim_switch_off(GameTestHelper helper) {
        bed(helper, new BlockPos(12, 2, 12), true);
        Villager[] v = new Villager[1];
        withSwitch(ParityConfig.NATIVE_VILLAGER_BED_CLAIMS, false, () -> v[0] = villager(helper, 6.5, 6.5, VillagerProfession.NONE, 1));
        helper.succeedWhen(() -> check(v[0].getBrain().getMemory(MemoryModuleType.HOME).isPresent(), "1.21.1 villager did not claim the bed"));
    }

    @GameTest(template = T, timeoutTicks = 200)
    public static void village_bed_claim_free_bed(GameTestHelper helper) {
        bed(helper, new BlockPos(12, 2, 12), false);
        Villager v = villager(helper, 6.5, 6.5, VillagerProfession.NONE, 1);
        helper.succeedWhen(() -> check(v.getBrain().getMemory(MemoryModuleType.HOME).isPresent(), "villager did not claim a free bed (poi "
            + helper.getLevel().getPoiManager().existsAtPosition(PoiTypes.HOME, helper.absolutePos(new BlockPos(12, 2, 13))) + " onGround " + v.onGround()
            + " pos " + v.blockPosition() + " baby " + v.isBaby() + " noAi " + v.isNoAi() + " bed " + helper.getBlockState(new BlockPos(12, 2, 13)) + ")"));
    }

    private static int freeTicketsAfterValidate(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos head = bed(helper, new BlockPos(10, 2, 10), false);
        level.getPoiManager().take(p -> p.is(PoiTypes.HOME), (t, p) -> p.equals(head), head, 1);
        Villager sleeper = noAiVillager(helper, 10.5, 11.5, VillagerProfession.NONE, 1);
        sleeper.startSleeping(head);
        Villager other = noAiVillager(helper, 6.5, 6.5, VillagerProfession.NONE, 1);
        other.getBrain().setMemory(MemoryModuleType.HOME, GlobalPos.of(level.dimension(), head));
        ValidateNearbyPoi.create(p -> p.is(PoiTypes.HOME), MemoryModuleType.HOME).tryStart(level, other, level.getGameTime());
        check(other.getBrain().getMemory(MemoryModuleType.HOME).isEmpty(), "the occupied bed was not forgotten");
        int free = level.getPoiManager().getFreeTickets(head);
        sleeper.discard();
        other.discard();
        return free;
    }

    /** A bed a villager sleeps in keeps its ticket when another villager forgets it (native bedIsOccupiedByVillager). */
    @GameTest(template = T)
    public static void village_bed_ticket_kept_for_sleeper(GameTestHelper helper) {
        int free = freeTicketsAfterValidate(helper);
        check(free == 0, "the sleeping villager's bed was released: " + free + " free tickets");
        helper.succeed();
    }

    @GameTest(template = T)
    public static void village_bed_ticket_switch_off(GameTestHelper helper) {
        withSwitch(ParityConfig.NATIVE_VILLAGER_BED_CLAIMS, false, () -> {
            int free = freeTicketsAfterValidate(helper);
            check(free == 1, "1.21.1 keeps the ticket: " + free);
        });
        helper.succeed();
    }

    // ------------------------------------------------------------------------------------------------ PAS-VB-04, 05

    @GameTest(template = T)
    public static void village_baby_dimensions(GameTestHelper helper) {
        Villager baby = noAiVillager(helper, 4.5, 4.5, VillagerProfession.NONE, 1);
        baby.setAge(-24000);
        baby.refreshDimensions();
        check(Mth.equal(baby.getBbWidth(), 0.49F) && Mth.equal(baby.getBbHeight(), 0.98F) && Mth.equal(baby.getEyeHeight(), 0.63F),
            "baby villager is " + baby.getBbWidth() + " x " + baby.getBbHeight() + " eye " + baby.getEyeHeight() + "; native 0.49 x 0.98 eye 0.63");
        withSwitch(ParityConfig.NATIVE_VILLAGER_BABY_DIMENSIONS, false, () -> {
            baby.refreshDimensions();
            check(Mth.equal(baby.getBbWidth(), 0.3F) && Mth.equal(baby.getBbHeight(), 0.975F),
                "1.21.1 baby villager is " + baby.getBbWidth() + " x " + baby.getBbHeight());
        });
        baby.refreshDimensions();
        helper.succeed();
    }

    /** Follow range 16 (no 48 attribute), and paths still reach 48 blocks (native required path length). */
    @GameTest(template = T)
    public static void village_follow_range(GameTestHelper helper) {
        Villager v = villager(helper, 1.5, 1.5, VillagerProfession.NONE, 1);
        double base = v.getAttribute(Attributes.FOLLOW_RANGE).getBaseValue();
        check(base == 16.0, "villager follow range base " + base + ", native 16");
        helper.runAfterDelay(10, () -> {
            net.minecraft.world.level.pathfinder.Path path = v.getNavigation().createPath(helper.absolutePos(new BlockPos(22, 2, 22)), 0);
            check(path != null && path.canReach(), "a villager path across 30 blocks does not reach (path length must be 48): " + path
                + " onGround " + v.onGround());
            helper.succeed();
        });
        withSwitch(ParityConfig.NATIVE_VILLAGER_FOLLOW_RANGE, false, () -> {
            Villager old = villager(helper, 2.5, 1.5, VillagerProfession.NONE, 1);
            check(old.getAttribute(Attributes.FOLLOW_RANGE).getBaseValue() == 48.0, "1.21.1 villager follow range is 48");
            old.discard();
        });
    }

    // ------------------------------------------------------------------------------------------------ PAS-VB-06, 07, 08

    private static boolean sneakTrades(GameTestHelper helper) {
        Villager v = noAiVillager(helper, 4.5, 4.5, VillagerProfession.LIBRARIAN, 1);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.moveTo(helper.absoluteVec(new Vec3(4.5, 2, 6.5)));
        player.setShiftKeyDown(true);
        v.mobInteract(player, InteractionHand.MAIN_HAND);
        boolean trading = v.getTradingPlayer() == player;
        player.closeContainer();
        v.setTradingPlayer(null);
        v.discard();
        return trading;
    }

    @GameTest(template = T)
    public static void village_sneak_trade(GameTestHelper helper) {
        check(sneakTrades(helper), "a sneaking player cannot trade");
        withSwitch(ParityConfig.NATIVE_VILLAGER_SNEAK_TRADE, false, () -> check(!sneakTrades(helper), "1.21.1 ignores sneak clicks"));
        helper.succeed();
    }

    private static final ResourceLocation RANDOM_SPAWN_BONUS = ResourceLocation.withDefaultNamespace("random_spawn_bonus");

    @GameTest(template = T)
    public static void village_bred_baby_no_spawn_roll(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Villager a = noAiVillager(helper, 4.5, 4.5, VillagerProfession.FARMER, 2);
        Villager b = noAiVillager(helper, 5.5, 4.5, VillagerProfession.FARMER, 2);
        for (int i = 0; i < 20; i++) {
            Villager baby = a.getBreedOffspring(level, b);
            check(!baby.getAttribute(Attributes.FOLLOW_RANGE).hasModifier(RANDOM_SPAWN_BONUS), "bred baby got the spawn follow-range bonus");
            check(!baby.isLeftHanded(), "bred baby is left-handed");
            check(baby.getVillagerData().getProfession() == VillagerProfession.NONE, "bred baby has a profession");
        }
        withSwitch(ParityConfig.NATIVE_VILLAGER_BREEDING_SPAWN, false, () -> check(a.getBreedOffspring(level, b).getAttribute(Attributes.FOLLOW_RANGE)
            .hasModifier(RANDOM_SPAWN_BONUS), "1.21.1 bred baby gets the spawn roll"));
        helper.succeed();
    }

    @GameTest(template = T)
    public static void village_loot_flag(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Villager v = villager(helper, 4.5, 4.5, VillagerProfession.FARMER, 1);
        CompoundTag tag = new CompoundTag();
        v.saveWithoutId(tag);
        tag.putBoolean("CanPickUpLoot", false);
        v.load(tag);
        check(!v.canPickUpLoot(), "CanPickUpLoot:0b was ignored");
        tag.remove("CanPickUpLoot");
        v.setCanPickUpLoot(true);
        v.load(tag);
        check(!v.canPickUpLoot(), "a villager without CanPickUpLoot may pick up loot (native default false)");
        ItemEntity bread = new ItemEntity(level, v.getX() + 1.5, v.getY(), v.getZ(), new ItemStack(Items.BREAD));
        level.addFreshEntity(bread);
        v.getBrain().setMemory(MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM, bread);
        v.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        GoToWantedItem.create(0.5F, false, 4).tryStart(level, v, level.getGameTime());
        check(v.getBrain().getMemory(MemoryModuleType.WALK_TARGET).isEmpty(), "a villager that may not pick up loot walks to items");
        withSwitch(ParityConfig.NATIVE_VILLAGER_LOOT_FLAG, false, () -> {
            v.load(tag);
            check(v.canPickUpLoot(), "1.21.1 forces CanPickUpLoot on");
        });
        bread.discard();
        helper.succeed();
    }

    // ------------------------------------------------------------------------------------------------ PAS-VB-09..12

    /** Runs the body with emeralds added to #minecraft:villager_picks_up (all item tags rebound, then restored). */
    private static void withEmeraldInPicksUp(Runnable body) {
        java.util.Map<net.minecraft.tags.TagKey<net.minecraft.world.item.Item>, List<Holder<net.minecraft.world.item.Item>>> original = new java.util.HashMap<>();
        BuiltInRegistries.ITEM.getTags().forEach(pair -> original.put(pair.getFirst(), pair.getSecond().stream().toList()));
        java.util.Map<net.minecraft.tags.TagKey<net.minecraft.world.item.Item>, List<Holder<net.minecraft.world.item.Item>>> changed = new java.util.HashMap<>(original);
        List<Holder<net.minecraft.world.item.Item>> picks = new ArrayList<>(original.getOrDefault(VillageData.VILLAGER_PICKS_UP, List.of()));
        picks.add(BuiltInRegistries.ITEM.wrapAsHolder(Items.EMERALD));
        changed.put(VillageData.VILLAGER_PICKS_UP, picks);
        BuiltInRegistries.ITEM.bindTags(changed);
        try {
            body.run();
        } finally {
            BuiltInRegistries.ITEM.bindTags(original);
        }
    }

    /** The pick-up list is the villager_picks_up tag (shown by adding emeralds to it). */
    @GameTest(template = T)
    public static void village_picks_up_tag(GameTestHelper helper) {
        Villager v = noAiVillager(helper, 4.5, 4.5, VillagerProfession.LIBRARIAN, 1);
        check(v.wantsToPickUp(new ItemStack(Items.BREAD)) && v.wantsToPickUp(new ItemStack(Items.CARROT)), "villager no longer wants bread/carrots");
        check(!v.wantsToPickUp(new ItemStack(Items.EMERALD)), "villager wants emeralds");
        withEmeraldInPicksUp(() -> {
            check(v.wantsToPickUp(new ItemStack(Items.EMERALD)), "villager ignores the villager_picks_up tag");
            withSwitch(ParityConfig.NATIVE_VILLAGER_DATA, false, () -> check(!v.wantsToPickUp(new ItemStack(Items.EMERALD)), "1.21.1 list has no emerald"));
        });
        v.discard();
        helper.succeed();
    }

    private static boolean sequenceUsed(ServerLevel level, String id) {
        AtomicBoolean found = new AtomicBoolean();
        level.getServer().overworld().getRandomSequences().forAllSequences((k, s) -> found.compareAndSet(false, k.equals(ResourceLocation.withDefaultNamespace(id))));
        return found.get();
    }

    @SuppressWarnings("unchecked")
    @GameTest(template = T)
    public static void village_hero_gift_tables(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        GiveGiftToHero gifts = new GiveGiftToHero(100);
        Villager baby = noAiVillager(helper, 4.5, 4.5, VillagerProfession.NONE, 1);
        baby.setAge(-24000);
        List<ItemStack> babyGift = (List<ItemStack>) invoke(gifts, GiveGiftToHero.class, "getItemToThrow", new Class<?>[] {Villager.class}, baby);
        check(babyGift.size() == 1 && babyGift.get(0).is(Items.POPPY), "baby gift " + babyGift);
        check(sequenceUsed(level, "gameplay/hero_of_the_village/baby_gift"), "the baby gift did not come from its loot table");
        Villager jobless = noAiVillager(helper, 5.5, 4.5, VillagerProfession.NONE, 1);
        List<ItemStack> joblessGift = (List<ItemStack>) invoke(gifts, GiveGiftToHero.class, "getItemToThrow", new Class<?>[] {Villager.class}, jobless);
        check(joblessGift.size() == 1 && joblessGift.get(0).is(Items.WHEAT_SEEDS), "unemployed gift " + joblessGift);
        check(sequenceUsed(level, "gameplay/hero_of_the_village/unemployed_gift"), "the unemployed gift did not come from its loot table");
        helper.succeed();
    }

    /** Loading NBT without FoodLevel, Gossips, Xp, AssignProfessionWhenSpawned or Offers resets them (native getXOr defaults). */
    @GameTest(template = T)
    public static void village_nbt_missing_keys(GameTestHelper helper) {
        Villager v = noAiVillager(helper, 4.5, 4.5, VillagerProfession.NONE, 1);
        v.getGossips().add(UUID.randomUUID(), GossipType.MAJOR_POSITIVE, 10);
        v.setVillagerXp(50);
        MerchantOffers custom = new MerchantOffers();
        custom.add(new MerchantOffer(new net.minecraft.world.item.trading.ItemCost(Items.EMERALD, 1), new ItemStack(Items.STICK), 1, 1, 0.0F));
        v.setOffers(custom);
        CompoundTag full = new CompoundTag();
        v.saveWithoutId(full);
        full.putByte("FoodLevel", (byte) 5);
        v.load(full);
        CompoundTag bare = full.copy();
        for (String k : new String[] {"FoodLevel", "Gossips", "Xp", "Offers", "AssignProfessionWhenSpawned"}) {
            bare.remove(k);
        }
        v.load(bare);
        CompoundTag after = new CompoundTag();
        v.saveWithoutId(after);
        check(v.getGossips().getGossipEntries().isEmpty(), "gossips survived a load without Gossips");
        check(v.getVillagerXp() == 0, "Xp survived: " + v.getVillagerXp());
        check(after.getByte("FoodLevel") == 0, "FoodLevel survived: " + after.getByte("FoodLevel"));
        check(v.getOffers().isEmpty(), "Offers survived a load without Offers");
        helper.succeed();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @GameTest(template = T)
    public static void village_variant_component(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        DataComponentType type = BuiltInRegistries.DATA_COMPONENT_TYPE.get(VillageData.VILLAGER_VARIANT_ID);
        check(type != null, "no minecraft:villager/variant component");
        Holder<VillagerType> desert = BuiltInRegistries.VILLAGER_TYPE.wrapAsHolder(VillagerType.DESERT);
        ItemStack egg = new ItemStack(Items.VILLAGER_SPAWN_EGG);
        egg.set(type, desert);
        BlockPos pos = helper.absolutePos(new BlockPos(4, 2, 4));
        Villager v = EntityType.VILLAGER.spawn(level, egg, null, pos, MobSpawnType.SPAWN_EGG, false, false);
        check(v != null && v.getVillagerData().getType() == VillagerType.DESERT, "spawn egg villager/variant=desert gave " + (v == null ? null : v.getVillagerData().getType()));
        ZombieVillager z = EntityType.ZOMBIE_VILLAGER.spawn(level, egg, null, pos.east(2), MobSpawnType.SPAWN_EGG, false, false);
        check(z != null && z.getVillagerData().getType() == VillagerType.DESERT, "zombie villager ignores villager/variant");
        VillagerType biome = VillagerType.byBiome(level.getBiome(pos));
        if (biome != VillagerType.DESERT) {
            withSwitch(ParityConfig.NATIVE_VILLAGER_DATA, false, () -> {
                Villager old = EntityType.VILLAGER.spawn(level, egg, null, pos.south(2), MobSpawnType.SPAWN_EGG, false, false);
                check(old.getVillagerData().getType() == biome, "1.21.1 egg takes the biome type");
                old.discard();
            });
        }
        v.discard();
        z.discard();
        helper.succeed();
    }

    /** Using a villager spawn egg on a villager: the baby takes the egg's villager/variant (native applyComponentsFromItemStack). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    @GameTest(template = T)
    public static void village_spawn_egg_baby_variant(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        DataComponentType type = BuiltInRegistries.DATA_COMPONENT_TYPE.get(VillageData.VILLAGER_VARIANT_ID);
        check(type != null, "no minecraft:villager/variant component");
        Villager adult = noAiVillager(helper, 4.5, 4.5, VillagerProfession.NONE, 1);
        adult.setVillagerData(adult.getVillagerData().setType(VillagerType.PLAINS));
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        net.minecraft.world.item.SpawnEggItem eggItem = (net.minecraft.world.item.SpawnEggItem) Items.VILLAGER_SPAWN_EGG;
        ItemStack egg = new ItemStack(Items.VILLAGER_SPAWN_EGG, 4);
        egg.set(type, BuiltInRegistries.VILLAGER_TYPE.wrapAsHolder(VillagerType.DESERT));
        Optional<net.minecraft.world.entity.Mob> baby = eggItem.spawnOffspringFromSpawnEgg(player, adult, EntityType.VILLAGER, level, adult.position(), egg);
        check(baby.isPresent() && baby.get() instanceof Villager v && v.isBaby() && v.getVillagerData().getType() == VillagerType.DESERT,
            "spawn-egg baby type " + baby.map(b -> ((Villager) b).getVillagerData().getType()));
        baby.get().discard();
        if (VillagerType.byBiome(level.getBiome(adult.blockPosition())) != VillagerType.DESERT) {
            withSwitch(ParityConfig.NATIVE_VILLAGER_DATA, false, () -> {
                Optional<net.minecraft.world.entity.Mob> old = eggItem.spawnOffspringFromSpawnEgg(player, adult, EntityType.VILLAGER, level, adult.position(), egg);
                check(old.isPresent() && ((Villager) old.get()).getVillagerData().getType() != VillagerType.DESERT, "1.21.1 baby ignores the egg's variant");
                old.get().discard();
            });
        }
        adult.discard();
        helper.succeed();
    }

    private static com.google.gson.JsonObject nativeLayout(ServerLevel level, String name) {
        try (java.io.Reader r = level.getServer().getResourceManager()
            .getResource(ResourceLocation.fromNamespaceAndPath("vbparity", "rebalance_chests/" + name + ".json")).orElseThrow().openAsReader()) {
            return com.google.gson.JsonParser.parseReader(r).getAsJsonObject();
        } catch (java.io.IOException e) {
            throw new GameTestAssertException("layout " + name + ": " + e);
        }
    }

    /** 1.21.1's own trade_rebalance chest table, parsed from the game jar's built-in experiment pack. */
    private static net.minecraft.world.level.storage.loot.LootTable vanillaRebalanceTable(ServerLevel level, String name) {
        String path = "data/minecraft/datapacks/trade_rebalance/data/minecraft/loot_table/chests/" + name + ".json";
        try (java.io.InputStream in = net.minecraft.server.MinecraftServer.class.getClassLoader().getResourceAsStream(path)) {
            check(in != null, "no " + path + " on the classpath");
            com.google.gson.JsonElement json = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
            var ops = net.minecraft.resources.RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE, level.registryAccess());
            return net.minecraft.world.level.storage.loot.LootTable.DIRECT_CODEC.parse(ops, json).getOrThrow();
        } catch (java.io.IOException e) {
            throw new GameTestAssertException(path + ": " + e);
        }
    }

    private static String entryName(com.google.gson.JsonObject o) {
        return o.has("name") ? o.get("name").getAsString() : o.get("type").getAsString();
    }

    private static List<List<String>> names(ServerLevel level, net.minecraft.world.level.storage.loot.LootTable table) {
        var ops = net.minecraft.resources.RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE, level.registryAccess());
        List<List<String>> out = new ArrayList<>();
        for (net.minecraft.world.level.storage.loot.LootPool pool : ((com.coolfreeze23.vbparity.data.mixin.LootTableAccessor) table).vbparity$data$getPools()) {
            List<String> n = new ArrayList<>();
            for (net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer e : ((com.coolfreeze23.vbparity.data.mixin.LootPoolAccessor) pool).vbparity$data$getEntries()) {
                n.add(entryName(net.minecraft.world.level.storage.loot.entries.LootPoolEntries.CODEC.encodeStart(ops, e).getOrThrow().getAsJsonObject()));
            }
            out.add(n);
        }
        return out;
    }

    private static List<List<String>> names(com.google.gson.JsonObject table) {
        List<List<String>> out = new ArrayList<>();
        for (com.google.gson.JsonElement p : table.getAsJsonArray("pools")) {
            List<String> n = new ArrayList<>();
            for (com.google.gson.JsonElement e : p.getAsJsonObject().getAsJsonArray("entries")) {
                n.add(entryName(e.getAsJsonObject()));
            }
            out.add(n);
        }
        return out;
    }

    /**
     * The experiment's chest tables get the native 26.2 layout: 1.21.1's experiment tables, with VanillaBackport's
     * additions appended as VB does and a base-table saddle-to-leather edit applied, come out as the 26.2 files
     * (no name tag in the ancient city, saddles kept, VB's entries at their native places).
     */
    @GameTest(template = T)
    public static void village_rebalance_chest_loot(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var ops = net.minecraft.resources.RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE, level.registryAccess());
        for (String name : new String[] {"abandoned_mineshaft", "ancient_city", "desert_pyramid", "jungle_temple", "pillager_outpost"}) {
            com.google.gson.JsonObject layout = nativeLayout(level, name);
            List<List<String>> expected = names(layout);
            net.minecraft.world.level.storage.loot.LootTable table = vanillaRebalanceTable(level, name);
            List<net.minecraft.world.level.storage.loot.LootPool> pools = ((com.coolfreeze23.vbparity.data.mixin.LootTableAccessor) table).vbparity$data$getPools();
            for (int p = 0; p < pools.size() && p < expected.size(); p++) {
                var acc = (com.coolfreeze23.vbparity.data.mixin.LootPoolAccessor) pools.get(p);
                List<net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer> entries = new ArrayList<>(acc.vbparity$data$getEntries());
                List<String> have = names(level, table).get(p);
                com.google.gson.JsonArray nativeEntries = layout.getAsJsonArray("pools").get(p).getAsJsonObject().getAsJsonArray("entries");
                // VB appends its entries at the end of the pool.
                for (com.google.gson.JsonElement e : nativeEntries) {
                    String n = entryName(e.getAsJsonObject());
                    if ((n.contains("copper_horse_armor") || n.contains("music_disc_bounce")) && !have.contains(n)) {
                        try {
                            entries.add(net.minecraft.world.level.storage.loot.entries.LootPoolEntries.CODEC.parse(ops, e).getOrThrow());
                        } catch (RuntimeException ex) {
                            // the VB item or biome is missing in this run: VB would not add it either
                        }
                    }
                }
                // A base-table edit (WORLD-03) that turns saddles into leather.
                for (int i = 0; i < have.size(); i++) {
                    if (have.get(i).equals("minecraft:saddle")) {
                        entries.set(i, net.minecraft.world.level.storage.loot.entries.LootPoolEntries.CODEC.parse(ops, com.google.gson.JsonParser.parseString(
                            "{\"type\":\"minecraft:item\",\"name\":\"minecraft:leather\",\"weight\":5}")).getOrThrow());
                    }
                }
                acc.vbparity$data$setEntries(List.copyOf(entries));
            }
            List<List<String>> before = names(level, table);
            RebalanceChestLoot.applyLayout(level.registryAccess(), table, layout);
            List<List<String>> after = names(level, table);
            for (int p = 0; p < expected.size(); p++) {
                List<String> e = new ArrayList<>(expected.get(p));
                e.retainAll(after.get(p));
                check(after.get(p).equals(e), name + " pool " + p + ": " + after.get(p) + " native: " + expected.get(p) + " (before " + before.get(p) + ")");
            }
        }
        helper.succeed();
    }

    // ------------------------------------------------------------------------------------------------ trades

    private static NativeVillagerTrade trade(ServerLevel level, String id) {
        NativeVillagerTrade t = level.registryAccess().registryOrThrow(ETradeRegistry.VILLAGER_TRADE).get(ResourceLocation.withDefaultNamespace(id));
        check(t != null, "no trade " + id);
        return t;
    }

    private static NativeTradeSet tradeSet(ServerLevel level, String id) {
        return NativeVillagerTrades.tradeSet(level, ResourceKey.create(ETradeRegistry.TRADE_SET, ResourceLocation.withDefaultNamespace(id)))
            .orElseThrow(() -> new GameTestAssertException("missing trade set " + id));
    }

    private static List<String> ids(NativeTradeSet set) {
        List<String> out = new ArrayList<>();
        for (Holder<NativeVillagerTrade> h : set.trades()) {
            out.add(h.unwrapKey().orElseThrow().location().getPath());
        }
        return out;
    }

    private static LootContext context(ServerLevel level, net.minecraft.world.entity.Entity merchant, RandomSource random) {
        return new LootContext.Builder(new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, merchant.position())
                .withParameter(LootContextParams.THIS_ENTITY, merchant)
                .withParameter(TradeFunctions.ADDITIONAL_COST_COMPONENT_ALLOWED, Unit.INSTANCE)
                .create(TradeFunctions.VILLAGER_TRADE))
            .withOptionalRandomSource(random).create(Optional.empty());
    }

    static String describe(MerchantOffer o) {
        return o.getBaseCostA() + "/" + o.getCostB() + " -> " + o.getResult() + " " + o.getResult().getComponentsPatch()
            + " uses " + o.getMaxUses() + " xp " + o.getXp() + " mult " + o.getPriceMultiplier();
    }

    private static void expect(MerchantOffer o, net.minecraft.world.item.Item cost, int count, net.minecraft.world.item.Item result, int uses, int xp,
                               float mult, String what) {
        check(o != null, what + ": no offer");
        check(o.getBaseCostA().is(cost) && o.getBaseCostA().getCount() == count && o.getResult().is(result) && o.getMaxUses() == uses
            && o.getXp() == xp && Mth.equal(o.getPriceMultiplier(), mult), what + ": " + describe(o));
    }

    private static final String[] PROFESSIONS = {"armorer", "butcher", "cartographer", "cleric", "farmer", "fisherman", "fletcher",
        "leatherworker", "librarian", "mason", "shepherd", "toolsmith", "weaponsmith"};

    /** Every profession and level has its native trade set; the reworked pools of PAS-VT-01..04, 08. */
    @GameTest(template = T)
    public static void village_trade_sets_native(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (String p : PROFESSIONS) {
            for (int l = 1; l <= 5; l++) {
                NativeTradeSet set = tradeSet(level, p + "/level_" + l);
                check(set.trades().size() > 0, p + " level " + l + " has no trades");
                check(set.randomSequence().equals(Optional.of(ResourceLocation.withDefaultNamespace("trade_set/" + p + "/level_" + l))),
                    p + " level " + l + " random sequence " + set.randomSequence());
            }
        }
        check(ids(tradeSet(level, "farmer/level_4")).equals(List.of("farmer/4/emerald_cake", "farmer/4/emerald_suspicious_stew")),
            "farmer level 4 " + ids(tradeSet(level, "farmer/level_4")));
        check(ids(tradeSet(level, "librarian/level_5")).equals(List.of("librarian/5/emerald_yellow_candle", "librarian/5/emerald_red_candle")),
            "librarian level 5 " + ids(tradeSet(level, "librarian/level_5")));
        check(tradeSet(level, "librarian/level_5").amount().getInt(null) == 3, "librarian level 5 offers 3");
        check(ids(tradeSet(level, "cartographer/level_2")).size() == 8 && ids(tradeSet(level, "cartographer/level_4")).size() == 16
            && ids(tradeSet(level, "cartographer/level_5")).equals(List.of("cartographer/5/emerald_globe_banner_pattern",
                "cartographer/5/emerald_and_compass_woodland_mansion_map")), "cartographer pools");
        check(!ids(tradeSet(level, "cartographer/level_4")).contains("cartographer/4/emerald_light_gray_banner"), "light gray banner is sold");
        Villager v = noAiVillager(helper, 4.5, 4.5, VillagerProfession.FARMER, 4);
        LootContext ctx = context(level, v, RandomSource.create(1L));
        expect(trade(level, "farmer/4/emerald_cake").getOffer(ctx), Items.EMERALD, 3, Items.CAKE, 12, 15, 0.05F, "farmer cake");
        MerchantOffer stew = trade(level, "farmer/4/emerald_suspicious_stew").getOffer(ctx);
        check(stew != null && stew.getResult().is(Items.SUSPICIOUS_STEW) && stew.getResult().has(DataComponents.SUSPICIOUS_STEW_EFFECTS), "farmer stew");
        expect(trade(level, "librarian/5/emerald_red_candle").getOffer(ctx), Items.EMERALD, 3, Items.RED_CANDLE, 12, 30, 0.05F, "librarian candle");
        MerchantOffer sword = trade(level, "weaponsmith/1/emerald_enchanted_iron_sword").getOffer(ctx);
        check(sword != null && sword.getResult().is(Items.IRON_SWORD) && sword.getMaxUses() == 12 && Mth.equal(sword.getPriceMultiplier(), 0.2F),
            "weaponsmith sword " + (sword == null ? null : describe(sword)));
        MerchantOffer helmet = trade(level, "leatherworker/5/emerald_dyed_leather_helmet").getOffer(ctx);
        check(helmet != null && helmet.getXp() == 5 && helmet.getResult().has(DataComponents.DYED_COLOR), "leatherworker helmet " + (helmet == null ? null : describe(helmet)));
        expect(trade(level, "cartographer/4/emerald_white_banner").getOffer(ctx), Items.EMERALD, 2, Items.WHITE_BANNER, 12, 15, 0.05F, "banner");
        helper.succeed();
    }

    /** Native dye mixing: 1 + binomial(2, 0.75) uniform dyes (vbparity:sum, vbparity:set_random_dyes). */
    @GameTest(template = T)
    public static void village_trade_dyes_native(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Villager v = noAiVillager(helper, 4.5, 4.5, VillagerProfession.LEATHERWORKER, 1);
        for (long seed = 0; seed < 50; seed++) {
            MerchantOffer offer = trade(level, "leatherworker/1/emerald_dyed_leather_leggings").getOffer(context(level, v, RandomSource.create(seed)));
            RandomSource r = RandomSource.create(seed);
            int n = 1;
            for (int i = 0; i < 2; i++) {
                if (r.nextFloat() < 0.75F) {
                    n++;
                }
            }
            List<net.minecraft.world.item.DyeColor> dyes = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                dyes.add(net.minecraft.Util.getRandom(net.minecraft.world.item.DyeColor.values(), r));
            }
            ItemStack expected = VillageFunctions.SetRandomDyes.applyDyes(new ItemStack(Items.LEATHER_LEGGINGS), dyes);
            check(offer != null && offer.getResult().get(DataComponents.DYED_COLOR).rgb() == expected.get(DataComponents.DYED_COLOR).rgb(),
                "seed " + seed + ": " + (offer == null ? null : offer.getResult().get(DataComponents.DYED_COLOR)) + " vs native " + dyes);
        }
        helper.succeed();
    }

    /** Fisherman boats per villager type (the villager/variant merchant predicate). */
    @GameTest(template = T)
    public static void village_trade_type_predicate(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Villager plains = noAiVillager(helper, 4.5, 4.5, VillagerProfession.FISHERMAN, 5);
        plains.setVillagerData(plains.getVillagerData().setType(VillagerType.PLAINS));
        Villager swamp = noAiVillager(helper, 5.5, 4.5, VillagerProfession.FISHERMAN, 5);
        swamp.setVillagerData(swamp.getVillagerData().setType(VillagerType.SWAMP));
        LootContext p = context(level, plains, RandomSource.create(1L));
        LootContext s = context(level, swamp, RandomSource.create(1L));
        check(trade(level, "fisherman/5/oak_boat_emerald").getOffer(p) != null, "plains fisherman does not buy oak boats");
        check(trade(level, "fisherman/5/dark_oak_boat_emerald").getOffer(p) == null, "plains fisherman buys dark oak boats");
        check(trade(level, "fisherman/5/dark_oak_boat_emerald").getOffer(s) != null, "swamp fisherman does not buy dark oak boats");
        check(trade(level, "cartographer/2/emerald_and_compass_village_plains_map").getOffer(p) == null, "plains cartographer sells a plains map");
        helper.succeed();
    }

    private static void resetSequence(ServerLevel level, String id) {
        level.getServer().overworld().getRandomSequences().reset(ResourceLocation.withDefaultNamespace(id));
    }

    /** Independent native draw: the trade set's pool (tag order, then other mods' listings) from a fresh sequence. */
    private static List<String> simulate(ServerLevel level, Villager v, String setId, List<VillagerTrades.ItemListing> extras) {
        NativeTradeSet set = tradeSet(level, setId);
        return simulate(level, v, setId, extras, new RandomSequence(level.getServer().overworld().getSeed(), set.randomSequence().orElseThrow()).random());
    }

    private static List<String> simulate(ServerLevel level, Villager v, String setId, List<VillagerTrades.ItemListing> extras, RandomSource random) {
        NativeTradeSet set = tradeSet(level, setId);
        LootContext ctx = context(level, v, random);
        int amount = set.amount().getInt(ctx);
        List<Object> pool = new ArrayList<>(ids(set));
        pool.addAll(extras);
        List<String> out = new ArrayList<>();
        int found = 0;
        while (found < amount && !pool.isEmpty()) {
            Object e = pool.remove(random.nextInt(pool.size()));
            MerchantOffer offer = e instanceof String id ? trade(level, id).getOffer(ctx) : ((VillagerTrades.ItemListing) e).getOffer(v, random);
            if (offer != null) {
                out.add(describe(offer));
                found++;
            }
        }
        return out;
    }

    private static List<String> offers(Villager v) {
        List<String> out = new ArrayList<>();
        for (MerchantOffer o : v.getOffers()) {
            out.add(describe(o));
        }
        return out;
    }

    /** Offers equal native's draw from the per-world sequence (librarian, leatherworker, fletcher, farmer, armorer). */
    @GameTest(template = T)
    public static void village_trades_from_world_sequences(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Object[][] cases = {{VillagerProfession.LIBRARIAN, 1, "librarian"}, {VillagerProfession.LEATHERWORKER, 1, "leatherworker"},
            {VillagerProfession.FLETCHER, 5, "fletcher"}, {VillagerProfession.FARMER, 4, "farmer"}, {VillagerProfession.ARMORER, 1, "armorer"},
            {VillagerProfession.LIBRARIAN, 5, "librarian"}};
        for (Object[] c : cases) {
            VillagerProfession prof = (VillagerProfession) c[0];
            int lvl = (Integer) c[1];
            String setId = NativeVillagerTrades.tradeSetKey(level, prof, lvl).location().getPath();
            resetSequence(level, "trade_set/" + c[2] + "/level_" + lvl);
            Villager probe = noAiVillager(helper, 4.5, 4.5, prof, lvl);
            List<String> expected = simulate(level, probe, setId, List.of());
            resetSequence(level, "trade_set/" + c[2] + "/level_" + lvl);
            Villager v = noAiVillager(helper, 4.5, 4.5, prof, lvl);
            v.setOffers(new MerchantOffers());
            invoke(v, Villager.class, "updateTrades", new Class<?>[0]);
            List<String> actual = offers(v);
            check(!actual.isEmpty() && actual.equals(expected), c[2] + " level " + lvl + " offers differ from native:\n  " + actual + "\nnative:\n  " + expected);
            probe.discard();
            v.discard();
        }
        if (level.enabledFeatures().contains(net.minecraft.world.flag.FeatureFlags.TRADE_REBALANCE)) {
            check(NativeVillagerTrades.tradeSetKey(level, VillagerProfession.ARMORER, 1).location().getPath().equals("trade_rebalance/armorer/level_1"),
                "the trade_rebalance experiment does not swap the armorer's trades");
            check(ids(tradeSet(level, "trade_rebalance/armorer/level_1")).contains("armorer/1/iron_ingot_emerald"), "rebalanced armorer pool");
        }
        helper.succeed();
    }

    @GameTest(template = T)
    public static void village_trades_other_mod_listings(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        VillagerTrades.ItemListing extra = new BasicItemListing(1, new ItemStack(Items.DIAMOND), 7, 3);
        NativeVillagerTrades.setExtras(VillagerProfession.MASON, 3, List.of(extra));
        Villager v = noAiVillager(helper, 4.5, 4.5, VillagerProfession.MASON, 3);
        try {
            resetSequence(level, "trade_set/mason/level_3");
            RandomSource mirror = new RandomSequence(level.getServer().overworld().getSeed(), ResourceLocation.withDefaultNamespace("trade_set/mason/level_3")).random();
            boolean seen = false;
            for (int i = 0; i < 16; i++) {
                List<String> expected = simulate(level, v, "mason/level_3", List.of(extra), mirror);
                v.setOffers(new MerchantOffers());
                invoke(v, Villager.class, "updateTrades", new Class<?>[0]);
                List<String> actual = offers(v);
                check(actual.equals(expected), "mason level 3 with another mod's listing, round " + i + ": " + actual + " native: " + expected);
                seen |= actual.stream().anyMatch(o -> o.contains("diamond"));
            }
            check(seen, "the other mod's listing never joined the pool");
        } finally {
            NativeVillagerTrades.setExtras(VillagerProfession.MASON, 3, List.of());
            v.discard();
        }
        helper.succeed();
    }

    @GameTest(template = T)
    public static void village_trades_switch_off(GameTestHelper helper) {
        withSwitch(ParityConfig.NATIVE_VILLAGER_TRADES, false, () -> {
            Villager v = noAiVillager(helper, 4.5, 4.5, VillagerProfession.LIBRARIAN, 5);
            v.setOffers(new MerchantOffers());
            invoke(v, Villager.class, "updateTrades", new Class<?>[0]);
            check(v.getOffers().stream().anyMatch(o -> o.getResult().is(Items.NAME_TAG)), "1.21.1 master librarian sells a name tag: " + offers(v));
            v.discard();
        });
        Villager v = noAiVillager(helper, 4.5, 4.5, VillagerProfession.LIBRARIAN, 5);
        v.setOffers(new MerchantOffers());
        invoke(v, Villager.class, "updateTrades", new Class<?>[0]);
        check(v.getOffers().stream().anyMatch(o -> o.getResult().is(Items.RED_CANDLE)) && v.getOffers().stream().anyMatch(o -> o.getResult().is(Items.YELLOW_CANDLE))
            && v.getOffers().stream().noneMatch(o -> o.getResult().is(Items.NAME_TAG)),
            "native master librarian sells candles: " + offers(v));
        helper.succeed();
    }

    // ------------------------------------------------------------------------------------------------ PAS-VT-05, 06

    private static boolean restocksAcrossFirstDay(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long oldTime = level.getDayTime();
        Villager v = noAiVillager(helper, 4.5, 4.5, VillagerProfession.MASON, 1);
        v.getOffers().get(0).increaseUses();
        v.restock();
        v.restock();
        v.getOffers().get(0).increaseUses();
        try {
            level.setDayTime(5000L);
            v.shouldRestock();
            level.setDayTime(24000L + 5000L);
            return v.shouldRestock();
        } finally {
            level.setDayTime(oldTime);
            v.discard();
        }
    }

    /** Native's day counter starts at 0, so crossing into day 1 is not a new restock day (only the 12000-tick rule). */
    @GameTest(template = T)
    public static void village_restock_first_day(GameTestHelper helper) {
        check(!restocksAcrossFirstDay(helper), "crossing the world's first day reset the restock count");
        withSwitch(ParityConfig.NATIVE_VILLAGER_TRADES, false, () -> check(restocksAcrossFirstDay(helper), "1.21.1 resets on the first day boundary"));
        helper.succeed();
    }

    private static boolean stillValidAt(GameTestHelper helper, double distance, boolean dead) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.moveTo(helper.absoluteVec(new Vec3(1.5, 2, 1.5)));
        Villager v = noAiVillager(helper, 1.5 + distance, 1.5, VillagerProfession.MASON, 1);
        v.setTradingPlayer(player);
        MerchantMenu menu = new MerchantMenu(1, player.getInventory(), v);
        if (dead) {
            v.discard();
        }
        boolean valid = menu.stillValid(player);
        v.setTradingPlayer(null);
        v.discard();
        return valid;
    }

    @GameTest(template = T)
    public static void village_merchant_range(GameTestHelper helper) {
        check(stillValidAt(helper, 2.0, false), "trading 2 blocks away is not valid");
        check(!stillValidAt(helper, 12.0, false), "the trading screen stays open 12 blocks away");
        check(!stillValidAt(helper, 2.0, true), "the trading screen stays open for a removed villager");
        withSwitch(ParityConfig.NATIVE_MERCHANT_RANGE, false, () -> check(stillValidAt(helper, 12.0, false), "1.21.1 trades at any distance"));
        helper.succeed();
    }

    // ------------------------------------------------------------------------------------------------ PAS-RD-01

    /** Native findRandomSpawnPos with its own world checks, on the given random. */
    private static BlockPos nativeFind(ServerLevel level, BlockPos center, int cooldown, RandomSource random, int maxTries) {
        int secondsRemaining = cooldown / 20;
        float howFar = 0.22F * secondsRemaining - 0.24F;
        BlockPos.MutableBlockPos spawnPos = new BlockPos.MutableBlockPos();
        float startAngle = random.nextFloat() * (float) (Math.PI * 2);
        SpawnPlacementType placement = SpawnPlacements.getPlacementType(EntityType.RAVAGER);
        for (int i = 0; i < maxTries; i++) {
            float angle = startAngle + (float) Math.PI * i / 8.0F;
            int x = center.getX() + Mth.floor(Mth.cos(angle) * 32.0F * howFar) + random.nextInt(3) * Mth.floor(howFar);
            int z = center.getZ() + Mth.floor(Mth.sin(angle) * 32.0F * howFar) + random.nextInt(3) * Mth.floor(howFar);
            int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
            if (Mth.abs(y - center.getY()) <= 96) {
                spawnPos.set(x, y, z);
                if ((!level.isVillage(spawnPos) || secondsRemaining <= 7)
                    && level.hasChunksAt(x - 10, z - 10, x + 10, z + 10) && level.isPositionEntityTicking(spawnPos)
                    && (placement.isSpawnPositionOk(level, spawnPos, EntityType.RAVAGER)
                        || level.getBlockState(spawnPos.below()).is(Blocks.SNOW) && level.getBlockState(spawnPos).isAir())) {
                    return spawnPos.immutable();
                }
            }
        }
        return null;
    }

    /**
     * Loads every chunk a findRandomSpawnPos(8) with this seed and cooldown can look at (each candidate column and the
     * 10-block margin hasChunksAt checks), so neither the raid nor the native mirror loads a chunk mid-search. A load
     * inside getHeight runs queued chunk-ticket work, which can change what is loaded or entity-ticking between the two
     * searches and make them disagree for reasons that have nothing to do with the raid code.
     */
    private static void loadRaidSearchArea(ServerLevel level, BlockPos center, int cooldown, long seed, int maxTries) {
        RandomSource random = RandomSource.create(seed);
        int secondsRemaining = cooldown / 20;
        float howFar = 0.22F * secondsRemaining - 0.24F;
        float startAngle = random.nextFloat() * (float) (Math.PI * 2);
        for (int i = 0; i < maxTries; i++) {
            float angle = startAngle + (float) Math.PI * i / 8.0F;
            int x = center.getX() + Mth.floor(Mth.cos(angle) * 32.0F * howFar) + random.nextInt(3) * Mth.floor(howFar);
            int z = center.getZ() + Mth.floor(Mth.sin(angle) * 32.0F * howFar) + random.nextInt(3) * Mth.floor(howFar);
            for (int cx = (x - 10) >> 4; cx <= (x + 10) >> 4; cx++) {
                for (int cz = (z - 10) >> 4; cz <= (z + 10) >> 4; cz++) {
                    level.getChunk(cx, cz);
                }
            }
        }
    }

    @GameTest(template = T)
    public static void village_raid_spawn_positions(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = helper.absolutePos(new BlockPos(12, 2, 12));
        for (int cooldown : new int[] {300, 200, 100, 40, 20, 0}) {
            for (long seed = 0; seed < 8; seed++) {
                loadRaidSearchArea(level, center, cooldown, seed, 8);
                Raid raid = new Raid(990000 + (int) seed, level, center);
                set(raid, Raid.class, "random", RandomSource.create(seed));
                set(raid, Raid.class, "raidCooldownTicks", cooldown);
                RandomSource mirror = RandomSource.create(seed);
                @SuppressWarnings("unchecked")
                Optional<BlockPos> got = (Optional<BlockPos>) invoke(raid, Raid.class, "getValidSpawnPos", new Class<?>[] {int.class}, 0);
                BlockPos expected = nativeFind(level, center, cooldown, mirror, 8);
                check(got.map(BlockPos::immutable).equals(Optional.ofNullable(expected)),
                    "cooldown " + cooldown + " seed " + seed + ": " + got + ", native " + expected);
                RandomSource after = (RandomSource) get(raid, Raid.class, "random");
                check(after.nextLong() == mirror.nextLong(), "cooldown " + cooldown + " seed " + seed + ": raid random drew differently from native");
            }
        }
        helper.succeed();
    }

    /** With no spot anywhere, native gives up after the sixth findRandomSpawnPos(20) call (attempt > 5). */
    @GameTest(template = T)
    public static void village_raid_gives_up_after_six(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = helper.absolutePos(new BlockPos(12, 120, 12));
        level.setBlockAndUpdate(center, Blocks.BELL.defaultBlockState());
        helper.runAfterDelay(2, () -> level.getPoiManager().take(p -> p.is(PoiTypes.MEETING), (t, p) -> p.equals(center), center, 1));
        helper.runAfterDelay(20, () -> {
            check(level.isVillage(center), "the bell does not make a village (poi " + level.getPoiManager().existsAtPosition(PoiTypes.MEETING, center)
                + ", sections " + level.sectionsToVillage(net.minecraft.core.SectionPos.of(center)) + ")");
            Raid raid = new Raid(990100, level, center);
            set(raid, Raid.class, "random", RandomSource.create(7L));
            set(raid, Raid.class, "raidCooldownTicks", 0);
            raid.tick();
            check(raid.isStopped(), "the raid did not stop");
            RandomSource mirror = RandomSource.create(7L);
            for (int call = 0; call < 6; call++) {
                nativeFind(level, center, 0, mirror, 20);
            }
            RandomSource after = (RandomSource) get(raid, Raid.class, "random");
            check(after.nextLong() == mirror.nextLong(), "the raid did not make six native spawn searches before giving up");
            level.setBlockAndUpdate(center, Blocks.AIR.defaultBlockState());
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------------------------------------ PAS-RD-02, 03

    private static Raid raidAt(GameTestHelper helper, int id, BlockPos rel) {
        return new Raid(id, helper.getLevel(), helper.absolutePos(rel));
    }

    @GameTest(template = T, timeoutTicks = 600)
    public static void village_raid_banner_pickup(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Raid raid = raidAt(helper, 990200, new BlockPos(4, 1, 4));
        Pillager pillager = helper.spawn(EntityType.PILLAGER, new Vec3(4.5, 2, 4.5));
        pillager.setCurrentRaid(raid);
        pillager.setWave(1);
        // An unreachable banner (in a sealed glass box): native skips it, 1.21.1 walks at it.
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = 0; dy <= 2; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    helper.setBlock(new BlockPos(10 + dx, 2 + dy, 4 + dz), Blocks.GLASS);
                }
            }
        }
        helper.setBlock(new BlockPos(10, 3, 4), Blocks.AIR);
        ItemEntity boxed = new ItemEntity(level, helper.absoluteVec(new Vec3(10.5, 3, 4.5)).x, helper.absoluteVec(new Vec3(10.5, 3, 4.5)).y,
            helper.absoluteVec(new Vec3(10.5, 3, 4.5)).z, Raid.getLeaderBannerInstance(level.registryAccess().lookupOrThrow(Registries.BANNER_PATTERN)));
        boxed.setNoPickUpDelay();
        level.addFreshEntity(boxed);
        Raider.ObtainRaidLeaderBannerGoal<Pillager> goal = pillager.new ObtainRaidLeaderBannerGoal<>(pillager);
        check(!goal.canUse(), "the raider goes for an unreachable banner");
        boxed.discard();
        // A reachable banner 21 blocks away (beyond 1.21.1's 16, within the pillager's follow range 32) is pursued and picked up.
        pillager.moveTo(helper.absoluteVec(new Vec3(4.5, 2, 1.5)));
        helper.runAfterDelay(10, () -> {
            Vec3 far = helper.absoluteVec(new Vec3(4.5, 2, 22.5));
            ItemEntity banner = new ItemEntity(level, far.x, far.y, far.z, Raid.getLeaderBannerInstance(level.registryAccess().lookupOrThrow(Registries.BANNER_PATTERN)));
            banner.setNoPickUpDelay();
            banner.setDeltaMovement(Vec3.ZERO);
            level.addFreshEntity(banner);
            Raider.ObtainRaidLeaderBannerGoal<Pillager> fresh = pillager.new ObtainRaidLeaderBannerGoal<>(pillager);
            withSwitch(ParityConfig.NATIVE_RAID_BANNER_PICKUP, false, () -> check(pillager.distanceTo(banner) < 16.0 || !fresh.canUse(), "1.21.1 searches only 16 blocks"));
            check(fresh.canUse(), "a reachable banner " + pillager.distanceTo(banner) + " blocks away is not pursued (onGround " + pillager.onGround() + ")");
            // Native keeps pursuing while the path runs, and picks up the pursued banner within 1.414.
            fresh.start();
            check(fresh.canContinueToUse(), "the pursuit stops at once");
            banner.moveTo(pillager.getX() + 1.0, pillager.getY(), pillager.getZ());
            fresh.tick();
            check(pillager.isCaptain() || OminousBanners.isOminous(pillager.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD),
                level.registryAccess().lookupOrThrow(Registries.BANNER_PATTERN)), "the pursued banner 1 block away was not picked up");
            check(banner.isRemoved(), "the banner item is still there");
            fresh.stop();
            helper.succeed();
        });
    }

    @GameTest(template = T)
    public static void village_raid_leader_cleanup(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Raid raid = raidAt(helper, 990300, new BlockPos(4, 1, 300));
        Pillager pillager = helper.spawn(EntityType.PILLAGER, new Vec3(4.5, 2, 4.5));
        pillager.setNoAi(true);
        raid.joinRaid(1, pillager, null, false);
        raid.setLeader(1, pillager);
        pillager.setPatrolLeader(true);
        invoke(raid, Raid.class, "updateRaiders", new Class<?>[0]);
        check(raid.getLeader(1) == null, "a captain removed for distance is still the wave's leader");
        Raid old = raidAt(helper, 990301, new BlockPos(4, 1, 300));
        Pillager p2 = helper.spawn(EntityType.PILLAGER, new Vec3(5.5, 2, 4.5));
        p2.setNoAi(true);
        withSwitch(ParityConfig.NATIVE_RAID_LEADER_CLEANUP, false, () -> {
            old.joinRaid(1, p2, null, false);
            old.setLeader(1, p2);
            p2.setPatrolLeader(true);
            invoke(old, Raid.class, "updateRaiders", new Class<?>[0]);
            check(old.getLeader(1) == p2, "1.21.1 keeps the leader");
        });
        helper.succeed();
    }

    // ------------------------------------------------------------------------------------------------ PAS-RD-08, 09

    @GameTest(template = T)
    public static void village_ominous_items(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var patterns = level.registryAccess().lookupOrThrow(Registries.BANNER_PATTERN);
        ItemStack banner = Raid.getLeaderBannerInstance(patterns);
        check(banner.get(DataComponents.RARITY) == Rarity.UNCOMMON, "ominous banner rarity " + banner.get(DataComponents.RARITY));
        check(banner.get(DataComponents.ITEM_NAME).equals(Component.translatable("block.minecraft.ominous_banner")), "ominous banner name " + banner.get(DataComponents.ITEM_NAME));
        check(new ItemStack(Items.OMINOUS_BOTTLE).getRarity() == Rarity.UNCOMMON, "ominous bottle is " + new ItemStack(Items.OMINOUS_BOTTLE).getRarity());
        ItemStack legacy = OminousBanners.toLegacy(banner);
        check(legacy.get(DataComponents.ITEM_NAME).getStyle().getColor() != null, "legacy banner is not gold");
        // A captain loaded with a 1.21.1 banner is still a captain, and wears the native banner after loading.
        Pillager p = helper.spawn(EntityType.PILLAGER, new Vec3(4.5, 2, 4.5));
        p.setNoAi(true);
        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, legacy);
        p.setPatrolLeader(true);
        check(p.isCaptain(), "a raider wearing the 1.21.1 banner is not a captain");
        CompoundTag tag = new CompoundTag();
        p.saveWithoutId(tag);
        p.load(tag);
        check(ItemStack.matches(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD), banner), "the 1.21.1 banner was not migrated on load");
        withSwitch(ParityConfig.NATIVE_OMINOUS_ITEMS, false, () -> {
            ItemStack old = Raid.getLeaderBannerInstance(patterns);
            check(old.get(DataComponents.RARITY) == Rarity.COMMON && old.get(DataComponents.ITEM_NAME).getStyle().getColor() != null, "1.21.1 banner is gold and common");
            check(p.isCaptain(), "with the switch off, a raider wearing the native banner is not a captain");
        });
        p.discard();
        helper.succeed();
    }

    // ------------------------------------------------------------------------------------------------ PAS-RD-04, 07

    private static WanderingTraderSpawner spawner(ServerLevel level, long seed) {
        WanderingTraderSpawner s = new WanderingTraderSpawner((ServerLevelData) level.getLevelData());
        set(s, WanderingTraderSpawner.class, "random", RandomSource.create(seed));
        return s;
    }

    /** Spawn spots in short grass are found on the motion-blocking heightmap. */
    @GameTest(template = T)
    public static void village_trader_spawn_heightmap(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // Above the test's barrier ceiling, so the patch is the top of its columns.
        for (int x = 2; x <= 22; x++) {
            for (int z = 2; z <= 22; z++) {
                level.setBlock(helper.absolutePos(new BlockPos(x, 40, z)), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                level.setBlock(helper.absolutePos(new BlockPos(x, 41, z)), Blocks.SHORT_GRASS.defaultBlockState(), 2);
            }
        }
        BlockPos center = helper.absolutePos(new BlockPos(12, 41, 12));
        try {
            Object found = invoke(spawner(level, 3L), WanderingTraderSpawner.class, "findSpawnPositionNear",
                new Class<?>[] {net.minecraft.world.level.LevelReader.class, BlockPos.class, int.class}, level, center, 4);
            check(found instanceof BlockPos pos && pos.getY() == center.getY(), "no spawn spot in short grass: " + found + " (heights "
                + level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, center.getX(), center.getZ()) + "/"
                + level.getHeight(Heightmap.Types.WORLD_SURFACE, center.getX(), center.getZ()) + " center " + center.getY() + ")");
            withSwitch(ParityConfig.NATIVE_WANDERING_TRADER_SPAWN, false, () -> {
                Object old = invoke(spawner(level, 3L), WanderingTraderSpawner.class, "findSpawnPositionNear",
                    new Class<?>[] {net.minecraft.world.level.LevelReader.class, BlockPos.class, int.class}, level, center, 4);
                check(old == null, "1.21.1 finds a spot on top of the grass: " + old);
            });
        } finally {
            for (int x = 2; x <= 22; x++) {
                for (int z = 2; z <= 22; z++) {
                    level.setBlock(helper.absolutePos(new BlockPos(x, 41, z)), Blocks.AIR.defaultBlockState(), 2);
                    level.setBlock(helper.absolutePos(new BlockPos(x, 40, z)), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = T)
    public static void village_trader_spawner_saves_resets(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerLevelData data = (ServerLevelData) level.getLevelData();
        int oldDelay = data.getWanderingTraderSpawnDelay();
        int oldChance = data.getWanderingTraderSpawnChance();
        try {
            for (boolean on : new boolean[] {true, false}) {
                withSwitch(ParityConfig.NATIVE_WANDERING_TRADER_SPAWN, on, () -> {
                    WanderingTraderSpawner s = spawner(level, 11L);
                    set(s, WanderingTraderSpawner.class, "tickDelay", 1);
                    set(s, WanderingTraderSpawner.class, "spawnDelay", 600);
                    set(s, WanderingTraderSpawner.class, "spawnChance", 100);
                    int spawned = s.tick(level, true, true);
                    int delay = data.getWanderingTraderSpawnDelay();
                    check(on ? delay == 24000 : delay == -600, (on ? "native" : "1.21.1") + " saved delay " + delay);
                    if (spawned == 1) {
                        int chance = data.getWanderingTraderSpawnChance();
                        check(on ? chance == 25 : chance == 75, (on ? "native" : "1.21.1") + " saved chance after a spawn " + chance);
                    }
                });
            }
        } finally {
            data.setWanderingTraderSpawnDelay(oldDelay);
            data.setWanderingTraderSpawnChance(oldChance);
        }
        helper.succeed();
    }

    // ------------------------------------------------------------------------------------------------ PAS-RD-05, 06

    private static int attackGoals(TraderLlama llama) {
        int n = 0;
        for (WrappedGoal g : llama.targetSelector.getAvailableGoals()) {
            if (g.getGoal() instanceof NearestAttackableTargetGoal<?>) {
                n++;
            }
        }
        return n;
    }

    @GameTest(template = T, timeoutTicks = 200)
    public static void village_trader_llama_targets(GameTestHelper helper) {
        TraderLlama llama = helper.spawn(EntityType.TRADER_LLAMA, new Vec3(4.5, 2, 4.5));
        check(attackGoals(llama) == 3, "trader llama has " + attackGoals(llama) + " attack-target goals; native 3 (wolf, zombie, illager)");
        withSwitch(ParityConfig.NATIVE_TRADER_LLAMA_TARGETS, false, () -> {
            TraderLlama old = helper.spawn(EntityType.TRADER_LLAMA, new Vec3(8.5, 2, 4.5));
            check(attackGoals(old) == 1, "1.21.1 trader llama attacks only wolves");
            old.discard();
        });
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new Vec3(7.5, 2, 4.5));
        zombie.setNoAi(true);
        zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        helper.succeedWhen(() -> check(llama.getTarget() == zombie, "trader llama does not target the zombie"));
    }

    @GameTest(template = T)
    public static void village_trader_llama_persistence(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        TraderLlama named = EntityType.TRADER_LLAMA.spawn(level, helper.absolutePos(new BlockPos(4, 2, 4)), MobSpawnType.SPAWN_EGG);
        named.setPersistenceRequired();
        named.setDespawnDelay(1);
        TraderLlama other = EntityType.TRADER_LLAMA.spawn(level, helper.absolutePos(new BlockPos(8, 2, 4)), MobSpawnType.SPAWN_EGG);
        Llama foal = (Llama) named.getBreedOffspring(level, other);
        check(foal != null && foal.isPersistenceRequired(), "a bred trader llama foal is not persistent");
        helper.runAfterDelay(3, () -> {
            check(!named.isRemoved(), "a name-tagged trader llama despawned");
            withSwitch(ParityConfig.NATIVE_TRADER_LLAMA_PERSISTENCE, false, () -> {
                Llama oldFoal = (Llama) named.getBreedOffspring(level, other);
                check(oldFoal != null && !oldFoal.isPersistenceRequired(), "1.21.1 foal is not persistent");
            });
            named.discard();
            other.discard();
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------------------------------------ PAS-GW-16 (d)

    /** Records the draws of the level random during the call. */
    static final class CountingRandom extends net.minecraft.world.level.levelgen.LegacyRandomSource {
        final List<Float> floats = new ArrayList<>();

        CountingRandom(long seed) {
            super(seed);
        }

        @Override
        public float nextFloat() {
            float f = super.nextFloat();
            this.floats.add(f);
            return f;
        }
    }

    static final class TestGolemStroll extends GolemRandomStrollInVillageGoal {
        TestGolemStroll(net.minecraft.world.entity.PathfinderMob mob) {
            super(mob, 0.6);
        }

        Vec3 position() {
            return this.getPosition();
        }
    }

    /**
     * Native draws the 0.3 test first and the 0.7 test only when the first misses; with no village around the search
     * itself draws nothing from the level random, so a 0.3 hit draws one float natively and two in 1.21.1.
     */
    @GameTest(template = T)
    public static void village_golem_stroll_rng(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        IronGolem golem = helper.spawn(EntityType.IRON_GOLEM, new Vec3(12.5, 2, 12.5));
        golem.setNoAi(true);
        TestGolemStroll goal = new TestGolemStroll(golem);
        Object old = get(level, net.minecraft.world.level.Level.class, "random");
        int hits = 0;
        try {
            for (long i = 0; i < 60; i++) {
                long seed = i * 0x9E3779B97F4A7C15L;
                CountingRandom r = new CountingRandom(seed);
                set(level, net.minecraft.world.level.Level.class, "random", r);
                goal.position();
                boolean hit = new net.minecraft.world.level.levelgen.LegacyRandomSource(seed).nextFloat() < 0.3F;
                int expected = hit ? 1 : 2;
                hits += hit ? 1 : 0;
                check(r.floats.size() == expected, "seed " + seed + ": " + r.floats.size() + " level-random floats, native " + expected);
            }
        } finally {
            set(level, net.minecraft.world.level.Level.class, "random", old);
        }
        check(hits > 0, "no seed hit the 0.3 branch");
        withSwitch(ParityConfig.NATIVE_GOLEM_STROLL_RNG, false, () -> {
            CountingRandom r = new CountingRandom(0L);
            set(level, net.minecraft.world.level.Level.class, "random", r);
            try {
                goal.position();
            } finally {
                set(level, net.minecraft.world.level.Level.class, "random", old);
            }
            check(r.floats.size() == 2, "1.21.1 draws two floats first");
        });
        golem.discard();
        helper.succeed();
    }
}
