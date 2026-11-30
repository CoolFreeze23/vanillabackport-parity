package com.coolfreeze23.vbparity.sweep.mobs;

import com.coolfreeze23.vbparity.animals.tame.CollarTags;
import com.coolfreeze23.vbparity.animals.water.SalmonSize;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import com.coolfreeze23.vbparity.systems.component.type.VariantComponents;
import com.coolfreeze23.vbparity.vblocks.BlockInteractLoot;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.ShearsDispenseItemBehavior;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Dolphin;
import net.minecraft.world.entity.animal.Salmon;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.effects.ExplodeEffect;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The v-sweep mobs items: salmon size component, native shearing, water babies leaving small boats, collar dye components, potion names, explosion block particles. */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class SweepMobsGameTests {
    private static final String T = "flora_empty";
    private static final AtomicReference<ItemStack> HIVE_TOOL_SEEN = new AtomicReference<>();
    private static volatile boolean watchingHoneycomb;

    static {
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent event) -> {
            if (watchingHoneycomb && event.getEntity() instanceof ItemEntity item && item.getItem().is(Items.HONEYCOMB)) {
                ItemStack tool = BlockInteractLoot.HIVE_TOOL.get();
                HIVE_TOOL_SEEN.set(tool == null ? ItemStack.EMPTY : tool.copy());
            }
        });
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static <R> R with(ModConfigSpec.BooleanValue sw, boolean on, Supplier<R> body) {
        boolean previous = sw.get();
        sw.set(on);
        try {
            return body.get();
        } finally {
            sw.set(previous);
        }
    }

    private static void run(ModConfigSpec.BooleanValue sw, boolean on, Runnable body) {
        with(sw, on, () -> {
            body.run();
            return null;
        });
    }

    private static <E extends Mob> E still(GameTestHelper helper, EntityType<E> type, BlockPos pos) {
        E mob = helper.spawnWithNoFreeWill(type, pos);
        mob.setPersistenceRequired();
        return mob;
    }

    private static List<ItemEntity> items(GameTestHelper helper, Item item) {
        AABB box = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(16.0);
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, box, e -> e.getItem().is(item));
    }

    private static void clearItems(GameTestHelper helper) {
        AABB box = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(16.0);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, box, e -> true).forEach(ItemEntity::discard);
    }

    // ---- salmon/size ----

    @GameTest(template = T)
    public static void sweep_mobs_salmon_size_component(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        check(NativeComponents.active(VariantComponents.SALMON_SIZE) != null, "salmon/size component is registered");
        run(ParityConfig.NATIVE_SALMON_SIZES, true, () -> {
            Salmon salmon = still(helper, EntityType.SALMON, new BlockPos(4, 2, 4));
            ((SalmonSize.Holder) salmon).vbp$setSize(SalmonSize.LARGE);
            ItemStack bucket = new ItemStack(Items.SALMON_BUCKET);
            salmon.saveToBucketTag(bucket);
            check(bucket.get(VariantComponents.SALMON_SIZE) == VariantComponents.SalmonSize.LARGE, "bucket has salmon/size=large, got " + bucket.get(VariantComponents.SALMON_SIZE));
            check(!bucket.getOrDefault(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY).copyTag().contains("type"),
                "native bucket entity data has no size key");
            salmon.discard();

            // Emptying the bucket: the spawn rolls a size, then the stack's component sets it (native order).
            ServerPlayer player = helper.makeMockServerPlayerInLevel();
            BlockPos at = helper.absolutePos(new BlockPos(5, 2, 5));
            ((MobBucketItem) Items.SALMON_BUCKET).checkExtraContent(player, level, bucket, at);
            List<Salmon> released = level.getEntitiesOfClass(Salmon.class, new AABB(at).inflate(2.0));
            check(released.size() == 1 && SalmonSize.of(released.get(0)) == SalmonSize.LARGE, "released salmon is large: " + released.stream().map(SalmonSize::of).toList());
            check(VariantComponents.get(released.get(0), VariantComponents.SALMON_SIZE) == VariantComponents.SalmonSize.LARGE, "entity reports its salmon/size");
            released.forEach(Salmon::discard);

            // A spawn egg carrying the component.
            ItemStack egg = new ItemStack(Items.SALMON_SPAWN_EGG);
            egg.set(VariantComponents.SALMON_SIZE, VariantComponents.SalmonSize.SMALL);
            Salmon hatched = EntityType.SALMON.spawn(level, egg, null, helper.absolutePos(new BlockPos(3, 2, 3)), MobSpawnType.SPAWN_EGG, true, false);
            check(hatched != null && SalmonSize.of(hatched) == SalmonSize.SMALL, "spawn egg component gives a small salmon");
            check(Math.abs(hatched.getBbWidth() - 0.35F) < 1.0E-4, "small salmon box 0.35, got " + hatched.getBbWidth());
            hatched.discard();

            // Old buckets (size in the bucket entity data) still release their size.
            ItemStack old = new ItemStack(Items.SALMON_BUCKET);
            CustomData.update(DataComponents.BUCKET_ENTITY_DATA, old, tag -> tag.putString("type", "small"));
            ((MobBucketItem) Items.SALMON_BUCKET).checkExtraContent(player, level, old, at);
            List<Salmon> oldReleased = level.getEntitiesOfClass(Salmon.class, new AABB(at).inflate(2.0));
            check(oldReleased.size() == 1 && SalmonSize.of(oldReleased.get(0)) == SalmonSize.SMALL, "old bucket releases a small salmon");
            oldReleased.forEach(Salmon::discard);
            player.discard();
        });
        // Switch off (components): the 1.21.1 fallback keeps the size in the bucket entity data.
        run(ParityConfig.NATIVE_COMPONENTS, false, () -> run(ParityConfig.NATIVE_SALMON_SIZES, true, () -> {
            Salmon salmon = still(helper, EntityType.SALMON, new BlockPos(4, 2, 4));
            ((SalmonSize.Holder) salmon).vbp$setSize(SalmonSize.LARGE);
            ItemStack bucket = new ItemStack(Items.SALMON_BUCKET);
            salmon.saveToBucketTag(bucket);
            check(!bucket.has(VariantComponents.SALMON_SIZE), "components off: no salmon/size component");
            check("large".equals(bucket.getOrDefault(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY).copyTag().getString("type")),
                "components off: size in bucket entity data");
            salmon.discard();
        }));
        helper.succeed();
    }

    // ---- shearing ----

    private static long nextLongAfterFloats(long seed, int floats) {
        RandomSource random = RandomSource.create(seed);
        for (int i = 0; i < floats; i++) {
            random.nextFloat();
        }
        return random.nextLong();
    }

    @GameTest(template = T)
    public static void sweep_mobs_sheep_shears_once(GameTestHelper helper) {
        for (boolean on : new boolean[] {true, false}) {
            run(ParityConfig.NATIVE_SHEAR_FLOW, on, () -> {
                clearItems(helper);
                ServerPlayer player = helper.makeMockServerPlayerInLevel();
                player.setGameMode(GameType.SURVIVAL);
                Sheep sheep = still(helper, EntityType.SHEEP, new BlockPos(4, 2, 4));
                ItemStack shears = new ItemStack(Items.SHEARS);
                player.setItemInHand(InteractionHand.MAIN_HAND, shears);
                long seed = 0x5EEDL;
                sheep.getRandom().setSeed(seed);
                shears.interactLivingEntity(player, sheep, InteractionHand.MAIN_HAND);
                check(sheep.isSheared(), "sheep is sheared (switch " + on + ")");
                int wool = items(helper, Items.WHITE_WOOL).size();
                check(wool >= 1, "wool dropped (switch " + on + ")");
                long expected = nextLongAfterFloats(seed, (on ? 5 : 10) * wool);
                check(sheep.getRandom().nextLong() == expected, "sheep random drew " + (on ? 5 : 10) + " floats per wool item (switch " + on + ", " + wool + " wool)");
                check(shears.getDamageValue() == 1, "shears took 1 damage");
                sheep.discard();
                player.discard();
                clearItems(helper);
            });
        }
        // The dispenser path.
        run(ParityConfig.NATIVE_SHEAR_FLOW, true, () -> {
            Sheep sheep = still(helper, EntityType.SHEEP, new BlockPos(4, 2, 6));
            BlockPos dispenserPos = helper.absolutePos(new BlockPos(4, 2, 5));
            ServerLevel level = helper.getLevel();
            BlockState state = Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.SOUTH);
            level.setBlockAndUpdate(dispenserPos, state);
            DispenserBlockEntity dispenser = (DispenserBlockEntity) level.getBlockEntity(dispenserPos);
            long seed = 0xD15BL;
            sheep.getRandom().setSeed(seed);
            new ShearsDispenseItemBehavior().dispense(new BlockSource(level, dispenserPos, state, dispenser), new ItemStack(Items.SHEARS));
            check(sheep.isSheared(), "dispenser sheared the sheep");
            int wool = items(helper, Items.WHITE_WOOL).size();
            check(sheep.getRandom().nextLong() == nextLongAfterFloats(seed, 5 * wool), "dispenser: 5 floats per wool item (" + wool + ")");
            sheep.discard();
            clearItems(helper);
        });
        LootTable golemTable = helper.getLevel().getServer().reloadableRegistries()
            .getLootTable(com.coolfreeze23.vbparity.animals.ground.ShearingLoot.key("minecraft", "shearing/snow_golem"));
        check(golemTable != LootTable.EMPTY, "shearing/snow_golem loads");
        run(ParityConfig.NATIVE_SHEAR_FLOW, true, () -> {
            ServerPlayer player = helper.makeMockServerPlayerInLevel();
            net.minecraft.world.entity.animal.SnowGolem golem = still(helper, EntityType.SNOW_GOLEM, new BlockPos(6, 2, 6));
            ItemStack shears = new ItemStack(Items.SHEARS);
            player.setItemInHand(InteractionHand.MAIN_HAND, shears);
            shears.interactLivingEntity(player, golem, InteractionHand.MAIN_HAND);
            check(!golem.hasPumpkin() && items(helper, Items.CARVED_PUMPKIN).size() == 1, "snow golem drops one carved pumpkin");
            golem.discard();
            player.discard();
            clearItems(helper);
        });
        helper.succeed();
    }

    // ---- water babies leave a boat they outgrow ----

    @GameTest(template = T)
    public static void sweep_mobs_grown_dolphin_leaves_small_boat(GameTestHelper helper) {
        run(ParityConfig.NATIVE_WATER_CREATURE_BABIES, true, () -> {
            ServerLevel level = helper.getLevel();
            Boat small = new Boat(EntityType.BOAT, level) {
                @Override
                public boolean hasEnoughSpaceFor(net.minecraft.world.entity.Entity entity) {
                    return entity.getBbWidth() < 0.5F;
                }
            };
            Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 2, 4)));
            small.setPos(at);
            Dolphin dolphin = still(helper, EntityType.DOLPHIN, new BlockPos(4, 2, 4));
            dolphin.setBaby(true);
            check(dolphin.isBaby(), "baby dolphin");
            check(dolphin.startRiding(small, true), "baby rides the boat");
            dolphin.setBaby(false);
            check(!dolphin.isPassenger(), "grown dolphin climbs out of a boat too small for it");

            Boat normal = new Boat(EntityType.BOAT, level);
            normal.setPos(at);
            dolphin.setBaby(true);
            check(dolphin.startRiding(normal, true), "baby rides a normal boat");
            dolphin.setBaby(false);
            check(dolphin.isPassenger(), "a normal boat still fits a grown dolphin");
            dolphin.stopRiding();
            dolphin.discard();
        });
        helper.succeed();
    }

    // ---- collar dye component ----

    @SuppressWarnings("unchecked")
    private static void withItemTag(Item item, TagKey<Item> tag, Runnable body) {
        Holder.Reference<Item> holder = BuiltInRegistries.ITEM.wrapAsHolder(item) instanceof Holder.Reference<Item> r ? r : null;
        check(holder != null, "item holder");
        try {
            Field field = Holder.Reference.class.getDeclaredField("tags");
            field.setAccessible(true);
            Set<TagKey<Item>> previous = (Set<TagKey<Item>>) field.get(holder);
            Set<TagKey<Item>> bound = new HashSet<>(previous);
            bound.add(tag);
            field.set(holder, Set.copyOf(bound));
            try {
                body.run();
            } finally {
                field.set(holder, previous);
            }
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    @GameTest(template = T)
    public static void sweep_mobs_collar_dye_component(GameTestHelper helper) {
        for (boolean on : new boolean[] {true, false}) {
            run(ParityConfig.NATIVE_COLLAR_DYE_COMPONENT, on, () -> {
                ServerPlayer player = helper.makeMockServerPlayerInLevel();
                player.setGameMode(GameType.SURVIVAL);
                Wolf wolf = still(helper, EntityType.WOLF, new BlockPos(4, 2, 4));
                wolf.tame(player);
                Cat cat = still(helper, EntityType.CAT, new BlockPos(6, 2, 6));
                cat.tame(player);
                withItemTag(Items.STICK, CollarTags.WOLF_COLLAR_DYES, () -> {
                    ItemStack stick = new ItemStack(Items.STICK, 2);
                    stick.set(NativeComponents.DYE, DyeColor.LIME);
                    player.setItemInHand(InteractionHand.MAIN_HAND, stick);
                    wolf.mobInteract(player, InteractionHand.MAIN_HAND);
                    check((wolf.getCollarColor() == DyeColor.LIME) == on, "wolf collar " + wolf.getCollarColor() + " (switch " + on + ")");
                    check((stick.getCount() == 1) == on, "one stick used up (switch " + on + ")");
                });
                withItemTag(Items.STICK, CollarTags.CAT_COLLAR_DYES, () -> {
                    ItemStack stick = new ItemStack(Items.STICK, 2);
                    stick.set(NativeComponents.DYE, DyeColor.BLUE);
                    player.setItemInHand(InteractionHand.MAIN_HAND, stick);
                    cat.mobInteract(player, InteractionHand.MAIN_HAND);
                    check((cat.getCollarColor() == DyeColor.BLUE) == on, "cat collar " + cat.getCollarColor() + " (switch " + on + ")");
                });
                // A stick that is not in the tag never dyes.
                ItemStack plain = new ItemStack(Items.STICK);
                plain.set(NativeComponents.DYE, DyeColor.PINK);
                player.setItemInHand(InteractionHand.MAIN_HAND, plain);
                wolf.mobInteract(player, InteractionHand.MAIN_HAND);
                check(wolf.getCollarColor() != DyeColor.PINK, "untagged item does not dye");
                wolf.discard();
                cat.discard();
                player.discard();
            });
        }
        helper.succeed();
    }

    // ---- VP-ME07 ----

    private static ItemStack namedPotion(GameTestHelper helper, String name) {
        RegistryOps<JsonElement> ops = helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
        JsonElement json = JsonParser.parseString("{\"potion\":\"minecraft:water\"" + (name == null ? "" : ",\"custom_name\":\"" + name + "\"") + "}");
        PotionContents contents = PotionContents.CODEC.parse(ops, json).getOrThrow(e -> new GameTestAssertException("potion parse: " + e));
        ItemStack stack = new ItemStack(Items.POTION);
        stack.set(DataComponents.POTION_CONTENTS, contents);
        return stack;
    }

    @GameTest(template = T)
    public static void sweep_mobs_potion_custom_name_does_not_stack(GameTestHelper helper) {
        ItemStack a = namedPotion(helper, "a");
        ItemStack a2 = namedPotion(helper, "a");
        ItemStack b = namedPotion(helper, "b");
        ItemStack none = namedPotion(helper, null);
        ItemStack none2 = namedPotion(helper, null);
        check(!ItemStack.isSameItemSameComponents(a, b), "potions named a and b must not stack");
        check(!ItemStack.isSameItemSameComponents(a, none), "a named and an unnamed potion must not stack");
        check(ItemStack.isSameItemSameComponents(a, a2), "two potions named a stack");
        check(ItemStack.isSameItemSameComponents(none, none2), "two unnamed potions stack");
        check(a.get(DataComponents.POTION_CONTENTS).hashCode() == a2.get(DataComponents.POTION_CONTENTS).hashCode(), "equal potions hash alike");
        helper.succeed();
    }

    // ---- VP-EN10 ----

    @GameTest(template = T)
    public static void sweep_mobs_explosion_block_particles(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 c = Vec3.atCenterOf(helper.absolutePos(new BlockPos(4, 4, 4)));
        run(ParityConfig.NATIVE_EXPLOSION_BLOCK_PARTICLES, true, () -> {
            ExplosionBlockParticles.lastBlockCount = -1;
            level.explode(null, c.x, c.y, c.z, 2.0F, Level.ExplosionInteraction.NONE);
            check(ExplosionBlockParticles.lastBlockCount > 0, "a block-keeping explosion still counts its positions, got " + ExplosionBlockParticles.lastBlockCount);
            check(ExplosionBlockParticles.DEFAULT.equals(ExplosionBlockParticles.lastParticles), "ordinary explosion uses poof and smoke: " + ExplosionBlockParticles.lastParticles);
            check(ExplosionBlockParticles.PENDING.get() != null, "payload built");
            level.explode(null, null, null, c.x, c.y, c.z, 1.0F, false, Level.ExplosionInteraction.NONE,
                ParticleTypes.GUST_EMITTER_SMALL, ParticleTypes.GUST_EMITTER_LARGE, SoundEvents.WIND_CHARGE_BURST);
            check(ExplosionBlockParticles.lastParticles != null && ExplosionBlockParticles.lastParticles.isEmpty(), "a wind-charge style explosion has none");
            check(ExplosionBlockParticles.PENDING.get() == null, "no payload for an empty list");

            RegistryOps<JsonElement> ops = level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
            JsonElement json = JsonParser.parseString("{\"radius\":1.0,\"block_interaction\":\"none\","
                + "\"small_particle\":{\"type\":\"minecraft:gust_emitter_small\"},\"large_particle\":{\"type\":\"minecraft:gust_emitter_large\"},"
                + "\"sound\":\"minecraft:entity.wind_charge.wind_burst\",\"block_particles\":[{\"particle\":{\"type\":\"minecraft:flame\"},\"speed\":2.0,\"weight\":3}]}");
            ExplodeEffect effect = ExplodeEffect.CODEC.codec().parse(ops, json).getOrThrow(e -> new GameTestAssertException("explode effect parse: " + e));
            List<ExplosionBlockParticles.Info> list = ExplosionBlockParticles.of(effect);
            check(list.size() == 1 && list.get(0).particle().getType() == ParticleTypes.FLAME && list.get(0).speed() == 2.0F
                && list.get(0).scaling() == 1.0F && list.get(0).weight() == 3, "block_particles decoded: " + list);
            JsonElement back = ExplodeEffect.CODEC.codec().encodeStart(ops, effect).getOrThrow();
            check(back.getAsJsonObject().has("block_particles"), "block_particles written back: " + back);
            Sheep target = still(helper, EntityType.SHEEP, new BlockPos(2, 2, 2));
            effect.apply(level, 1, new EnchantedItemInUse(new ItemStack(Items.MACE), EquipmentSlot.MAINHAND, target), target, c);
            check(list.equals(ExplosionBlockParticles.lastParticles), "the effect's explosion uses its block_particles: " + ExplosionBlockParticles.lastParticles);
            check(ExplosionBlockParticles.CURRENT.get() == null, "no leftover particle state");
            target.discard();
        });
        run(ParityConfig.NATIVE_EXPLOSION_BLOCK_PARTICLES, false, () -> {
            level.explode(null, c.x, c.y, c.z, 2.0F, Level.ExplosionInteraction.NONE);
            check(ExplosionBlockParticles.PENDING.get() == null, "switch off: nothing is sent");
        });
        helper.succeed();
    }

    // ---- VP-TW17 ----

    @GameTest(template = T)
    public static void sweep_mobs_dispenser_hive_shears_tool(GameTestHelper helper) {
        check(ParityConfig.nativeHoneycombLoot(), "honeycomb loot switches on");
        ServerLevel level = helper.getLevel();
        BlockPos hivePos = helper.absolutePos(new BlockPos(4, 2, 4));
        level.setBlockAndUpdate(hivePos, Blocks.BEEHIVE.defaultBlockState().setValue(BeehiveBlock.HONEY_LEVEL, 5));
        BlockPos dispenserPos = helper.absolutePos(new BlockPos(4, 2, 3));
        BlockState state = Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.SOUTH);
        level.setBlockAndUpdate(dispenserPos, state);
        DispenserBlockEntity dispenser = (DispenserBlockEntity) level.getBlockEntity(dispenserPos);
        ItemStack shears = new ItemStack(Items.SHEARS);
        shears.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("hive tool"));
        HIVE_TOOL_SEEN.set(null);
        watchingHoneycomb = true;
        try {
            new ShearsDispenseItemBehavior().dispense(new BlockSource(level, dispenserPos, state, dispenser), shears);
        } finally {
            watchingHoneycomb = false;
        }
        check(level.getBlockState(hivePos).getValue(BeehiveBlock.HONEY_LEVEL) == 0, "hive harvested");
        ItemStack seen = HIVE_TOOL_SEEN.get();
        check(seen != null && seen.is(Items.SHEARS) && seen.has(DataComponents.CUSTOM_NAME), "harvest/beehive rolled with the dispensed shears as tool, got " + seen);
        clearItems(helper);
        helper.succeed();
    }
}
