package com.coolfreeze23.vbparity.animals.ground;

import static com.coolfreeze23.vbparity.animals.AnimalsTest.call;
import static com.coolfreeze23.vbparity.animals.AnimalsTest.check;
import static com.coolfreeze23.vbparity.animals.AnimalsTest.get;
import static com.coolfreeze23.vbparity.animals.AnimalsTest.run;
import static com.coolfreeze23.vbparity.animals.AnimalsTest.set;
import static com.coolfreeze23.vbparity.animals.AnimalsTest.with;

import com.coolfreeze23.vbparity.animals.AnimalsTest.RecordingRandom;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.Turtle;
import net.minecraft.world.entity.animal.armadillo.Armadillo;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Native farm animals, gift/shearing loot, baby boxes, bats, frogspawn and small data hooks (vanilla/animals). */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class AnimalsGroundGameTests {
    private static final String T = "flora_empty";

    private static void floor(GameTestHelper helper) {
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                helper.setBlock(x, 0, z, Blocks.STONE);
            }
        }
    }

    private static <E extends Mob> E still(GameTestHelper helper, EntityType<E> type, BlockPos pos) {
        E mob = helper.spawn(type, pos);
        mob.setNoAi(true);
        return mob;
    }

    private static List<ItemEntity> items(GameTestHelper helper, Entity around, double radius) {
        AABB box = around.getBoundingBox().inflate(radius);
        List<ItemEntity> list = helper.getLevel().getEntitiesOfClass(ItemEntity.class, box);
        list.sort(Comparator.comparingInt(Entity::getId));
        return list;
    }

    private static void clearItems(List<ItemEntity> items) {
        items.forEach(Entity::discard);
    }

    private static <R> R withMobLoot(GameTestHelper helper, boolean value, java.util.function.Supplier<R> body) {
        GameRules.BooleanValue rule = helper.getLevel().getGameRules().getRule(GameRules.RULE_DOMOBLOOT);
        boolean previous = rule.get();
        rule.set(value, helper.getLevel().getServer());
        try {
            return body.get();
        } finally {
            rule.set(previous, helper.getLevel().getServer());
        }
    }

    private static Goal goal(Mob mob, Class<? extends Goal> type) {
        for (WrappedGoal wrapped : mob.goalSelector.getAvailableGoals()) {
            if (type.isInstance(wrapped.getGoal())) {
                return wrapped.getGoal();
            }
        }
        throw new IllegalStateException("no " + type);
    }

    /** PAS-FA-01: the grazing roll goes through adjustedTickDelay (1000 -> 500, 50 -> 25). */
    @GameTest(template = T)
    public static void animals_ground_sheep_grazing(GameTestHelper helper) {
        for (boolean baby : new boolean[] {false, true}) {
            for (boolean on : new boolean[] {true, false}) {
                run(ParityConfig.NATIVE_SHEEP_GRAZING, on, () -> {
                    Sheep sheep = still(helper, EntityType.SHEEP, new BlockPos(3, 2, 3));
                    sheep.setBaby(baby);
                    RecordingRandom random = new RecordingRandom(1L, 1, false);
                    set(sheep, Entity.class, "random", random);
                    goal(sheep, net.minecraft.world.entity.ai.goal.EatBlockGoal.class).canUse();
                    int expected = baby ? (on ? 25 : 50) : (on ? 500 : 1000);
                    check(random.bounds.size() == 1 && random.bounds.get(0) == expected,
                        "graze bound " + random.bounds + " (baby " + baby + ", switch " + on + ")");
                    sheep.discard();
                });
            }
        }
        helper.succeed();
    }

    /** PAS-BE-01: shedding follows doMobLoot and counts down for babies. */
    @GameTest(template = T)
    public static void animals_ground_armadillo_shedding(GameTestHelper helper) {
        floor(helper);
        for (boolean on : new boolean[] {true, false}) {
            run(ParityConfig.NATIVE_ARMADILLO_SHEDDING, on, () -> {
                Armadillo adult = helper.spawn(EntityType.ARMADILLO, new BlockPos(4, 1, 4));
                set(adult, Armadillo.class, "scuteTime", 1);
                int dropped = withMobLoot(helper, false, () -> {
                    call(adult, Armadillo.class, "customServerAiStep", new Class<?>[0]);
                    return items(helper, adult, 2.0).size();
                });
                check((dropped == 0) == on, "scute with doMobLoot off: " + dropped + " (switch " + on + ")");
                clearItems(items(helper, adult, 2.0));
                set(adult, Armadillo.class, "scuteTime", 1);
                withMobLoot(helper, true, () -> {
                    call(adult, Armadillo.class, "customServerAiStep", new Class<?>[0]);
                    return null;
                });
                List<ItemEntity> scutes = items(helper, adult, 2.0);
                check(scutes.size() == 1 && scutes.get(0).getItem().is(Items.ARMADILLO_SCUTE), "one scute with doMobLoot on");
                check((Integer) get(adult, Armadillo.class, "scuteTime") > 0, "timer re-rolled");
                clearItems(scutes);
                adult.discard();

                Armadillo baby = helper.spawn(EntityType.ARMADILLO, new BlockPos(10, 1, 10));
                baby.setBaby(true);
                set(baby, Armadillo.class, "scuteTime", 100);
                call(baby, Armadillo.class, "customServerAiStep", new Class<?>[0]);
                int time = (Integer) get(baby, Armadillo.class, "scuteTime");
                check(time == (on ? 99 : 100), "baby timer " + time + " (switch " + on + ")");
                baby.discard();
            });
        }
        helper.succeed();
    }

    /** PAS-DS-11 and PAS-GW-01: the gift tables exist; the turtle scute drops at Y+0. */
    @GameTest(template = T)
    public static void animals_ground_gift_loot(GameTestHelper helper) {
        floor(helper);
        ServerLevel level = helper.getLevel();
        for (var key : List.of(GiftLoot.ARMADILLO_BRUSH, GiftLoot.ARMADILLO_SHED, GiftLoot.TURTLE_GROW)) {
            check(level.getServer().reloadableRegistries().getLootTable(key) != net.minecraft.world.level.storage.loot.LootTable.EMPTY, key + " loads");
        }
        Armadillo armadillo = helper.spawn(EntityType.ARMADILLO, new BlockPos(3, 1, 3));
        check(armadillo.brushOffScute(), "brushing an adult works");
        List<ItemEntity> brushed = items(helper, armadillo, 2.0);
        check(brushed.size() == 1 && brushed.get(0).getItem().is(Items.ARMADILLO_SCUTE), "brushing drops one scute");
        clearItems(brushed);
        armadillo.discard();
        for (boolean on : new boolean[] {true, false}) {
            run(ParityConfig.NATIVE_GIFT_LOOT, on, () -> {
                Turtle turtle = still(helper, EntityType.TURTLE, new BlockPos(8, 1, 8));
                turtle.setAge(-1);
                turtle.setAge(0);
                List<ItemEntity> scutes = items(helper, turtle, 3.0);
                check(scutes.size() == 1 && scutes.get(0).getItem().is(Items.TURTLE_SCUTE), "one scute");
                double dy = scutes.get(0).getY() - turtle.getY();
                check(Math.abs(dy - (on ? 0.0 : 1.0)) < 1.0E-6, "scute height " + dy + " (switch " + on + ")");
                clearItems(scutes);
                turtle.discard();
            });
        }
        helper.succeed();
    }

    /** PAS-GW-13: a turtle loaded without home keys gets its own position as home. */
    @GameTest(template = T)
    public static void animals_ground_turtle_home(GameTestHelper helper) {
        for (boolean on : new boolean[] {true, false}) {
            run(ParityConfig.NATIVE_MOB_DATA, on, () -> {
                Turtle turtle = still(helper, EntityType.TURTLE, new BlockPos(4, 2, 4));
                CompoundTag tag = turtle.saveWithoutId(new CompoundTag());
                tag.remove("HomePosX");
                tag.remove("HomePosY");
                tag.remove("HomePosZ");
                turtle.load(tag);
                BlockPos home = (BlockPos) call(turtle, Turtle.class, "getHomePos", new Class<?>[0]);
                check(home.equals(on ? turtle.blockPosition() : BlockPos.ZERO), "home " + home + " (switch " + on + ")");
                turtle.discard();
            });
        }
        helper.succeed();
    }

    /** PAS-GW-02: native bats spawn under any surface but only on #bats_spawnable_on. */
    @GameTest(template = T)
    public static void animals_ground_bat_spawn_rules(GameTestHelper helper) {
        BlockPos inside = new BlockPos(5, 3, 5);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 2; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    helper.setBlock(inside.offset(dx, dy, dz), Blocks.STONE);
                }
            }
        }
        helper.setBlock(inside, Blocks.AIR);
        helper.setBlock(inside.above(), Blocks.AIR);
        BlockPos abs = helper.absolutePos(inside);
        ServerLevel level = helper.getLevel();
        boolean aboveSea = abs.getY() >= level.getSeaLevel();
        Block floorBlock = aboveSea ? Blocks.STONE : Blocks.DIRT;
        helper.setBlock(inside.below(), floorBlock);
        boolean on = with(ParityConfig.NATIVE_BAT_SPAWNING, true,
            () -> Bat.checkBatSpawnRules(EntityType.BAT, level, MobSpawnType.NATURAL, abs, new RecordingRandom(3L, 15, false)));
        boolean off = with(ParityConfig.NATIVE_BAT_SPAWNING, false,
            () -> Bat.checkBatSpawnRules(EntityType.BAT, level, MobSpawnType.NATURAL, abs, new RecordingRandom(3L, 15, false)));
        if (aboveSea) {
            check(on && !off, "above sea level under a roof on stone: native " + on + ", 1.21.1 " + off);
        } else {
            check(!on && off, "below sea level on dirt: native " + on + ", 1.21.1 " + off);
        }
        helper.succeed();
    }

    /** PAS-FA-13: saddles drop only with doMobLoot on. */
    @GameTest(template = T)
    public static void animals_ground_saddle_drop(GameTestHelper helper) {
        floor(helper);
        for (EntityType<? extends Mob> type : List.<EntityType<? extends Mob>>of(EntityType.PIG, EntityType.STRIDER)) {
            for (boolean on : new boolean[] {true, false}) {
                run(ParityConfig.NATIVE_SADDLE_DROP, on, () -> {
                    Mob mob = still(helper, type, new BlockPos(6, 1, 6));
                    ((net.minecraft.world.entity.Saddleable) mob).equipSaddle(new ItemStack(Items.SADDLE), null);
                    int saddles = withMobLoot(helper, false, () -> {
                        call(mob, mob instanceof Pig ? Pig.class : net.minecraft.world.entity.monster.Strider.class, "dropEquipment", new Class<?>[0]);
                        return (int) items(helper, mob, 2.0).stream().filter(i -> i.getItem().is(Items.SADDLE)).count();
                    });
                    check((saddles == 0) == on, type + " saddle with doMobLoot off: " + saddles + " (switch " + on + ")");
                    clearItems(items(helper, mob, 2.0));
                    mob.discard();
                });
            }
        }
        helper.succeed();
    }

    /** PAS-FA-14: a baby brown mooshroom ignores stew flowers. */
    @GameTest(template = T)
    public static void animals_ground_mooshroom_calf_flower(GameTestHelper helper) {
        for (boolean on : new boolean[] {true, false}) {
            run(ParityConfig.NATIVE_MOOSHROOM_STEW, on, () -> {
                MushroomCow calf = still(helper, EntityType.MOOSHROOM, new BlockPos(4, 2, 4));
                calf.setVariant(MushroomCow.MushroomType.BROWN);
                calf.setBaby(true);
                Player player = helper.makeMockPlayer(GameType.SURVIVAL);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.POPPY, 2));
                calf.mobInteract(player, InteractionHand.MAIN_HAND);
                int left = player.getItemInHand(InteractionHand.MAIN_HAND).getCount();
                check((left == 2) == on, "calf took the flower: " + (left != 2) + " (switch " + on + ")");
                calf.discard();
            });
        }
        helper.succeed();
    }

    /** PAS-FA-15: native jump power at stroll speed against a wall, 15-tick jumps, 3-tick panic landing. */
    @GameTest(template = T)
    public static void animals_ground_rabbit_hops(GameTestHelper helper) {
        floor(helper);
        float[] power = new float[2];
        int i = 0;
        for (boolean on : new boolean[] {true, false}) {
            int idx = i++;
            run(ParityConfig.NATIVE_RABBIT_HOPS, on, () -> {
                Rabbit rabbit = still(helper, EntityType.RABBIT, new BlockPos(4 + idx * 5, 1, 4));
                rabbit.getMoveControl().setWantedPosition(rabbit.getX() + 2, rabbit.getY(), rabbit.getZ(), 0.6);
                rabbit.horizontalCollision = true;
                power[idx] = (Float) call(rabbit, Rabbit.class, "getJumpPower", new Class<?>[0]);
                rabbit.startJumping();
                int duration = (Integer) get(rabbit, Rabbit.class, "jumpDuration");
                check(duration == (on ? 15 : 10), "jump duration " + duration + " (switch " + on + ")");
                rabbit.getMoveControl().setWantedPosition(rabbit.getX() + 2, rabbit.getY(), rabbit.getZ(), 2.2);
                call(rabbit, Rabbit.class, "setLandingDelay", new Class<?>[0]);
                int delay = (Integer) get(rabbit, Rabbit.class, "jumpDelayTicks");
                check(delay == (on ? 3 : 1), "panic landing delay " + delay + " (switch " + on + ")");
                rabbit.discard();
            });
        }
        check(power[0] > power[1] * 2.0F, "native wall hop " + power[0] + " vs 1.21.1 " + power[1]);
        helper.succeed();
    }

    /** PAS-FA-16: a rider leaving a cow lands beside it. */
    @GameTest(template = T)
    public static void animals_ground_animal_dismount(GameTestHelper helper) {
        floor(helper);
        for (boolean on : new boolean[] {true, false}) {
            run(ParityConfig.NATIVE_ANIMAL_DISMOUNT, on, () -> {
                Cow cow = still(helper, EntityType.COW, new BlockPos(8, 1, 8));
                cow.setYRot(0.0F);
                Pig rider = still(helper, EntityType.PIG, new BlockPos(8, 3, 8));
                rider.setBaby(true);
                Vec3 spot = cow.getDismountLocationForPassenger(rider);
                boolean beside = Math.abs(spot.y - cow.getY()) < 1.0E-6 && spot.distanceToSqr(cow.position()) > 0.5;
                check(beside == on, "dismount at " + spot + " (cow at " + cow.position() + ", switch " + on + ")");
                cow.discard();
                rider.discard();
            });
        }
        helper.succeed();
    }

    /** PAS-DS-09: sheep wool comes from shearing/sheep (no mob-random count roll); mooshroom and hive counts hold. */
    @GameTest(template = T)
    public static void animals_ground_shearing_loot(GameTestHelper helper) {
        floor(helper);
        for (boolean on : new boolean[] {true, false}) {
            run(ParityConfig.NATIVE_SHEARING_LOOT, on, () -> {
                Sheep sheep = still(helper, EntityType.SHEEP, new BlockPos(4, 1, 4));
                RecordingRandom random = new RecordingRandom(5L, -1, false);
                set(sheep, Entity.class, "random", random);
                sheep.shear(net.minecraft.sounds.SoundSource.PLAYERS);
                List<ItemEntity> wool = items(helper, sheep, 2.0);
                check(!wool.isEmpty() && wool.size() <= 3 && wool.stream().allMatch(e -> e.getItem().is(Items.WHITE_WOOL) && e.getItem().getCount() == 1),
                    "1-3 single white wool, got " + wool.size());
                check(random.bounds.contains(3) != on, "count roll on the sheep random: " + random.bounds + " (switch " + on + ")");
                check(sheep.isSheared(), "sheared");
                clearItems(wool);
                sheep.discard();

                MushroomCow cow = still(helper, EntityType.MOOSHROOM, new BlockPos(10, 1, 10));
                cow.shear(net.minecraft.sounds.SoundSource.PLAYERS);
                List<ItemEntity> mushrooms = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(new BlockPos(10, 1, 10))).inflate(3.0));
                int count = mushrooms.stream().mapToInt(e -> e.getItem().is(Items.RED_MUSHROOM) ? e.getItem().getCount() : 0).sum();
                check(count == 5, "five red mushrooms, got " + count);
                clearItems(mushrooms);
                helper.getLevel().getEntitiesOfClass(Cow.class, new AABB(helper.absolutePos(new BlockPos(10, 1, 10))).inflate(3.0)).forEach(Entity::discard);
            });
        }
        BlockPos hive = new BlockPos(13, 1, 3);
        helper.setBlock(hive, Blocks.BEEHIVE);
        run(ParityConfig.NATIVE_SHEARING_LOOT, true, () -> net.minecraft.world.level.block.BeehiveBlock.dropHoneycomb(helper.getLevel(), helper.absolutePos(hive)));
        List<ItemEntity> combs = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(hive)).inflate(2.0));
        int combCount = combs.stream().mapToInt(e -> e.getItem().is(Items.HONEYCOMB) ? e.getItem().getCount() : 0).sum();
        check(combCount == 3, "three honeycomb from harvest/beehive, got " + combCount);
        clearItems(combs);
        helper.succeed();
    }

    /** PAS-DS-10: native death loot is mutton first (entities/sheep), then the colour wool; 1.21.1 is wool first. */
    @GameTest(template = T)
    public static void animals_ground_sheep_death_loot(GameTestHelper helper) {
        floor(helper);
        for (boolean on : new boolean[] {true, false}) {
            run(ParityConfig.NATIVE_SHEEP_LOOT, on, () -> {
                Sheep sheep = still(helper, EntityType.SHEEP, new BlockPos(6, 1, 6));
                DamageSource source = helper.getLevel().damageSources().generic();
                call(sheep, LivingEntity.class, "dropFromLootTable", new Class<?>[] {DamageSource.class, boolean.class}, source, false);
                List<ItemEntity> drops = items(helper, sheep, 2.0);
                long wool = drops.stream().filter(e -> e.getItem().is(Items.WHITE_WOOL)).count();
                long mutton = drops.stream().filter(e -> e.getItem().is(Items.MUTTON)).count();
                check(wool == 1 && mutton >= 1, "one wool and mutton, got " + drops.size() + " stacks");
                check(drops.get(0).getItem().is(on ? Items.MUTTON : Items.WHITE_WOOL), "first drop " + drops.get(0).getItem() + " (switch " + on + ")");
                clearItems(drops);
                sheep.setSheared(true);
                call(sheep, LivingEntity.class, "dropFromLootTable", new Class<?>[] {DamageSource.class, boolean.class}, source, false);
                List<ItemEntity> shorn = items(helper, sheep, 2.0);
                check(shorn.stream().noneMatch(e -> e.getItem().is(Items.WHITE_WOOL)), "a sheared sheep drops no wool");
                clearItems(shorn);
                sheep.discard();
            });
        }
        helper.succeed();
    }

    /** PAS-DS-06: native baby boxes, eye heights and age scales. */
    @GameTest(template = T)
    public static void animals_ground_baby_dimensions(GameTestHelper helper) {
        for (boolean on : new boolean[] {true, false}) {
            run(ParityConfig.NATIVE_BABY_DIMENSIONS, on, () -> {
                Mob fox = baby(helper, EntityType.FOX);
                check(close(fox.getBbWidth(), on ? 0.36F : 0.3F) && close(fox.getEyeHeight(), on ? 0.34375F : 0.2975F), "fox " + fox.getBbWidth() + "/" + fox.getEyeHeight());
                Mob horse = baby(helper, EntityType.HORSE);
                check(close(horse.getBbWidth(), on ? 1.3964844F * 0.7F : 1.3964844F * 0.5F), "horse width " + horse.getBbWidth());
                Mob strider = baby(helper, EntityType.STRIDER);
                check(close(strider.getEyeHeight(), on ? 0.4375F : 0.7225F), "strider eye " + strider.getEyeHeight());
                Mob bear = baby(helper, EntityType.POLAR_BEAR);
                check(close(bear.getEyeHeight(), on ? 0.34375F : 0.595F), "polar bear eye " + bear.getEyeHeight());
                Mob camel = baby(helper, EntityType.CAMEL);
                check(close(camel.getAgeScale(), on ? 0.6F : 0.45F) && close(camel.getBbHeight(), on ? 1.4F : 2.375F * 0.45F), "camel " + camel.getAgeScale() + "/" + camel.getBbHeight());
                Mob goat = baby(helper, EntityType.GOAT);
                check(close(goat.getAgeScale(), on ? 0.55F : 0.5F) && close(goat.getEyeHeight(), on ? 0.59375F : 0.5525F), "goat " + goat.getAgeScale() + "/" + goat.getEyeHeight());
                Mob axolotl = baby(helper, EntityType.AXOLOTL);
                check(close(axolotl.getEyeHeight(), on ? 0.09375F : 0.1376F), "axolotl eye " + axolotl.getEyeHeight());
                for (Mob m : List.of(fox, horse, strider, bear, camel, goat, axolotl)) {
                    m.discard();
                }
            });
        }
        helper.succeed();
    }

    private static Mob baby(GameTestHelper helper, EntityType<? extends Mob> type) {
        Mob mob = still(helper, type, new BlockPos(8, 2, 8));
        ((net.minecraft.world.entity.AgeableMob) mob).setAge(-24000);
        mob.refreshDimensions();
        return mob;
    }

    private static boolean close(float a, float b) {
        return Math.abs(a - b) < 1.0E-3F;
    }

    /** PAS-GW-16 (b): the play-dead roll draws from the axolotl's own random. */
    @GameTest(template = T)
    public static void animals_ground_axolotl_random(GameTestHelper helper) {
        for (boolean on : new boolean[] {true, false}) {
            run(ParityConfig.NATIVE_MOB_RNG_SOURCES, on, () -> {
                Axolotl axolotl = helper.spawn(EntityType.AXOLOTL, new BlockPos(4, 2, 4));
                RecordingRandom random = new RecordingRandom(9L, 1, false);
                set(axolotl, Entity.class, "random", random);
                axolotl.hurt(helper.getLevel().damageSources().generic(), 1.0F);
                check(random.bounds.contains(3) == on, "play-dead roll on the axolotl random: " + random.bounds + " (switch " + on + ")");
                axolotl.discard();
            });
        }
        helper.succeed();
    }

    /** PAS-GW-14, PAS-BE-15, PAS-FA-04 data: the native tags load with their vanilla members. */
    @GameTest(template = T)
    public static void animals_ground_native_tags(GameTestHelper helper) {
        check(new ItemStack(Items.AMETHYST_SHARD).is(TagKey.create(net.minecraft.core.registries.Registries.ITEM,
            net.minecraft.resources.ResourceLocation.withDefaultNamespace("duplicates_allays"))), "amethyst duplicates allays");
        check(net.minecraft.world.level.material.Fluids.WATER.defaultFluidState().is(Frogspawn.FLUID), "water supports frogspawn");
        check(Blocks.DEEPSLATE.defaultBlockState().is(TagKey.create(net.minecraft.core.registries.Registries.BLOCK,
            net.minecraft.resources.ResourceLocation.withDefaultNamespace("bats_spawnable_on"))), "deepslate in bats_spawnable_on");
        check(BuiltInRegistries.BLOCK.getTag(Frogspawn.BLOCK).isPresent(), "supports_frogspawn block tag exists");
        helper.succeed();
    }
}
