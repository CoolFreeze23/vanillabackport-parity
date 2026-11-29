package com.coolfreeze23.vbparity.vblocks;

import static com.coolfreeze23.vbparity.vblocks.VBlocksTestUtil.T;
import static com.coolfreeze23.vbparity.vblocks.VBlocksTestUtil.check;
import static com.coolfreeze23.vbparity.vblocks.VBlocksTestUtil.withSwitch;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.entity.vehicle.Minecart;
import net.minecraft.world.entity.vehicle.MinecartFurnace;
import net.minecraft.world.entity.vehicle.MinecartTNT;
import net.minecraft.world.inventory.BeaconMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BubbleColumnBlock;
import net.minecraft.world.level.block.EndGatewayBlock;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.entity.TrialSpawnerBlockEntity;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawner;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerData;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerState;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Native entity-facing block behaviour: minecarts, bubble columns, fire, bees, beacons, portals, trial spawners. */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class VBlocksEntityGameTests {
    private static final int FLAGS_SILENT = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    /** VBLK-M01: a rider holding forward pushes a cart at rest by 0.001 per tick. */
    @GameTest(template = T)
    public static void vblocks_minecart_rider_intent(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos railPos = h.absolutePos(new BlockPos(8, 2, 3));
        for (int z = 1; z < 14; z++) {
            level.setBlock(h.absolutePos(new BlockPos(8, 1, z)), Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.NORTH_SOUTH), FLAGS_SILENT);
        }
        Minecart cart = EntityType.MINECART.create(level);
        cart.moveTo(railPos.getX() + 0.5, railPos.getY() + 0.0625, railPos.getZ() + 0.5, 0.0F, 0.0F);
        level.addFreshEntity(cart);
        ServerPlayer player = h.makeMockServerPlayerInLevel();
        player.moveTo(cart.getX(), cart.getY(), cart.getZ(), 0.0F, 0.0F);
        player.startRiding(cart, true);
        player.setDeltaMovement(Vec3.ZERO);
        player.zza = 1.0F;
        player.xxa = 0.0F;
        cart.setDeltaMovement(Vec3.ZERO);
        cart.tick();
        double speed = cart.getDeltaMovement().horizontalDistance();
        check(speed > 1.0E-4 && speed < 0.01, "native: the move intent pushes the cart (0.001 per tick), speed " + speed);
        check(cart.getDeltaMovement().z > 0.0, "native: pushed forward (south at yaw 0)");
        h.succeed();
    }

    /** VBLK-M02 / M-NEW-4: an empty-hand click does not re-aim a running furnace cart, and the push keeps its length. */
    @GameTest(template = T)
    public static void vblocks_furnace_minecart_push(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        MinecartFurnace cart = EntityType.FURNACE_MINECART.create(level);
        cart.moveTo(h.absoluteVec(new Vec3(8.5, 2.0, 8.5)));
        level.addFreshEntity(cart);
        Player player = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        player.moveTo(cart.getX() - 2.0, cart.getY(), cart.getZ());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COAL));
        cart.interact(player, InteractionHand.MAIN_HAND);
        check(Math.abs(cart.xPush - 2.0) < 1.0E-6 && Math.abs(cart.zPush) < 1.0E-6, "refuel aims away from the player: " + cart.xPush + " " + cart.zPush);
        player.moveTo(cart.getX(), cart.getY(), cart.getZ() - 3.0);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        cart.interact(player, InteractionHand.MAIN_HAND);
        check(Math.abs(cart.xPush - 2.0) < 1.0E-6 && Math.abs(cart.zPush) < 1.0E-6, "native: an empty hand does not re-aim the cart");

        cart.setDeltaMovement(0.1, 0.0, 0.0);
        VBlocksTestUtil.invoke(MinecartFurnace.class, cart, "applyNaturalSlowdown", new Class<?>[0]);
        check(Math.abs(cart.xPush - 2.0) < 1.0E-6, "native: the push keeps its length 2, got " + cart.xPush);
        h.succeed();
    }

    /** VBLK-M03: with mobGriefing off, a creeper explosion is ignored by minecarts. */
    @GameTest(template = T)
    public static void vblocks_vehicle_ignores_mob_explosion(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Minecart cart = h.spawn(EntityType.MINECART, new Vec3(4.5, 2.0, 4.5));
        Creeper creeper = h.spawn(EntityType.CREEPER, new Vec3(6.5, 2.0, 4.5));
        Explosion explosion = new Explosion(level, creeper, creeper.getX(), creeper.getY(), creeper.getZ(), 3.0F, false, Explosion.BlockInteraction.KEEP);
        GameRules.BooleanValue griefing = level.getGameRules().getRule(GameRules.RULE_MOBGRIEFING);
        boolean previous = griefing.get();
        try {
            griefing.set(false, level.getServer());
            check(cart.ignoreExplosion(explosion), "native: mobGriefing off, the cart ignores the creeper");
            check(!withSwitch(ParityConfig.NATIVE_VEHICLE_EXPLOSIONS, false, () -> cart.ignoreExplosion(explosion)), "switch off: 1.21.1 does not ignore it");
            griefing.set(true, level.getServer());
            check(!cart.ignoreExplosion(explosion), "mobGriefing on: not ignored");
        } finally {
            griefing.set(previous, level.getServer());
        }
        h.succeed();
    }

    /** Trace M-NEW-1 / M-NEW-8 / M-NEW-6 / M-NEW-10: minecart known movement, mount result, saved flags, speed caps. */
    @GameTest(template = T)
    public static void vblocks_minecart_details(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Minecart cart = h.spawn(EntityType.MINECART, new Vec3(4.5, 2.0, 10.5));
        cart.setDeltaMovement(2.0, 0.1, -2.0);
        Vec3 known = cart.getKnownMovement();
        check(known.x == 0.4 && known.z == -0.4, "native: known movement clamped to 0.4, got " + known);

        ServerPlayer player = h.makeMockServerPlayerInLevel();
        player.moveTo(cart.getX(), cart.getY(), cart.getZ());
        InteractionResult result = cart.interact(player, InteractionHand.MAIN_HAND);
        check(player.getVehicle() == cart, "the player mounts");
        check(result == InteractionResult.PASS, "native: mounting returns PASS on the server, got " + result);

        CompoundTag tag = new CompoundTag();
        cart.saveWithoutId(tag);
        check(tag.contains("FlippedRotation") && tag.contains("HasTicked"), "native: FlippedRotation and HasTicked are saved");

        BlockPos rail = h.absolutePos(new BlockPos(10, 2, 10));
        level.setBlock(rail, Blocks.RAIL.defaultBlockState(), FLAGS_SILENT);
        Minecart onRail = EntityType.MINECART.create(level);
        onRail.moveTo(rail.getX() + 0.5, rail.getY(), rail.getZ() + 0.5);
        level.addFreshEntity(onRail);
        check(onRail.getMaxSpeedWithRail() == 0.4, "native: double rail cap 0.4, got " + onRail.getMaxSpeedWithRail());
        h.succeed();
    }

    /** Trace M-NEW-3 / M-NEW-2: a wither skull's explosion does not light a TNT cart; a cart lit by a player keeps the source. */
    @GameTest(template = T)
    public static void vblocks_tnt_minecart_sources(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        WitherSkull skull = EntityType.WITHER_SKULL.create(level);
        DamageSource skullBlast = level.damageSources().explosion(skull, null);
        boolean ignites = (boolean) VBlocksTestUtil.invoke(MinecartTNT.class, null, "damageSourceIgnitesTnt", new Class<?>[] {DamageSource.class}, skullBlast);
        check(!ignites, "native: a non-burning projectile does not ignite the cart");

        MinecartTNT cart = h.spawn(EntityType.TNT_MINECART, new Vec3(6.5, 2.0, 6.5));
        cart.setDeltaMovement(0.3, 0.0, 0.0);
        Player player = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        cart.destroy(level.damageSources().playerAttack(player));
        check(cart.isPrimed(), "a fast cart hit by a player primes");
        Object source = VBlocksTestUtil.field(MinecartTNT.class, cart, "vbp$ignitionSource");
        check(source instanceof DamageSource ds && ds.getEntity() == player, "native: the ignition source names the player");
        cart.discard();
        h.succeed();
    }

    /** Trace A-NEW-5: a projectile in a bubble column gets the unclamped push; the strong push applies under a torch too. */
    @GameTest(template = T)
    public static void vblocks_bubble_column_entities(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos column = h.absolutePos(new BlockPos(4, 3, 4));
        BlockState up = Blocks.BUBBLE_COLUMN.defaultBlockState().setValue(BubbleColumnBlock.DRAG_DOWN, false);
        level.setBlock(column, up, FLAGS_SILENT);
        level.setBlock(column.above(), Blocks.WATER.defaultBlockState(), FLAGS_SILENT);
        Snowball snowball = h.spawn(EntityType.SNOWBALL, new Vec3(4.5, 3.5, 4.5));
        snowball.setDeltaMovement(0.0, 1.0, 0.0);
        up.entityInside(level, column, snowball);
        check(Math.abs(snowball.getDeltaMovement().y - 1.06) < 1.0E-9, "native: projectile +0.06 unclamped, got " + snowball.getDeltaMovement().y);

        BlockPos column2 = h.absolutePos(new BlockPos(8, 3, 4));
        level.setBlock(column2, up, FLAGS_SILENT);
        level.setBlock(column2.above(), Blocks.TORCH.defaultBlockState(), FLAGS_SILENT);
        Cow cow = h.spawn(EntityType.COW, new Vec3(8.5, 3.5, 4.5));
        cow.setDeltaMovement(0.0, 1.0, 0.0);
        up.entityInside(level, column2, cow);
        check(Math.abs(cow.getDeltaMovement().y - 1.1) < 1.0E-9, "native: the strong push (no collision above), got " + cow.getDeltaMovement().y);
        h.succeed();
    }

    /** Trace A-NEW-4: fire re-ignites an entity that is already burning for 8 seconds. */
    @GameTest(template = T)
    public static void vblocks_fire_reignites(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos fire = h.absolutePos(new BlockPos(4, 2, 8));
        level.setBlock(fire, Blocks.FIRE.defaultBlockState(), FLAGS_SILENT);
        Cow cow = h.spawn(EntityType.COW, new Vec3(4.5, 2.0, 8.5));
        cow.setRemainingFireTicks(10);
        level.getBlockState(fire).entityInside(level, fire, cow);
        check(cow.getRemainingFireTicks() == 160, "native: re-ignited to 160, got " + cow.getRemainingFireTicks());
        Cow other = h.spawn(EntityType.COW, new Vec3(4.5, 2.0, 8.5));
        other.setRemainingFireTicks(10);
        withSwitch(ParityConfig.NATIVE_FIRE_CONTACT, false, () -> level.getBlockState(fire).entityInside(level, fire, other));
        check(other.getRemainingFireTicks() == 11, "switch off: 1.21.1 adds one, got " + other.getRemainingFireTicks());
        h.succeed();
    }

    /** VBLK-X03: an explosion on a beehive angers nearby bees at a player. */
    @GameTest(template = T)
    public static void vblocks_beehive_explosion_anger(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos hive = h.absolutePos(new BlockPos(8, 2, 8));
        level.setBlock(hive, Blocks.BEEHIVE.defaultBlockState(), 3);
        Bee bee = h.spawn(EntityType.BEE, new Vec3(10.5, 3.0, 8.5));
        ServerPlayer player = h.makeMockServerPlayerInLevel();
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.moveTo(Vec3.atCenterOf(hive).add(2.0, 0.0, 2.0));
        Explosion explosion = new Explosion(level, null, hive.getX(), hive.getY(), hive.getZ(), 2.0F, false, Explosion.BlockInteraction.DESTROY);
        level.getBlockState(hive).onExplosionHit(level, hive, explosion, (stack, p) -> { });
        check(bee.getTarget() == player, "native: the bee targets the player");
        h.succeed();
    }

    /** Trace E-NEW-4: a leashed bee entering a hive drops its lead. */
    @GameTest(template = T)
    public static void vblocks_bee_drops_lead(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos hive = h.absolutePos(new BlockPos(4, 2, 12));
        level.setBlock(hive, Blocks.BEEHIVE.defaultBlockState(), 3);
        Bee bee = h.spawn(EntityType.BEE, new Vec3(4.5, 3.0, 11.0));
        Cow holder = h.spawn(EntityType.COW, new Vec3(6.5, 2.0, 12.5));
        bee.setLeashedTo(holder, true);
        ((BeehiveBlockEntity) level.getBlockEntity(hive)).addOccupant(bee);
        check(!level.getEntitiesOfClass(ItemEntity.class, new AABB(hive).inflate(3), e -> e.getItem().is(Items.LEAD)).isEmpty(), "native: the lead drops");
        h.succeed();
    }

    /** Trace E-NEW-3: an invalid beacon pair is refused and the payment is kept. */
    @GameTest(template = T)
    public static void vblocks_beacon_validation(GameTestHelper h) {
        Player player = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        SimpleContainerData data = new SimpleContainerData(3);
        data.set(0, 1);
        BeaconMenu menu = new BeaconMenu(1, player.getInventory(), data, ContainerLevelAccess.NULL);
        menu.getSlot(0).set(new ItemStack(Items.IRON_INGOT));
        menu.updateEffects(Optional.of(MobEffects.REGENERATION), Optional.empty());
        check(menu.hasPayment(), "native: the payment is kept");
        check(menu.getPrimaryEffect() == null, "native: nothing is set");
        h.succeed();
    }

    /** Trace E-NEW-5 / E-NEW-6: a spawn egg retypes a trial spawner for good; spawning off keeps tracked mobs. */
    @GameTest(template = T)
    public static void vblocks_trial_spawner_egg_and_reset(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(new BlockPos(12, 2, 12));
        level.setBlock(pos, Blocks.TRIAL_SPAWNER.defaultBlockState(), 3);
        TrialSpawnerBlockEntity be = (TrialSpawnerBlockEntity) level.getBlockEntity(pos);
        be.setEntityId(EntityType.COW, level.random);
        TrialSpawner spawner = be.getTrialSpawner();
        check(spawner.getNormalConfig().spawnPotentialsDefinition().unwrap().size() == 1, "native: one spawn potential");
        check(spawner.getNormalConfig().spawnPotentialsDefinition().unwrap().get(0).data().getEntityToSpawn().getString("id").equals("minecraft:cow"),
            "native: the potential is the egg's entity");

        TrialSpawnerData data = spawner.getData();
        @SuppressWarnings("unchecked")
        java.util.Set<UUID> mobs = (java.util.Set<UUID>) VBlocksTestUtil.field(TrialSpawnerData.class, data, "currentMobs");
        mobs.add(UUID.randomUUID());
        GameRules.BooleanValue spawning = level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING);
        boolean previous = spawning.get();
        try {
            spawning.set(false, level.getServer());
            VBlocksTestUtil.invoke(TrialSpawnerState.class, TrialSpawnerState.ACTIVE, "tickAndGetNext",
                new Class<?>[] {BlockPos.class, TrialSpawner.class, ServerLevel.class}, pos, spawner, level);
        } finally {
            spawning.set(previous, level.getServer());
        }
        check(!mobs.isEmpty(), "native: tracked mobs are kept when spawning is off");
        h.succeed();
    }

    /** Trace D-NEW-3: an ender pearl leaves an end gateway at rest. */
    @GameTest(template = T)
    public static void vblocks_end_gateway_pearl_rest(GameTestHelper h) {
        ThrownEnderpearl pearl = EntityType.ENDER_PEARL.create(h.getLevel());
        Vec3 exit = (Vec3) VBlocksTestUtil.invoke(EndGatewayBlock.class, null, "calculateExitMovement", new Class<?>[] {net.minecraft.world.entity.Entity.class}, pearl);
        check(exit.equals(Vec3.ZERO), "native: pearl exits at rest, got " + exit);
        h.succeed();
    }

    /** Trace N-NEW-1 / N-NEW-2: a right-angle portal exit keeps forward motion; a delay of 0 is not raised to 1. */
    @GameTest(template = T)
    public static void vblocks_nether_portal_exit(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos corner = h.absolutePos(new BlockPos(4, 2, 4));
        level.setBlock(corner, Blocks.NETHER_PORTAL.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.Z), FLAGS_SILENT);
        Cow cow = h.spawn(EntityType.COW, new Vec3(2.5, 2.0, 2.5));
        net.minecraft.BlockUtil.FoundRectangle rectangle = new net.minecraft.BlockUtil.FoundRectangle(corner, 2, 3);
        DimensionTransition transition = (DimensionTransition) VBlocksTestUtil.invoke(NetherPortalBlock.class, null, "createDimensionTransition",
            new Class<?>[] {ServerLevel.class, net.minecraft.BlockUtil.FoundRectangle.class, Direction.Axis.class, Vec3.class,
                net.minecraft.world.entity.Entity.class, Vec3.class, float.class, float.class, DimensionTransition.PostDimensionTransition.class},
            level, rectangle, Direction.Axis.X, new Vec3(0.5, 0.0, 0.0), cow, new Vec3(1.0, 0.0, 0.0), 0.0F, 0.0F, DimensionTransition.DO_NOTHING);
        check(transition.speed().z > 0.9, "native: (1,0,0) rotated by -90 degrees is (0,0,1), got " + transition.speed());

        ServerPlayer player = h.makeMockServerPlayerInLevel();
        player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        GameRules.IntegerValue delay = level.getGameRules().getRule(GameRules.RULE_PLAYERS_NETHER_PORTAL_CREATIVE_DELAY);
        int previous = delay.get();
        try {
            delay.set(0, level.getServer());
            int time = ((NetherPortalBlock) Blocks.NETHER_PORTAL).getPortalTransitionTime(level, player);
            check(time == 0, "native: a delay of 0 stays 0, got " + time);
        } finally {
            delay.set(previous, level.getServer());
        }
        h.succeed();
    }

    /** Trace A-NEW-1: an arrow on amethyst plays only the chime (one random draw). */
    @GameTest(template = T)
    public static void vblocks_amethyst_single_sound(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(new BlockPos(6, 2, 6));
        level.setBlock(pos, Blocks.AMETHYST_BLOCK.defaultBlockState(), FLAGS_SILENT);
        Snowball snowball = h.spawn(EntityType.SNOWBALL, new Vec3(6.5, 3.5, 6.5));
        VBlocksTestUtil.CountingRandom random = new VBlocksTestUtil.CountingRandom();
        VBlocksTestUtil.withLevelRandom(level, random, () -> {
            level.getBlockState(pos).onProjectileHit(level, level.getBlockState(pos),
                new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false), snowball);
            return null;
        });
        check(random.floats == 1, "native: one pitch draw, got " + random.floats);
        h.succeed();
    }

    /** VBLK-E01: turtle eggs draw a nextFloat in the hatch window too (1.21.1 draws nothing there). */
    @GameTest(template = T)
    public static void vblocks_turtle_egg_hatch_roll(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        long dayTime = level.getDayTime();
        VBlocksTestUtil.CountingRandom random = new VBlocksTestUtil.CountingRandom();
        boolean result;
        try {
            level.setDayTime(dayTime - Math.floorMod(dayTime, 24000L) + 21500L);
            result = VBlocksTestUtil.withLevelRandom(level, random, () -> (boolean) VBlocksTestUtil.invoke(
                net.minecraft.world.level.block.TurtleEggBlock.class, Blocks.TURTLE_EGG, "shouldUpdateHatchLevel",
                new Class<?>[] {net.minecraft.world.level.Level.class}, level));
        } finally {
            level.setDayTime(dayTime);
        }
        check(result, "inside the window the egg always updates");
        check(random.floats == 1, "native: nextFloat drawn inside the window, got " + random.floats);
        h.succeed();
    }

    /** VBLK-E01: furnace XP fractions roll on the level random. */
    @GameTest(template = T)
    public static void vblocks_furnace_xp_level_random(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        VBlocksTestUtil.CountingRandom random = new VBlocksTestUtil.CountingRandom();
        VBlocksTestUtil.withLevelRandom(level, random, () -> VBlocksTestUtil.invoke(net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity.class,
            null, "createExperience", new Class<?>[] {ServerLevel.class, Vec3.class, int.class, float.class},
            level, h.absoluteVec(new Vec3(3, 3.0, 3)), 1, 0.35F));
        check(random.floats == 1, "native: the XP fraction uses the level random, drew " + random.floats);
        h.succeed();
    }
}
