package com.coolfreeze23.vbparity.undead;

import com.blackgear.vanillabackport.common.registries.items.ModItems;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import com.coolfreeze23.vbparity.mayhem.ImpulseContext;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.spawn.mixin.ConversionLivingAccessor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.MinecraftServer;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreakDoorGoal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.ai.sensing.Sensor;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.monster.Zoglin;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.piglin.PiglinArmPose;
import net.minecraft.world.entity.monster.piglin.PiglinBrute;
import net.minecraft.world.entity.monster.piglin.StartHuntingHoglin;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Native 26.2 zombie, skeleton and piglin families, daylight burning, mob item pickup and the mob mace smash. */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class UndeadGameTests {
    private static final String T = "mayhem_small";
    private static final String TALL = "ghast_big";

    // ------------------------------------------------------------------ helpers

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static <R> R withSwitch(ModConfigSpec.BooleanValue sw, boolean value, Supplier<R> body) {
        boolean previous = sw.get();
        sw.set(value);
        try {
            return body.get();
        } finally {
            sw.set(previous);
        }
    }

    private static <R> R withDifficulty(MinecraftServer server, Difficulty difficulty, Supplier<R> body) {
        Difficulty previous = server.getWorldData().getDifficulty();
        server.setDifficulty(difficulty, true);
        try {
            return body.get();
        } finally {
            server.setDifficulty(previous, true);
        }
    }

    /** Runs body at the given day time and weather, then restores the level (all within one synchronous call). */
    private static <R> R withSky(ServerLevel level, long dayTime, float rain, float thunder, Supplier<R> body) {
        long oldTime = level.getDayTime();
        float oldRain = level.getRainLevel(1.0F);
        float oldThunder = level.getThunderLevel(1.0F);
        level.setDayTime(dayTime);
        level.setRainLevel(rain);
        level.setThunderLevel(thunder);
        level.updateSkyBrightness();
        try {
            return body.get();
        } finally {
            level.setDayTime(oldTime);
            level.setRainLevel(oldRain);
            level.setThunderLevel(oldThunder);
            level.updateSkyBrightness();
        }
    }

    private static Object invoke(Object target, Class<?> owner, String name, Class<?>[] types, Object... args) {
        try {
            Method method = owner.getDeclaredMethod(name, types);
            method.setAccessible(true);
            return method.invoke(target, args);
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("reflection " + name + ": " + e);
        }
    }

    private static Object get(Object target, Class<?> owner, String name) {
        try {
            Field field = owner.getDeclaredField(name);
            field.setAccessible(true);
            return field.get(target);
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("reflection " + name + ": " + e);
        }
    }

    private static void set(Object target, Class<?> owner, String name, Object value) {
        try {
            Field field = owner.getDeclaredField(name);
            field.setAccessible(true);
            field.set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("reflection " + name + ": " + e);
        }
    }

    /** A random that always rolls the "yes" side: nextFloat 0, nextInt(bound) bound - 1. */
    private static final class YesRandom extends LegacyRandomSource {
        YesRandom() {
            super(1L);
        }

        @Override
        public float nextFloat() {
            return 0.0F;
        }

        @Override
        public int nextInt(int bound) {
            return bound - 1;
        }
    }

    private static void yesRandom(Entity entity) {
        set(entity, Entity.class, "random", new YesRandom());
    }

    private static boolean sunBurnTick(Mob mob) {
        return (Boolean) invoke(mob, Mob.class, "isSunBurnTick", new Class<?>[0]);
    }

    private static boolean canReplace(Mob mob, ItemStack candidate, ItemStack existing) {
        return (Boolean) invoke(mob, Mob.class, "canReplaceCurrentItem", new Class<?>[]{ItemStack.class, ItemStack.class}, candidate, existing);
    }

    private static <T extends Mob> T mob(GameTestHelper helper, EntityType<T> type, BlockPos rel) {
        T mob = helper.spawn(type, rel);
        mob.setNoAi(true);
        return mob;
    }

    // ------------------------------------------------------------------ HOS-Z01

    @GameTest(template = T)
    public static void undead_angry_zombified_piglin_no_kill_credit(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ZombifiedPiglin piglin = helper.spawn(EntityType.ZOMBIFIED_PIGLIN, new BlockPos(3, 2, 3));
        ConversionLivingAccessor credit = (ConversionLivingAccessor) piglin;
        piglin.tickCount = 500;
        withSwitch(ParityConfig.NATIVE_ANGER_KILL_CREDIT, false, () -> {
            piglin.setTarget(player);
            check(credit.vbp$getLastHurtByPlayerTime() == 500, "switch off: 1.21.1 targeting a player gives the whole-age credit");
            return null;
        });
        piglin.setTarget(null);
        credit.vbp$setLastHurtByPlayerTime(0);
        piglin.setTarget(player);
        check(credit.vbp$getLastHurtByPlayerTime() == 0, "targeting a player gave player-kill credit: " + credit.vbp$getLastHurtByPlayerTime());
        EnderMan enderman = helper.spawn(EntityType.ENDERMAN, new BlockPos(1, 2, 1));
        enderman.tickCount = 300;
        enderman.setLastHurtByPlayer(player);
        check(((ConversionLivingAccessor) enderman).vbp$getLastHurtByPlayerTime() == 0, "a neutral mob's reload credit still applies");
        piglin.setRemainingPersistentAngerTime(400);
        piglin.setPersistentAngerTarget(player.getUUID());
        helper.runAfterDelay(3, () -> {
            check(piglin.isAngry(), "the zombified piglin should still be angry");
            check(credit.vbp$getLastHurtByPlayerTime() <= 0, "an angry zombified piglin keeps player-kill credit: " + credit.vbp$getLastHurtByPlayerTime());
            piglin.hurt(piglin.damageSources().playerAttack(player), 1.0F);
            check(credit.vbp$getLastHurtByPlayerTime() == 100, "real player damage must still give the 100-tick credit");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------ HOS-Z03

    @GameTest(template = T, timeoutTicks = 100)
    public static void undead_sun_burn_ignores_thunder(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(new BlockPos(3, 4, 3), Blocks.GLASS);
        helper.setBlock(new BlockPos(4, 3, 3), Blocks.GLOWSTONE);
        Zombie zombie = mob(helper, EntityType.ZOMBIE, new BlockPos(3, 2, 3));
        helper.runAfterDelay(20, () -> {
            yesRandom(zombie);
            withSky(level, 6000L, 1.0F, 1.0F, () -> {
                check(!level.isDay(), "setup: thunder at noon should not be 1.21.1 day");
                check(!zombie.isInWaterRainOrBubble(), "setup: the zombie is under glass");
                check(sunBurnTick(zombie), "native: a dry undead under the sky burns at noon in a thunderstorm");
                withSwitch(ParityConfig.NATIVE_SUN_BURN, false, () -> {
                    check(!sunBurnTick(zombie), "switch off: 1.21.1 never burns in thunder");
                    return null;
                });
                return null;
            });
            withSky(level, 13000L, 0.0F, 0.0F, () -> {
                check(!sunBurnTick(zombie), "native: no burning at 13000 (monsters_burn off from 12542)");
                return null;
            });
            withSky(level, 23500L, 0.0F, 0.0F, () -> {
                check(sunBurnTick(zombie), "native: burning again from 23460");
                return null;
            });
            check(UndeadParity.burnsAt(12541L) && !UndeadParity.burnsAt(12542L) && !UndeadParity.burnsAt(23459L) && UndeadParity.burnsAt(23460L),
                "monsters_burn keyframes");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------ HOS-Z13 / Z10 / C06

    @GameTest(template = T)
    public static void undead_sun_burn_native_rules(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Phantom phantom = mob(helper, EntityType.PHANTOM, new BlockPos(1, 3, 1));
        ZombifiedPiglin piglin = mob(helper, EntityType.ZOMBIFIED_PIGLIN, new BlockPos(3, 2, 3));
        Skeleton skeleton = mob(helper, EntityType.SKELETON, new BlockPos(5, 2, 5));
        for (Mob mob : List.of(phantom, piglin, skeleton)) {
            yesRandom(mob);
            mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        }
        withSky(level, 6000L, 0.0F, 0.0F, () -> {
            phantom.aiStep();
            check(phantom.getRemainingFireTicks() <= 0, "native: a phantom with a head item does not burn");
            check(phantom.getItemBySlot(EquipmentSlot.HEAD).getDamageValue() == 1, "native: the phantom's head item wears instead");
            piglin.aiStep();
            check(piglin.getItemBySlot(EquipmentSlot.HEAD).getDamageValue() == 0, "native: zombified piglins are not sun-sensitive");
            skeleton.setHealth(0.0F);
            skeleton.aiStep();
            check(skeleton.getItemBySlot(EquipmentSlot.HEAD).getDamageValue() == 0, "native: a dying skeleton does not burn");
            withSwitch(ParityConfig.NATIVE_SUN_BURN, false, () -> {
                phantom.clearFire();
                phantom.aiStep();
                check(phantom.getRemainingFireTicks() > 0, "switch off: 1.21.1 phantoms burn through a head item");
                piglin.aiStep();
                check(piglin.getItemBySlot(EquipmentSlot.HEAD).getDamageValue() == 1, "switch off: 1.21.1 zombified piglins wear their helmet");
                skeleton.aiStep();
                check(skeleton.getItemBySlot(EquipmentSlot.HEAD).getDamageValue() == 1, "switch off: 1.21.1 dying skeletons wear their helmet");
                return null;
            });
            return null;
        });
        skeleton.discard();
        helper.succeed();
    }

    // ------------------------------------------------------------------ HOS-Z04 / P14

    @GameTest(template = T)
    public static void undead_mob_item_pickup(GameTestHelper helper) {
        Skeleton skeleton = mob(helper, EntityType.SKELETON, new BlockPos(1, 2, 1));
        Zombie zombie = mob(helper, EntityType.ZOMBIE, new BlockPos(3, 2, 1));
        Drowned drowned = mob(helper, EntityType.DROWNED, new BlockPos(5, 2, 1));
        WitherSkeleton wither = mob(helper, EntityType.WITHER_SKELETON, new BlockPos(1, 2, 5));
        Piglin baby = mob(helper, EntityType.PIGLIN, new BlockPos(5, 2, 5));
        baby.setBaby(true);
        Runnable nativeChecks = () -> {
            check(!canReplace(skeleton, new ItemStack(Items.IRON_SWORD), new ItemStack(Items.BOW)), "a skeleton keeps its preferred bow");
            check(canReplace(zombie, new ItemStack(Items.IRON_AXE), new ItemStack(Items.IRON_SWORD)), "a zombie takes the stronger iron axe");
            check(canReplace(drowned, new ItemStack(Items.IRON_PICKAXE), new ItemStack(Items.FISHING_ROD)), "a drowned takes a pickaxe over a fishing rod");
            check(!canReplace(drowned, new ItemStack(Items.TRIDENT), new ItemStack(Items.NAUTILUS_SHELL)), "a drowned keeps its nautilus shell");
            check(!wither.canHoldItem(new ItemStack(Items.BOW)), "a wither skeleton refuses bows");
            check(!canReplace(baby, new ItemStack(Items.CROSSBOW), new ItemStack(Items.IRON_SWORD)), "a baby piglin doesn't want a crossbow");
            check(canReplace(zombie, new ItemStack(Items.DIAMOND_HELMET), new ItemStack(Items.GOLDEN_HELMET)), "armour by defense");
        };
        nativeChecks.run();
        withSwitch(ParityConfig.NATIVE_MOB_ITEM_PICKUP, false, () -> {
            check(canReplace(skeleton, new ItemStack(Items.IRON_SWORD), new ItemStack(Items.BOW)), "switch off: 1.21.1 swaps the bow for a sword");
            check(!canReplace(zombie, new ItemStack(Items.IRON_AXE), new ItemStack(Items.IRON_SWORD)), "switch off: 1.21.1 never takes an axe over a sword");
            check(!canReplace(drowned, new ItemStack(Items.IRON_PICKAXE), new ItemStack(Items.FISHING_ROD)), "switch off: 1.21.1 drowned ignore tools");
            check(wither.canHoldItem(new ItemStack(Items.BOW)), "switch off: 1.21.1 wither skeletons take bows");
            check(canReplace(baby, new ItemStack(Items.CROSSBOW), new ItemStack(Items.IRON_SWORD)), "switch off: 1.21.1 babies want crossbows");
            return null;
        });
        Zombie wearer = mob(helper, EntityType.ZOMBIE, new BlockPos(3, 2, 5));
        wearer.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.GOLDEN_BOOTS));
        check(net.minecraft.world.entity.monster.piglin.PiglinAi.isWearingGold(wearer), "#piglin_safe_armor golden boots keep piglins neutral");
        wearer.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
        check(!net.minecraft.world.entity.monster.piglin.PiglinAi.isWearingGold(wearer), "iron boots are not safe armour");
        helper.succeed();
    }

    // ------------------------------------------------------------------ HOS-Z06

    @GameTest(template = T, timeoutTicks = 100)
    public static void undead_drowned_amphibious_navigation(GameTestHelper helper) {
        for (BlockPos pit : List.of(new BlockPos(1, 2, 1), new BlockPos(5, 2, 5))) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    for (int y = 1; y <= 3; y++) {
                        if (dx != 0 || dz != 0) {
                            helper.setBlock(pit.offset(dx, y - 1, dz), Blocks.STONE);
                        }
                    }
                }
            }
            helper.setBlock(pit, Blocks.WATER);
        }
        Drowned drowned = helper.spawn(EntityType.DROWNED, new BlockPos(1, 2, 1));
        Zombie target = helper.spawn(EntityType.ZOMBIE, new BlockPos(5, 2, 5));
        target.setNoAi(true);
        check(drowned.getNavigation() instanceof AmphibiousPathNavigation, "native drowned use amphibious navigation");
        Drowned old = withSwitch(ParityConfig.NATIVE_DROWNED_NAVIGATION, false, () -> EntityType.DROWNED.create(helper.getLevel()));
        check(old != null && old.getNavigation() instanceof net.minecraft.world.entity.ai.navigation.GroundPathNavigation,
            "switch off: 1.21.1 drowned start on ground navigation");
        helper.runAfterDelay(5, () -> {
            check(drowned.isInWater() && !drowned.isUnderWater() && target.isInWater(), "setup: feet in water, eyes out; target in water");
            drowned.setTarget(target);
            drowned.updateSwimming();
            check(!drowned.isSwimming(), "native: a drowned with its eyes out of the water does not swim");
            check(drowned.getNavigation() instanceof AmphibiousPathNavigation, "native: navigation stays amphibious");
            withSwitch(ParityConfig.NATIVE_DROWNED_NAVIGATION, false, () -> {
                drowned.updateSwimming();
                check(drowned.isSwimming(), "switch off: 1.21.1 swims as soon as it is in water");
                check(drowned.getNavigation() instanceof WaterBoundPathNavigation, "switch off: 1.21.1 swaps to water navigation");
                return null;
            });
            drowned.updateSwimming();
            check(drowned.getNavigation() instanceof AmphibiousPathNavigation, "back to amphibious with the switch on");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------ HOS-Z05

    @GameTest(template = T)
    public static void undead_drowned_breaks_doors(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(new BlockPos(3, 2, 2), Blocks.OAK_DOOR.defaultBlockState());
        helper.setBlock(new BlockPos(3, 3, 2), Blocks.OAK_DOOR.defaultBlockState()
            .setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
        Drowned drowned = mob(helper, EntityType.DROWNED, new BlockPos(2, 2, 2));
        drowned.setCanBreakDoors(true);
        check(drowned.canBreakDoors(), "native drowned can break doors");
        check(drowned.getNavigation().getNodeEvaluator().canOpenDoors(), "the amphibious navigation opens doors");
        BreakDoorGoal goal = (BreakDoorGoal) get(drowned, Zombie.class, "breakDoorGoal");
        BlockPos a = helper.absolutePos(new BlockPos(2, 2, 2));
        Path path = new Path(List.of(new Node(a.getX(), a.getY(), a.getZ()), new Node(a.getX() + 1, a.getY(), a.getZ()),
            new Node(a.getX() + 2, a.getY(), a.getZ())), a.offset(2, 0, 0), true);
        drowned.getNavigation().moveTo(path, 1.0);
        drowned.horizontalCollision = true;
        boolean canUse = withDifficulty(level.getServer(), Difficulty.HARD, goal::canUse);
        check(canUse, "native: a door-breaking drowned finds the door on its amphibious path");
        Drowned old = withSwitch(ParityConfig.NATIVE_DROWNED_NAVIGATION, false, () -> {
            Drowned d = mob(helper, EntityType.DROWNED, new BlockPos(5, 2, 5));
            d.setCanBreakDoors(true);
            return d;
        });
        check(!old.canBreakDoors(), "switch off: 1.21.1 drowned never break doors");
        helper.succeed();
    }

    // ------------------------------------------------------------------ HOS-Z07

    @SuppressWarnings("unchecked")
    @GameTest(template = T)
    public static void undead_drowned_throws_held_trident(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Holder<Enchantment> loyalty = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.LOYALTY);
        Drowned drowned = mob(helper, EntityType.DROWNED, new BlockPos(1, 2, 1));
        Zombie target = mob(helper, EntityType.ZOMBIE, new BlockPos(5, 2, 5));
        ItemStack trident = new ItemStack(Items.TRIDENT);
        trident.enchant(loyalty, 3);
        drowned.setItemSlot(EquipmentSlot.MAINHAND, trident);
        EntityDataAccessor<Byte> loyaltyData = (EntityDataAccessor<Byte>) get(null, ThrownTrident.class, "ID_LOYALTY");
        AABB area = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(16);
        drowned.performRangedAttack(target, 1.0F);
        List<ThrownTrident> thrown = level.getEntitiesOfClass(ThrownTrident.class, area, t -> t.getOwner() == drowned);
        check(thrown.size() == 1, "one trident thrown, found " + thrown.size());
        ThrownTrident native1 = thrown.get(0);
        check(native1.getEntityData().get(loyaltyData) == 3, "native: the held Loyalty III trident is thrown");
        native1.setPos(drowned.getEyePosition());
        set(native1, ThrownTrident.class, "dealtDamage", true);
        native1.tick();
        check(native1.isRemoved(), "native: a loyalty trident that reached its mob owner is gone");
        withSwitch(ParityConfig.NATIVE_DROWNED_TRIDENT, false, () -> {
            drowned.performRangedAttack(target, 1.0F);
            List<ThrownTrident> plain = level.getEntitiesOfClass(ThrownTrident.class, area, t -> t.getOwner() == drowned && !t.isRemoved());
            check(plain.size() == 1 && plain.get(0).getEntityData().get(loyaltyData) == 0, "switch off: 1.21.1 throws a plain trident");
            plain.get(0).discard();
            return null;
        });
        helper.succeed();
    }

    // ------------------------------------------------------------------ HOS-Z08

    @GameTest(template = T, timeoutTicks = 100)
    public static void undead_drowned_reinforcement_rule(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (int x = 2; x <= 4; x++) {
            for (int z = 2; z <= 4; z++) {
                for (int y = 2; y <= 5; y++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
                }
            }
        }
        helper.setBlock(new BlockPos(3, 2, 3), Blocks.WATER);
        helper.setBlock(new BlockPos(3, 3, 3), Blocks.WATER);
        BlockPos pos = helper.absolutePos(new BlockPos(3, 3, 3));
        helper.runAfterDelay(40, () -> {
            int[] counts = withDifficulty(level.getServer(), Difficulty.NORMAL, () -> {
                int on = 0;
                int off = 0;
                RandomSource random = RandomSource.create(7L);
                for (int i = 0; i < 20; i++) {
                    if (Drowned.checkDrownedSpawnRules(EntityType.DROWNED, level, MobSpawnType.REINFORCEMENT, pos, random)) {
                        on++;
                    }
                }
                for (int i = 0; i < 20; i++) {
                    boolean ok = withSwitch(ParityConfig.NATIVE_SPAWN_DETAILS, false,
                        () -> Drowned.checkDrownedSpawnRules(EntityType.DROWNED, level, MobSpawnType.REINFORCEMENT, pos, random));
                    if (ok) {
                        off++;
                    }
                }
                return new int[]{on, off};
            });
            check(counts[0] == 20, "native: every drowned reinforcement in dark water passes, got " + counts[0] + "/20 (sky "
                + level.getBrightness(net.minecraft.world.level.LightLayer.SKY, pos) + ", block " + level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, pos)
                + ", raw " + level.getMaxLocalRawBrightness(pos) + ", water " + level.getFluidState(pos).getType() + "/" + level.getFluidState(pos.below()).getType()
                + ", difficulty " + level.getDifficulty() + ")");
            check(counts[1] < 10, "switch off: 1.21.1 reinforcements need the 1-in-40 roll, got " + counts[1] + "/20");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------ HOS-Z09 / P09 / P10

    @GameTest(template = T)
    public static void undead_baby_dimensions(GameTestHelper helper) {
        record Case(EntityType<? extends Mob> type, float width, float height, float eye) {
        }
        List<Case> cases = List.of(
            new Case(EntityType.ZOMBIE, 0.49F, 0.98F, 0.775F),
            new Case(EntityType.HUSK, 0.49F, 0.98F, 0.825F),
            new Case(EntityType.DROWNED, 0.49F, 0.98F, 0.775F),
            new Case(EntityType.ZOMBIE_VILLAGER, 0.49F, 0.98F, 0.67F),
            new Case(EntityType.ZOMBIFIED_PIGLIN, 0.49F, 0.98F, 0.78F),
            new Case(EntityType.PIGLIN, 0.49F, 0.98F, 0.78F),
            new Case(EntityType.HOGLIN, 0.75F, 0.85F, 0.625F),
            new Case(EntityType.ZOGLIN, 0.75F, 0.85F, 0.625F));
        for (Case c : cases) {
            Mob mob = mob(helper, c.type(), new BlockPos(3, 2, 3));
            if (mob instanceof Zombie z) {
                z.setBaby(true);
            } else if (mob instanceof Piglin p) {
                p.setBaby(true);
            } else if (mob instanceof Hoglin h) {
                h.setBaby(true);
            } else if (mob instanceof Zoglin z) {
                z.setBaby(true);
            }
            mob.refreshDimensions();
            String name = c.type().toShortString();
            check(Math.abs(mob.getBbWidth() - c.width()) < 1.0E-4 && Math.abs(mob.getBbHeight() - c.height()) < 1.0E-4,
                name + " baby box " + mob.getBbWidth() + " x " + mob.getBbHeight());
            check(Math.abs(mob.getEyeHeight() - c.eye()) < 1.0E-4, name + " baby eye " + mob.getEyeHeight());
            withSwitch(ParityConfig.NATIVE_BABY_DIMENSIONS, false, () -> {
                mob.refreshDimensions();
                check(Math.abs(mob.getBbWidth() - c.width()) > 0.01, "switch off: " + name + " has the 1.21.1 halved box");
                return null;
            });
            mob.discard();
        }
        helper.succeed();
    }

    // ------------------------------------------------------------------ HOS-Z11

    @GameTest(template = T)
    public static void undead_zombie_egg_baby_picks_up_loot(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Zombie parent = mob(helper, EntityType.ZOMBIE, new BlockPos(3, 2, 3));
        Vec3 at = helper.absoluteVec(new Vec3(3.5, 2, 3.5));
        int[] counts = withDifficulty(level.getServer(), Difficulty.HARD, () -> {
            int on = 0;
            int off = 0;
            for (int i = 0; i < 400; i++) {
                Zombie child = EntityType.ZOMBIE.create(level);
                child.setPos(at);
                invoke(parent, Mob.class, "onOffspringSpawnedFromEgg", new Class<?>[]{Player.class, Mob.class}, player, child);
                if (child.canPickUpLoot()) {
                    on++;
                }
                Zombie other = EntityType.ZOMBIE.create(level);
                other.setPos(at);
                withSwitch(ParityConfig.NATIVE_SPAWN_DETAILS, false, () ->
                    invoke(parent, Mob.class, "onOffspringSpawnedFromEgg", new Class<?>[]{Player.class, Mob.class}, player, other));
                if (other.canPickUpLoot()) {
                    off++;
                }
            }
            return new int[]{on, off};
        });
        check(counts[0] > 0 && counts[0] < 200, "native: some egg babies may pick up loot (0.55 x special), got " + counts[0] + "/400");
        check(counts[1] == 0, "switch off: 1.21.1 egg babies never pick up loot");
        helper.succeed();
    }

    // ------------------------------------------------------------------ HOS-Z12

    @GameTest(template = T)
    public static void undead_riding_baby_refuses_every_egg(GameTestHelper helper) {
        Zombie baby = mob(helper, EntityType.ZOMBIE, new BlockPos(3, 2, 3));
        baby.setBaby(true);
        Chicken chicken = mob(helper, EntityType.CHICKEN, new BlockPos(3, 2, 3));
        baby.startRiding(chicken, true);
        check(!baby.canHoldItem(new ItemStack(Items.EGG)), "a riding baby refuses eggs");
        check(!baby.canHoldItem(new ItemStack(ModItems.BLUE_EGG.get())), "a riding baby refuses blue eggs (#eggs)");
        check(!baby.canHoldItem(new ItemStack(ModItems.BROWN_EGG.get())), "a riding baby refuses brown eggs (#eggs)");
        check(baby.canHoldItem(new ItemStack(Items.IRON_SWORD)), "other items are fine");
        helper.succeed();
    }

    // ------------------------------------------------------------------ HOS-Z14

    @GameTest(template = T)
    public static void undead_riding_drowned_pose_and_body(GameTestHelper helper) {
        Drowned drowned = mob(helper, EntityType.DROWNED, new BlockPos(3, 2, 3));
        Cow cow = mob(helper, EntityType.COW, new BlockPos(3, 2, 3));
        cow.setNoAi(false);
        drowned.startRiding(cow, true);
        check(drowned.getControlledVehicle() == cow, "setup: the drowned controls the cow");
        drowned.setSwimming(true);
        check(!drowned.isVisuallySwimming(), "native: no swim pose while riding");
        cow.yBodyRot = 90.0F;
        drowned.yBodyRot = 0.0F;
        drowned.rideTick();
        check(Math.abs(drowned.yBodyRot - 90.0F) < 1.0E-3, "native: the drowned turns with any PathfinderMob it rides, got " + drowned.yBodyRot);
        withSwitch(ParityConfig.NATIVE_DROWNED_RIDING, false, () -> {
            drowned.setSwimming(true);
            check(drowned.isVisuallySwimming(), "switch off: 1.21.1 shows the swim pose");
            cow.yBodyRot = 45.0F;
            drowned.rideTick();
            check(Math.abs(drowned.yBodyRot - 45.0F) > 1.0E-3, "switch off: 1.21.1 doesn't turn with a cow");
            return null;
        });
        helper.succeed();
    }

    // ------------------------------------------------------------------ HOS-Z15

    @GameTest(template = T)
    public static void undead_zombie_villager_keeps_loaded_type(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        VillagerType biomeType = VillagerType.byBiome(level.getBiome(helper.absolutePos(new BlockPos(3, 2, 3))));
        VillagerType loaded = biomeType == VillagerType.SNOW ? VillagerType.DESERT : VillagerType.SNOW;
        ZombieVillager zv = mob(helper, EntityType.ZOMBIE_VILLAGER, new BlockPos(3, 2, 3));
        CompoundTag tag = new CompoundTag();
        zv.saveWithoutId(tag);
        tag.put("VillagerData", VillagerData.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE,
            new VillagerData(loaded, VillagerProfession.CLERIC, 1)).getOrThrow());
        ZombieVillager fromTemplate = EntityType.ZOMBIE_VILLAGER.create(level);
        fromTemplate.load(tag);
        fromTemplate.finalizeSpawn(level, level.getCurrentDifficultyAt(zv.blockPosition()), MobSpawnType.STRUCTURE, null);
        check(fromTemplate.getVillagerData().getType() == loaded, "native: loaded villager data keeps its type, got " + fromTemplate.getVillagerData().getType());
        ZombieVillager fresh = EntityType.ZOMBIE_VILLAGER.create(level);
        fresh.setPos(zv.position());
        fresh.finalizeSpawn(level, level.getCurrentDifficultyAt(zv.blockPosition()), MobSpawnType.SPAWN_EGG, null);
        check(fresh.getVillagerData().getType() == biomeType, "a fresh zombie villager takes the biome's type");
        withSwitch(ParityConfig.NATIVE_VILLAGER_TYPE_FINALIZE, false, () -> {
            ZombieVillager old = EntityType.ZOMBIE_VILLAGER.create(level);
            old.load(tag);
            old.finalizeSpawn(level, level.getCurrentDifficultyAt(zv.blockPosition()), MobSpawnType.STRUCTURE, null);
            check(old.getVillagerData().getType() == biomeType, "switch off: 1.21.1 re-types by biome");
            return null;
        });
        helper.succeed();
    }

    // ------------------------------------------------------------------ HOS-P01 / P02 / P03

    @GameTest(template = TALL)
    public static void undead_brain_follow_range(GameTestHelper helper) {
        PiglinBrute brute = mob(helper, EntityType.PIGLIN_BRUTE, new BlockPos(4, 2, 4));
        Warden warden = mob(helper, EntityType.WARDEN, new BlockPos(18, 2, 18));
        check(brute.getAttributeBaseValue(Attributes.FOLLOW_RANGE) == 12.0, "native brute follow range 12, got " + brute.getAttributeBaseValue(Attributes.FOLLOW_RANGE));
        check(warden.getAttributeBaseValue(Attributes.FOLLOW_RANGE) == 24.0, "native warden follow range 24");
        Villager nearBrute = mob(helper, EntityType.VILLAGER, new BlockPos(4, 16, 4));
        nearBrute.setNoGravity(true);
        Villager nearWarden = mob(helper, EntityType.VILLAGER, new BlockPos(18, 22, 18));
        nearWarden.setNoGravity(true);
        // native: the shared conditions hold the range of the last sensor scan (v-sweep native_sensor_ranges), so scan first
        vbp$scan(helper, brute);
        check(!Sensor.isEntityTargetable(brute, nearBrute), "native: a brute senses within 12, not 14");
        vbp$scan(helper, warden);
        check(Sensor.isEntityTargetable(warden, nearWarden), "native: a warden senses within 24");
        withSwitch(ParityConfig.NATIVE_BRAIN_FOLLOW_RANGE, false, () -> withSwitch(ParityConfig.NATIVE_SENSOR_RANGES, false, () -> {
            vbp$scan(helper, brute);
            check(Sensor.isEntityTargetable(brute, nearBrute), "switch off: 1.21.1 sensors use 16");
            vbp$scan(helper, warden);
            check(!Sensor.isEntityTargetable(warden, nearWarden), "switch off: 1.21.1 warden sensors use 16");
            return null;
        }));
        helper.succeed();
    }

    /** Ticks a nearest-living-entity sensor on the body until it has scanned once (its first scan is randomly delayed). */
    private static void vbp$scan(GameTestHelper helper, net.minecraft.world.entity.LivingEntity body) {
        var sensor = net.minecraft.world.entity.ai.sensing.SensorType.NEAREST_LIVING_ENTITIES.create();
        var key = MemoryModuleType.NEAREST_LIVING_ENTITIES;
        body.getBrain().eraseMemory(key);
        for (int i = 0; i < 21 && body.getBrain().getMemory(key).isEmpty(); i++) {
            sensor.tick(helper.getLevel(), body);
        }
    }

    // ------------------------------------------------------------------ HOS-P04

    @GameTest(template = T)
    public static void undead_piglin_group_hunting(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Hoglin hoglin = mob(helper, EntityType.HOGLIN, new BlockPos(5, 2, 5));
        Piglin hunter = mob(helper, EntityType.PIGLIN, new BlockPos(1, 2, 1));
        Piglin hunter2 = mob(helper, EntityType.PIGLIN, new BlockPos(1, 2, 3));
        Piglin friend = mob(helper, EntityType.PIGLIN, new BlockPos(3, 2, 1));
        for (Piglin p : List.of(hunter, hunter2)) {
            p.getBrain().setMemory(MemoryModuleType.NEAREST_VISIBLE_HUNTABLE_HOGLIN, hoglin);
            p.getBrain().setMemory(MemoryModuleType.NEAREST_VISIBLE_ADULT_PIGLINS, List.of(friend));
        }
        boolean started = StartHuntingHoglin.create().tryStart(level, hunter, level.getGameTime());
        check(started, "native: a piglin with a visible friend that hasn't hunted starts the hunt");
        boolean old = withSwitch(ParityConfig.NATIVE_PIGLIN_GROUP_HUNTING, false,
            () -> StartHuntingHoglin.create().tryStart(level, hunter2, level.getGameTime()));
        check(!old, "switch off: 1.21.1 never hunts while another adult is visible");
        helper.succeed();
    }

    // ------------------------------------------------------------------ HOS-P11

    @GameTest(template = T)
    public static void undead_zoglin_babies(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 at = helper.absoluteVec(new Vec3(3.5, 2, 3.5));
        int babies = 0;
        int oldBabies = 0;
        for (int i = 0; i < 200; i++) {
            Zoglin zoglin = EntityType.ZOGLIN.create(level);
            zoglin.setPos(at);
            zoglin.finalizeSpawn(level, level.getCurrentDifficultyAt(zoglin.blockPosition()), MobSpawnType.SPAWN_EGG, null);
            if (zoglin.isBaby()) {
                babies++;
            }
            Zoglin old = EntityType.ZOGLIN.create(level);
            old.setPos(at);
            withSwitch(ParityConfig.NATIVE_ZOGLIN_BABIES, false,
                () -> old.finalizeSpawn(level, level.getCurrentDifficultyAt(old.blockPosition()), MobSpawnType.SPAWN_EGG, null));
            if (old.isBaby()) {
                oldBabies++;
            }
        }
        check(babies > 15 && babies < 70, "native: about 20% baby zoglins, got " + babies + "/200");
        check(oldBabies == 0, "switch off: 1.21.1 zoglins are never babies");
        helper.succeed();
    }

    // ------------------------------------------------------------------ HOS-P12

    @GameTest(template = T)
    public static void undead_peaceful_piglin_no_sound_spam(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Piglin piglin = mob(helper, EntityType.PIGLIN, new BlockPos(3, 2, 3));
        piglin.setNoAi(false);
        set(piglin, net.minecraft.world.entity.monster.piglin.AbstractPiglin.class, "timeInOverworld", 400);
        int sounds = withDifficulty(level.getServer(), Difficulty.PEACEFUL, () -> {
            try (UndeadPacketCapture capture = new UndeadPacketCapture(level, piglin.position())) {
                invoke(piglin, Piglin.class, "customServerAiStep", new Class<?>[0]);
                return (int) capture.of(ClientboundSoundPacket.class).stream()
                    .filter(p -> p.getSound().value() == SoundEvents.PIGLIN_CONVERTED_TO_ZOMBIFIED)
                    .count();
            }
        });
        check(sounds == 0, "native: no zombification sound on Peaceful, got " + sounds);
        piglin.discard();
        helper.succeed();
    }

    // ------------------------------------------------------------------ HOS-P13

    @GameTest(template = T)
    public static void undead_piglin_inventory_slots(GameTestHelper helper) {
        Piglin piglin = mob(helper, EntityType.PIGLIN, new BlockPos(3, 2, 3));
        SlotAccess slot = piglin.getSlot(300);
        check(slot.set(new ItemStack(Items.GOLD_INGOT)), "native: slot 300 is the piglin's first inventory slot");
        check(piglin.getInventory().getItem(0).is(Items.GOLD_INGOT), "the gold ingot is in the inventory");
        check(piglin.getSlot(307) != SlotAccess.NULL && piglin.getSlot(308) == SlotAccess.NULL, "slots 300-307 only");
        withSwitch(ParityConfig.NATIVE_PIGLIN_INVENTORY_SLOTS, false, () -> {
            check(piglin.getSlot(301) == SlotAccess.NULL, "switch off: 1.21.1 has no piglin inventory slots");
            return null;
        });
        helper.succeed();
    }

    // ------------------------------------------------------------------ HOS-P15

    @GameTest(template = T)
    public static void undead_zoglin_warden_spawn_placements(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        check(SpawnPlacements.getPlacementType(EntityType.ZOGLIN) == SpawnPlacementTypes.ON_GROUND, "native zoglins spawn on the ground");
        helper.setBlock(new BlockPos(4, 2, 3), Blocks.GLOWSTONE);
        BlockPos pos = helper.absolutePos(new BlockPos(3, 2, 3));
        helper.runAfterDelay(10, () -> {
            boolean lit = withDifficulty(level.getServer(), Difficulty.NORMAL,
                () -> SpawnPlacements.checkSpawnRules(EntityType.WARDEN, level, MobSpawnType.NATURAL, pos, level.getRandom()));
            check(!lit, "native: natural wardens need darkness");
            boolean old = withSwitch(ParityConfig.NATIVE_UNDEAD_SPAWN_PLACEMENTS, false, () -> withDifficulty(level.getServer(), Difficulty.NORMAL,
                () -> SpawnPlacements.checkSpawnRules(EntityType.WARDEN, level, MobSpawnType.NATURAL, pos, level.getRandom())));
            check(old, "switch off: 1.21.1 wardens only need a spawnable block (mob rule "
                + Mob.checkMobSpawnRules(EntityType.WARDEN, level, MobSpawnType.NATURAL, pos, level.getRandom()) + ", below "
                + level.getBlockState(pos.below()) + ", has placement " + SpawnPlacements.hasPlacement(EntityType.WARDEN) + ")");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------ HOS-P16

    @GameTest(template = T)
    public static void undead_piglin_crossbow_pose(GameTestHelper helper) {
        Piglin piglin = mob(helper, EntityType.PIGLIN, new BlockPos(3, 2, 3));
        piglin.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.CROSSBOW));
        piglin.setAggressive(true);
        check(piglin.getArmPose() == PiglinArmPose.DEFAULT, "native: an empty crossbow is not raised");
        withSwitch(ParityConfig.NATIVE_PIGLIN_ARM_POSE, false, () -> {
            check(piglin.getArmPose() == PiglinArmPose.CROSSBOW_HOLD, "switch off: 1.21.1 raises any crossbow while aggressive");
            return null;
        });
        ItemStack loaded = new ItemStack(Items.CROSSBOW);
        loaded.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.of(new ItemStack(Items.ARROW)));
        piglin.setItemSlot(EquipmentSlot.MAINHAND, loaded);
        piglin.setAggressive(false);
        check(piglin.getArmPose() == PiglinArmPose.CROSSBOW_HOLD, "native: a loaded crossbow is raised even when calm");
        helper.succeed();
    }

    // ------------------------------------------------------------------ HOS-S02

    @GameTest(template = T)
    public static void undead_leashed_hoglin_never_despawns(GameTestHelper helper) {
        helper.setBlock(new BlockPos(1, 2, 1), Blocks.OAK_FENCE);
        Hoglin hoglin = mob(helper, EntityType.HOGLIN, new BlockPos(3, 2, 3));
        check(!hoglin.requiresCustomPersistence(), "setup: an unleashed hoglin may despawn");
        LeashFenceKnotEntity knot = LeashFenceKnotEntity.getOrCreateKnot(helper.getLevel(), helper.absolutePos(new BlockPos(1, 2, 1)));
        hoglin.setLeashedTo(knot, true);
        check(hoglin.requiresCustomPersistence(), "native: a leashed hoglin never despawns");
        withSwitch(ParityConfig.NATIVE_LEASH_PERSISTENCE, false, () -> {
            check(!hoglin.requiresCustomPersistence(), "switch off: 1.21.1 leashed hoglins despawn");
            return null;
        });
        hoglin.dropLeash(true, false);
        helper.succeed();
    }

    // ------------------------------------------------------------------ HOS-S06

    @GameTest(template = T)
    public static void undead_block_immunity_tags(GameTestHelper helper) {
        check(!EntityType.STRAY.isBlockDangerous(Blocks.POWDER_SNOW.defaultBlockState()), "strays: #stray_immune_to powder snow");
        check(EntityType.SKELETON.isBlockDangerous(Blocks.POWDER_SNOW.defaultBlockState()), "skeletons fear powder snow");
        check(!EntityType.WITHER_SKELETON.isBlockDangerous(Blocks.WITHER_ROSE.defaultBlockState()), "wither skeletons: #wither_skeleton_immune_to");
        check(!EntityType.WITHER.isBlockDangerous(Blocks.WITHER_ROSE.defaultBlockState()), "wither: #wither_immune_to");
        check(EntityType.ZOMBIE.isBlockDangerous(Blocks.WITHER_ROSE.defaultBlockState()), "zombies fear wither roses");
        helper.succeed();
    }

    // ------------------------------------------------------------------ HOS-M01 / M02 / M03

    @GameTest(template = T)
    public static void undead_mob_mace_smash(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Zombie zombie = mob(helper, EntityType.ZOMBIE, new BlockPos(2, 2, 3));
        zombie.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.MACE));
        IronGolem golem = mob(helper, EntityType.IRON_GOLEM, new BlockPos(3, 2, 3));
        Villager bystander = mob(helper, EntityType.VILLAGER, new BlockPos(5, 2, 3));
        zombie.fallDistance = 6.0F;
        float before = golem.getHealth();
        check(zombie.doHurtTarget(golem), "the zombie hits");
        float dealt = before - golem.getHealth();
        DamageSource source = golem.getLastDamageSource();
        check(source != null && source.is(UndeadParity.MACE_SMASH), "native: a falling mob's mace hit is mace_smash damage");
        float base = (float) zombie.getAttributeValue(Attributes.ATTACK_DAMAGE);
        check(Math.abs(dealt - (base + 18.0F)) < 0.01F, "native: fall bonus 12 + 2 x 3 = 18 on top of " + base + ", dealt " + dealt);
        check(Math.abs(zombie.getDeltaMovement().y - 0.01) < 1.0E-6, "native: the smash stops the fall at 0.01");
        check(((ImpulseContext) zombie).vbparity$impulseGraceTime() == 40 && ((ImpulseContext) zombie).vbparity$impulseImpactPos() != null,
            "native: the smash opens a 40-tick impulse context");
        check(bystander.getDeltaMovement().y >= 0.69, "native: the smash pushes nearby mobs up by 0.7, got " + bystander.getDeltaMovement().y);
        golem.setHealth(golem.getMaxHealth());
        withSwitch(ParityConfig.NATIVE_MOB_MACE_SMASH, false, () -> withSwitch(ParityConfig.NATIVE_MACE_SMASH_DAMAGE_TYPE, false, () -> {
            golem.invulnerableTime = 0;
            zombie.fallDistance = 6.0F;
            zombie.setDeltaMovement(0.0, -0.5, 0.0);
            float h = golem.getHealth();
            zombie.doHurtTarget(golem);
            check(Math.abs((h - golem.getHealth()) - base) < 0.01F, "switch off: 1.21.1 mobs get no mace bonus");
            check(!golem.getLastDamageSource().is(UndeadParity.MACE_SMASH), "switch off: plain mob attack");
            check(zombie.getDeltaMovement().y < 0.0, "switch off: no smash");
            return null;
        }));
        // HOS-M03, player side
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.MACE));
        player.moveTo(helper.absoluteVec(new Vec3(3.5, 2, 1.5)));
        player.fallDistance = 3.0F;
        golem.invulnerableTime = 0;
        player.attack(golem);
        check(golem.getLastDamageSource() != null && golem.getLastDamageSource().is(UndeadParity.MACE_SMASH), "native: a player's smash is mace_smash damage");
        helper.succeed();
    }

    // ------------------------------------------------------------------ HOS-M04

    @SuppressWarnings("unchecked")
    @GameTest(template = T)
    public static void undead_mace_knockback_predicate(GameTestHelper helper) {
        Player attacker = helper.makeMockPlayer(GameType.SURVIVAL);
        ServerPlayer victim = inLevelPlayer(helper);
        try {
            maceKnockbackChecks(helper, attacker, victim);
        } finally {
            victim.server.getPlayerList().remove(victim);
        }
        helper.succeed();
    }

    @SuppressWarnings("unchecked")
    private static void maceKnockbackChecks(GameTestHelper helper, Player attacker, ServerPlayer victim) {
        Player flyer = helper.makeMockPlayer(GameType.CREATIVE);
        flyer.getAbilities().flying = true;
        Wolf pet = mob(helper, EntityType.WOLF, new BlockPos(3, 2, 3));
        pet.tame(victim);
        for (Player p : List.of(attacker, victim, flyer)) {
            p.moveTo(helper.absoluteVec(new Vec3(3.5, 2, 3.5)));
        }
        java.util.function.Predicate<LivingEntity> predicate = (java.util.function.Predicate<LivingEntity>) invoke(null, MaceItem.class, "knockbackPredicate",
            new Class<?>[]{Player.class, Entity.class}, attacker, victim);
        check(!predicate.test(flyer), "native: creative-flying players are not knocked back");
        check(!predicate.test(pet), "native: the hit player's pets are not knocked back");
        withSwitch(ParityConfig.NATIVE_MACE_KNOCKBACK_PREDICATE, false, () -> {
            java.util.function.Predicate<LivingEntity> old = (java.util.function.Predicate<LivingEntity>) invoke(null, MaceItem.class, "knockbackPredicate",
                new Class<?>[]{Player.class, Entity.class}, attacker, victim);
            check(old.test(flyer) && old.test(pet), "switch off: 1.21.1 pushes them");
            return null;
        });
    }

    /** A survival server player in level.players(), so owner lookups by UUID find it. Remove it when done. */
    private static ServerPlayer inLevelPlayer(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "vbp-undead-test"), false);
        ServerPlayer player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        return player;
    }

    // ------------------------------------------------------------------ HOS-B15

    @GameTest(template = T)
    public static void undead_mob_damage_spares_items_without_griefing(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Zombie zombie = mob(helper, EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        GameRules.BooleanValue rule = level.getGameRules().getRule(GameRules.RULE_MOBGRIEFING);
        boolean previous = rule.get();
        rule.set(false, level.getServer());
        try {
            ItemEntity item = new ItemEntity(level, helper.absoluteVec(new Vec3(3.5, 2, 3.5)).x, helper.absoluteVec(new Vec3(3.5, 2, 3.5)).y,
                helper.absoluteVec(new Vec3(3.5, 2, 3.5)).z, new ItemStack(Items.DIAMOND));
            level.addFreshEntity(item);
            check(!item.hurt(level.damageSources().mobAttack(zombie), 100.0F) && !item.isRemoved(), "native: mob damage leaves items alone with mobGriefing off");
            withSwitch(ParityConfig.NATIVE_ITEM_MOB_GRIEFING, false, () -> {
                item.hurt(level.damageSources().mobAttack(zombie), 100.0F);
                check(item.isRemoved(), "switch off: 1.21.1 destroys the item");
                return null;
            });
            ItemEntity other = new ItemEntity(level, item.getX(), item.getY(), item.getZ(), new ItemStack(Items.DIAMOND));
            level.addFreshEntity(other);
            other.hurt(level.damageSources().generic(), 100.0F);
            check(other.isRemoved(), "damage not caused by a mob still destroys items");
        } finally {
            rule.set(previous, level.getServer());
        }
        helper.succeed();
    }
}
