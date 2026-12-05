package com.coolfreeze23.vbparity.rentity;

import static com.coolfreeze23.vbparity.rentity.RTest.check;
import static com.coolfreeze23.vbparity.rentity.RTest.near;
import static com.coolfreeze23.vbparity.rentity.RTest.withSwitch;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.core.ClientLoaded;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PortalProcessor;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.entity.vehicle.Minecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BubbleColumnBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Residual entity-engine parity (findings/residual-entity.md): Entity, vehicles, orbs, items, projectiles. */
@GameTestHolder(VBParity.MOD_ID)
@PrefixGameTestTemplate(false)
public class REntityEngineTests {
    private static final String BOX = "vblocks_box";
    private static final String AIR = "ghast_big";

    static {
        RTest.listen();
    }

    private static <T extends Entity> T still(GameTestHelper h, EntityType<T> type, Vec3 pos) {
        T entity = h.spawn(type, pos);
        if (entity instanceof net.minecraft.world.entity.Mob mob) {
            mob.setNoAi(true);
        }
        return entity;
    }

    // ------------------------------------------------------------------ RES-ENT-P01

    @GameTest(template = BOX, timeoutTicks = 60)
    public static void rent_xp_orb_burns_in_lava(GameTestHelper h) {
        for (int x = 1; x <= 6; x++) {
            for (int z = 1; z <= 6; z++) {
                h.setBlock(x, 2, z, Blocks.LAVA);
            }
        }
        Vec3 pos = h.absoluteVec(new Vec3(3.5, 2.2, 3.5));
        ExperienceOrb orb = new ExperienceOrb(h.getLevel(), pos.x, pos.y, pos.z, 1);
        orb.setDeltaMovement(Vec3.ZERO);
        h.getLevel().addFreshEntity(orb);
        h.succeedWhen(() -> check(orb.isRemoved(), "an experience orb in lava is not destroyed (it never touches blocks)"));
    }

    // ------------------------------------------------------------------ RES-ENT-P08

    @SuppressWarnings("unchecked")
    @GameTest(template = BOX, timeoutTicks = 80)
    public static void rent_boat_bubble_column_same_tick(GameTestHelper h) {
        for (int x = 2; x <= 4; x++) {
            for (int z = 2; z <= 4; z++) {
                h.setBlock(x, 2, z, Blocks.WATER);
                h.setBlock(x, 3, z, Blocks.WATER);
            }
        }
        h.setBlock(3, 1, 3, Blocks.SOUL_SAND);
        h.setBlock(3, 2, 3, Blocks.BUBBLE_COLUMN.defaultBlockState().setValue(BubbleColumnBlock.DRAG_DOWN, false));
        h.setBlock(3, 3, 3, Blocks.BUBBLE_COLUMN.defaultBlockState().setValue(BubbleColumnBlock.DRAG_DOWN, false));
        Vec3 pos = h.absoluteVec(new Vec3(3.5, 3.6, 3.5));
        Boat boat = new Boat(h.getLevel(), pos.x, pos.y, pos.z);
        h.getLevel().addFreshEntity(boat);
        EntityDataAccessor<Integer> bubbleTime = (EntityDataAccessor<Integer>) RTest.get(null, Boat.class, "DATA_ID_BUBBLE_TIME");
        int[] first = {0};
        h.onEachTick(() -> {
            int t = boat.getEntityData().get(bubbleTime);
            if (first[0] == 0 && t != 0) {
                first[0] = t;
            }
        });
        h.succeedWhen(() -> {
            check(first[0] != 0, "the boat never reached the bubble column");
            check(first[0] == 59, "the bubble column timer is set and consumed in the same tick (59 after the first tick), saw " + first[0]);
            boat.discard();
        });
    }

    // ------------------------------------------------------------------ RES-ENT-E01 / P03

    @GameTest(template = BOX)
    public static void rent_portal_cooldowns(GameTestHelper h) {
        Level level = h.getLevel();
        check(new Minecart(level, 0, 0, 0).getDimensionChangingDelay() == 10, "minecart portal cooldown is not 10");
        check(new Boat(level, 0, 0, 0).getDimensionChangingDelay() == 10, "boat portal cooldown is not 10");
        check(new Snowball(level, 0, 0, 0).getDimensionChangingDelay() == 2, "snowball portal cooldown is not 2");
        check(new Arrow(level, 0, 0, 0, new ItemStack(Items.ARROW), null).getDimensionChangingDelay() == 2, "arrow portal cooldown is not 2");
        withSwitch(ParityConfig.NATIVE_PORTAL_COOLDOWNS, false, () -> {
            check(new Minecart(level, 0, 0, 0).getDimensionChangingDelay() == 300, "switch off: minecart cooldown is not 300");
            check(new Snowball(level, 0, 0, 0).getDimensionChangingDelay() == 300, "switch off: snowball cooldown is not 300");
        });
        h.succeed();
    }

    // ------------------------------------------------------------------ RES-ENT-E02

    @GameTest(template = BOX)
    public static void rent_fire_rest_and_lightning(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Cow cow = still(h, EntityType.COW, new Vec3(3.5, 2, 3.5));
        check(cow.getRemainingFireTicks() == 0, "a fresh cow rests at " + cow.getRemainingFireTicks() + " fire ticks, not 0");
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        bolt.moveTo(cow.position());
        cow.thunderHit(level, bolt);
        check(cow.getRemainingFireTicks() < 20, "lightning set the cow on fire for " + cow.getRemainingFireTicks() + " ticks");
        cow.clearFire();
        withSwitch(ParityConfig.NATIVE_FIRE_IMMUNE_TICKS, false, () -> {
            Cow old = still(h, EntityType.COW, new Vec3(5.5, 2, 5.5));
            check(old.getRemainingFireTicks() == -1, "switch off: a fresh cow does not rest at -1");
            old.thunderHit(level, bolt);
            check(old.getRemainingFireTicks() == 160, "switch off: lightning does not ignite for 160 ticks, saw " + old.getRemainingFireTicks());
            old.clearFire();
        });
        h.succeed();
    }

    // ------------------------------------------------------------------ RES-ENT-E03

    private static CompoundTag pigWithZombie() {
        CompoundTag pig = new CompoundTag();
        pig.putString("id", "minecraft:pig");
        CompoundTag zombie = new CompoundTag();
        zombie.putString("id", "minecraft:zombie");
        ListTag passengers = new ListTag();
        passengers.add(zombie);
        pig.put("Passengers", passengers);
        return pig;
    }

    @GameTest(template = BOX)
    public static void rent_loaded_riders_mount_silently(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Vec3 pos = h.absoluteVec(new Vec3(3.5, 2, 3.5));
        Entity pig = EntityType.loadEntityRecursive(pigWithZombie(), level, e -> {
            e.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
            return e;
        });
        check(pig != null && pig.getFirstPassenger() != null, "the pig was not loaded with its rider");
        check(RTest.events(GameEvent.ENTITY_MOUNT, pig.getFirstPassenger()) == 0, "a rider loaded with its vehicle emitted entity_mount");
        Zombie zombie = EntityType.ZOMBIE.create(level);
        Pig vehicle = EntityType.PIG.create(level);
        zombie.moveTo(pos);
        vehicle.moveTo(pos);
        check(zombie.startRiding(vehicle, true), "the zombie could not ride the pig");
        check(RTest.events(GameEvent.ENTITY_MOUNT, zombie) == 1, "a zombie that starts riding does not emit entity_mount");
        withSwitch(ParityConfig.NATIVE_MOUNT_EVENTS, false, () -> {
            Entity old = EntityType.loadEntityRecursive(pigWithZombie(), level, e -> {
                e.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
                return e;
            });
            check(RTest.events(GameEvent.ENTITY_MOUNT, old.getFirstPassenger()) == 1, "switch off: a loaded rider does not emit entity_mount");
        });
        h.succeed();
    }

    // ------------------------------------------------------------------ RES-ENT-E04

    @GameTest(template = BOX)
    public static void rent_tp_zeroes_absolute_motion(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Cow cow = still(h, EntityType.COW, new Vec3(3.5, 2, 3.5));
        Vec3 to = h.absoluteVec(new Vec3(6.5, 2, 6.5));
        cow.setDeltaMovement(0.5, 0.25, 0.5);
        cow.teleportTo(level, to.x, to.y, to.z, EnumSet.of(RelativeMovement.X), 0.0F, 0.0F);
        near(0.5, cow.getDeltaMovement().x, 1.0E-9, "relative x keeps its motion");
        near(0.0, cow.getDeltaMovement().z, 1.0E-9, "absolute z motion after /tp");
        near(0.0, cow.getDeltaMovement().y, 1.0E-9, "absolute y motion after /tp");
        withSwitch(ParityConfig.NATIVE_ENTITY_TELEPORT, false, () -> {
            cow.setDeltaMovement(0.5, 0.25, 0.5);
            cow.teleportTo(level, to.x, to.y, to.z, EnumSet.noneOf(RelativeMovement.class), 0.0F, 0.0F);
            near(0.5, cow.getDeltaMovement().z, 1.0E-9, "switch off: /tp keeps the motion");
        });
        h.succeed();
    }

    @GameTest(template = BOX, timeoutTicks = 200)
    public static void rent_tp_other_dimension_keeps_riders(GameTestHelper h) {
        ServerLevel nether = h.getLevel().getServer().getLevel(Level.NETHER);
        Pig pig = still(h, EntityType.PIG, new Vec3(3.5, 2, 3.5));
        Zombie zombie = still(h, EntityType.ZOMBIE, new Vec3(3.5, 2, 3.5));
        zombie.startRiding(pig, true);
        UUID pigId = pig.getUUID();
        nether.setChunkForced(0, 0, true);
        try {
            pig.teleportTo(nether, 8.5, 100.0, 8.5, Set.of(), 0.0F, 0.0F);
            Entity moved = RTest.joined(pigId);
            check(moved != null, "the pig is not in the nether");
            int riders = moved.getPassengers().size();
            moved.getPassengers().forEach(Entity::discard);
            moved.discard();
            if (!zombie.isRemoved()) {
                zombie.discard();
            }
            check(riders == 1, "the rider was left behind by a cross-dimension /tp");
        } finally {
            nether.setChunkForced(0, 0, false);
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ RES-ENT-E05

    @GameTest(template = BOX, batch = "rentity_player", timeoutTicks = 200)
    public static void rent_spectator_follows_through_dimension(GameTestHelper h) {
        ServerLevel nether = h.getLevel().getServer().getLevel(Level.NETHER);
        Cow cow = still(h, EntityType.COW, new Vec3(3.5, 2, 3.5));
        ServerPlayer spectator = RTest.player(h, new Vec3(5.5, 2, 5.5), 200);
        spectator.setGameMode(GameType.SPECTATOR);
        spectator.setCamera(cow);
        nether.setChunkForced(0, 0, true);
        try {
            cow.teleportTo(nether, 8.5, 100.0, 8.5, Set.of(), 0.0F, 0.0F);
            boolean followed = spectator.level() == nether;
            boolean released = spectator.getCamera() == spectator;
            Entity moved = RTest.joined(cow.getUUID());
            if (moved != null) {
                moved.discard();
            }
            check(followed, "the spectator stayed behind when the entity it watched changed dimension");
            check(released, "the spectator's camera was not released");
        } finally {
            RTest.remove(spectator);
            nether.setChunkForced(0, 0, false);
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ RES-ENT-E06

    @GameTest(template = BOX, batch = "rentity_player", timeoutTicks = 100)
    public static void rent_end_exit_needs_credits(GameTestHelper h) {
        ServerLevel overworld = h.getLevel().getServer().overworld();
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        Minecart cart = h.spawn(EntityType.MINECART, new Vec3(3.5, 2, 3.5));
        ServerPlayer player = RTest.player(h, new Vec3(3.5, 2, 3.5), 100);
        boolean refused;
        boolean allowed;
        boolean switchOff;
        try {
            player.startRiding(cart, true);
            player.seenCredits = false;
            refused = !cart.canChangeDimensions(end, overworld);
            player.seenCredits = true;
            allowed = cart.canChangeDimensions(end, overworld);
            player.seenCredits = false;
            switchOff = withSwitch(ParityConfig.NATIVE_ENTITY_TELEPORT, false, () -> cart.canChangeDimensions(end, overworld));
        } finally {
            player.stopRiding();
            RTest.remove(player);
        }
        check(refused, "a cart with a player who has not seen the credits may leave the End");
        check(allowed, "a cart with a player who saw the credits is refused");
        check(switchOff, "switch off: the cart is refused");
        h.succeed();
    }

    // ------------------------------------------------------------------ RES-ENT-E07

    @GameTest(template = BOX)
    public static void rent_no_physics_move_clears_collisions(GameTestHelper h) {
        Cow cow = still(h, EntityType.COW, new Vec3(3.5, 2, 3.5));
        cow.noPhysics = true;
        cow.horizontalCollision = true;
        cow.verticalCollision = true;
        cow.minorHorizontalCollision = true;
        cow.move(MoverType.SELF, new Vec3(0.1, 0.0, 0.0));
        check(!cow.horizontalCollision && !cow.verticalCollision && !cow.minorHorizontalCollision, "a no-physics move kept the collision flags");
        cow.noPhysics = false;
        h.succeed();
    }

    // ------------------------------------------------------------------ RES-ENT-E08

    @GameTest(template = BOX, timeoutTicks = 40)
    public static void rent_boat_rider_touches_water_above(GameTestHelper h) {
        Vec3 pos = h.absoluteVec(new Vec3(3.5, 2.0, 3.5));
        Boat boat = new Boat(h.getLevel(), pos.x, pos.y, pos.z);
        h.getLevel().addFreshEntity(boat);
        Zombie zombie = still(h, EntityType.ZOMBIE, new Vec3(3.5, 2, 3.5));
        zombie.startRiding(boat, true);
        for (int x = 2; x <= 4; x++) {
            for (int z = 2; z <= 4; z++) {
                h.setBlock(x, 3, z, Blocks.WATER);
            }
        }
        h.runAfterDelay(2, () -> {
            boolean inWater = zombie.isInWater();
            zombie.discard();
            boat.discard();
            check(inWater, "a boat rider whose body above the boat is in water is not in water");
            h.succeed();
        });
    }

    // ------------------------------------------------------------------ RES-ENT-E09

    @GameTest(template = BOX, timeoutTicks = 20)
    public static void rent_ignite_clears_freeze(GameTestHelper h) {
        Cow cow = still(h, EntityType.COW, new Vec3(3.5, 2, 3.5));
        cow.setTicksFrozen(100);
        cow.igniteForTicks(100);
        check(cow.getTicksFrozen() == 0, "igniting did not clear the freeze ticks");
        Cow burning = still(h, EntityType.COW, new Vec3(6.5, 2, 6.5));
        burning.setRemainingFireTicks(100);
        burning.setTicksFrozen(50);
        h.runAfterDelay(1, () -> {
            check(burning.getTicksFrozen() > 0, "a burning entity was thawed by baseTick");
            burning.clearFire();
            h.succeed();
        });
    }

    // ------------------------------------------------------------------ RES-ENT-E10 / E11

    @GameTest(template = BOX, timeoutTicks = 20)
    public static void rent_thaw_in_lava_fizzes(GameTestHelper h) {
        h.setBlock(3, 2, 3, Blocks.LAVA);
        Cow cow = still(h, EntityType.COW, new Vec3(3.5, 2, 3.5));
        cow.setTicksFrozen(100);
        h.runAfterDelay(3, () -> {
            check(RTest.sounds(h, SoundEvents.GENERIC_EXTINGUISH_FIRE, cow.position(), 3.0) >= 1, "thawing in lava played no extinguish sound");
            cow.discard();
            h.succeed();
        });
    }

    @GameTest(template = BOX, timeoutTicks = 20)
    public static void rent_silent_entity_fizzes(GameTestHelper h) {
        h.setBlock(3, 2, 3, Blocks.WATER);
        Cow cow = still(h, EntityType.COW, new Vec3(3.5, 2, 3.5));
        cow.setSilent(true);
        cow.setRemainingFireTicks(100);
        Cow potion = still(h, EntityType.COW, new Vec3(10.5, 2, 10.5));
        potion.setRemainingFireTicks(100);
        potion.extinguishFire();
        check(RTest.sounds(h, SoundEvents.GENERIC_EXTINGUISH_FIRE, potion.position(), 1.0) >= 1, "a water potion on a burning cow is silent");
        h.runAfterDelay(3, () -> {
            check(RTest.sounds(h, SoundEvents.GENERIC_EXTINGUISH_FIRE, cow.position(), 3.0) >= 1, "a silent cow put out by water is silent");
            h.succeed();
        });
    }

    // ------------------------------------------------------------------ RES-ENT-E12

    @GameTest(template = BOX)
    public static void rent_pitch_clamped(GameTestHelper h) {
        Cow cow = still(h, EntityType.COW, new Vec3(3.5, 2, 3.5));
        cow.setXRot(150.0F);
        near(90.0, cow.getXRot(), 1.0E-6, "pitch");
        cow.setXRot(-400.0F);
        near(-40.0, cow.getXRot(), 1.0E-4, "wrapped pitch");
        withSwitch(ParityConfig.NATIVE_ROTATION_CLAMP, false, () -> {
            cow.setXRot(150.0F);
            near(150.0, cow.getXRot(), 1.0E-6, "switch off: pitch");
        });
        h.succeed();
    }

    // ------------------------------------------------------------------ RES-ENT-E13

    @GameTest(template = BOX)
    public static void rent_first_portal_block_wins(GameTestHelper h) {
        Cow cow = still(h, EntityType.COW, new Vec3(3.5, 2, 3.5));
        Portal portal = (Portal) Blocks.NETHER_PORTAL;
        BlockPos a = h.absolutePos(new BlockPos(1, 2, 1));
        BlockPos b = h.absolutePos(new BlockPos(2, 2, 1));
        BlockPos c = h.absolutePos(new BlockPos(3, 2, 1));
        cow.setAsInsidePortal(portal, a);
        cow.portalProcess.setAsInsidePortalThisTick(false);
        cow.setAsInsidePortal(portal, b);
        cow.setAsInsidePortal(portal, c);
        BlockPos entry = cow.portalProcess.getEntryPosition();
        cow.portalProcess = null;
        check(entry.equals(b), "the last portal block of the tick set the entry position: " + entry + " (first was " + b + ")");
        h.succeed();
    }

    // ------------------------------------------------------------------ RES-ENT-E14

    @GameTest(template = BOX)
    public static void rent_cannot_ride_unsaved_entity(GameTestHelper h) {
        Cow cow = still(h, EntityType.COW, new Vec3(3.5, 2, 3.5));
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(h.getLevel());
        bolt.moveTo(cow.position());
        boolean rode = cow.startRiding(bolt, true);
        cow.stopRiding();
        check(!rode, "a cow could ride a lightning bolt");
        h.succeed();
    }

    // ------------------------------------------------------------------ RES-ENT-E15

    private static Horse steeredHorse(GameTestHelper h, ServerPlayer player) {
        Horse horse = h.spawn(EntityType.HORSE, new Vec3(3.5, 2, 3.5));
        horse.setTamed(true);
        horse.equipSaddle(new ItemStack(Items.SADDLE), null);
        player.startRiding(horse, true);
        ServerGamePacketListenerImpl connection = player.connection;
        RTest.set(connection, ServerGamePacketListenerImpl.class, "awaitingPositionFromClient", null);
        RTest.set(connection, ServerGamePacketListenerImpl.class, "lastVehicle", horse);
        for (String axis : new String[] {"X", "Y", "Z"}) {
            double v = axis.equals("X") ? horse.getX() : axis.equals("Y") ? horse.getY() : horse.getZ();
            RTest.set(connection, ServerGamePacketListenerImpl.class, "vehicleFirstGood" + axis, v);
            RTest.set(connection, ServerGamePacketListenerImpl.class, "vehicleLastGood" + axis, v);
        }
        if (connection instanceof ClientLoaded.State state) {
            state.vbp$markClientLoaded();
        }
        return horse;
    }

    /** {health lost, fall distance left} after one vehicle move packet. */
    private static float[] fallAfterMove(GameTestHelper h, Vec3 playerPos, Boolean clientOnGround) {
        ServerPlayer player = RTest.player(h, playerPos, 100);
        Horse horse;
        try {
            horse = steeredHorse(h, player);
            check(horse.getControllingPassenger() == player, "the player does not steer the horse");
        } catch (RuntimeException e) {
            RTest.remove(player);
            throw e;
        }
        float health = horse.getHealth();
        horse.fallDistance = 12.0F;
        horse.setOnGround(false);
        try {
            if (clientOnGround != null) {
                ((VehicleAuthority.State) player.connection).vbp$setPendingVehicleOnGround(clientOnGround);
            }
            player.connection.handleMoveVehicle(new ServerboundMoveVehiclePacket(horse));
            return new float[] {health - horse.getHealth(), horse.fallDistance};
        } finally {
            player.stopRiding();
            RTest.remove(player);
            horse.discard();
        }
    }

    @GameTest(template = BOX, batch = "rentity_player", timeoutTicks = 100)
    public static void rent_vehicle_ground_from_client(GameTestHelper h) {
        float[] airborne = fallAfterMove(h, new Vec3(3.5, 2, 3.5), Boolean.FALSE);
        check(airborne[0] == 0.0F, "the server took fall damage although the client reported the horse airborne (lost " + airborne[0] + ")");
        check(airborne[1] == 12.0F, "the server landed the horse although the client reported it airborne (fall distance " + airborne[1] + ")");
        float[] landed = fallAfterMove(h, new Vec3(3.5, 2, 3.5), Boolean.TRUE);
        check(landed[0] > 0.0F, "the client's landing did not deal fall damage");
        h.succeed();
    }

    @GameTest(template = BOX, timeoutTicks = 100)
    public static void rent_vehicle_ground_vanilla_client(GameTestHelper h) {
        float[] vanilla = fallAfterMove(h, new Vec3(3.5, 2, 3.5), null);
        float[] off = withSwitch(ParityConfig.NATIVE_VEHICLE_CLIENT_AUTHORITY, false, () -> fallAfterMove(h, new Vec3(3.5, 2, 3.5), Boolean.FALSE));
        check(vanilla[1] == 0.0F, "without the client's flag the server no longer lands the horse itself (fall distance " + vanilla[1] + ")");
        check(off[1] == 0.0F && off[0] == vanilla[0], "switch off: the client's flag is still used");
        h.succeed();
    }

    // ------------------------------------------------------------------ RES-ENT-P02

    @GameTest(template = BOX)
    public static void rent_item_drop_spread_from_own_random(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Vec3 pos = h.absoluteVec(new Vec3(3.5, 3, 3.5));
        RTest.CountingRandom random = new RTest.CountingRandom(4L);
        ItemEntity[] item = new ItemEntity[1];
        RTest.withLevelRandom(level, random, () -> item[0] = new ItemEntity(level, pos.x, pos.y, pos.z, new ItemStack(Items.STONE)));
        check(random.count() == 0, "an item drop drew " + random.count() + " numbers from the level random");
        Vec3 v = item[0].getDeltaMovement();
        check(Math.abs(v.x) <= 0.1 && Math.abs(v.z) <= 0.1 && v.y == 0.2, "drop spread out of range: " + v);
        RTest.CountingRandom off = new RTest.CountingRandom(4L);
        withSwitch(ParityConfig.NATIVE_RNG_ORDER, false, () -> RTest.withLevelRandom(level, off, () -> new ItemEntity(level, pos.x, pos.y, pos.z, new ItemStack(Items.STONE))));
        check(off.count() == 2, "switch off: the drop does not take two level draws, saw " + off.count());
        h.succeed();
    }

    // ------------------------------------------------------------------ RES-ENT-P05 / P06

    @GameTest(template = BOX)
    public static void rent_throwable_hits_at_impact_point(GameTestHelper h) {
        Zombie zombie = still(h, EntityType.ZOMBIE, new Vec3(8.5, 2, 8.5));
        zombie.setNoGravity(true);
        Vec3 from = h.absoluteVec(new Vec3(5.5, 3.5, 8.5));
        Snowball ball = new Snowball(h.getLevel(), from.x, from.y, from.z);
        ball.setDeltaMovement(4.0, 0.0, 0.0);
        ball.tickCount = 10;
        HitResult hit = ProjectileUtil.getHitResultOnMoveVector(ball, e -> e == zombie);
        check(hit instanceof EntityHitResult entityHit && entityHit.getEntity() == zombie, "the snowball misses the zombie: " + hit.getType());
        check(hit.getLocation().y > zombie.getY() + 1.0, "the hit point is the zombie's feet, not the impact point: " + hit.getLocation());
        near(zombie.getBoundingBox().minX - 0.3, hit.getLocation().x, 1.0E-6, "impact x on the inflated box");
        // first ticks: no margin, a near miss stays a miss
        Vec3 side = h.absoluteVec(new Vec3(5.5, 3.5, 8.5 + 0.3 + 0.15));
        Snowball close = new Snowball(h.getLevel(), side.x, side.y, side.z);
        close.setDeltaMovement(4.0, 0.0, 0.0);
        close.tickCount = 0;
        check(ProjectileUtil.getHitResultOnMoveVector(close, e -> e == zombie).getType() == HitResult.Type.MISS, "a first-tick snowball 0.15 past the box hits");
        boolean offHits = withSwitch(ParityConfig.NATIVE_PROJECTILE_HIT_TEST, false,
            () -> ProjectileUtil.getHitResultOnMoveVector(close, e -> e == zombie).getType() == HitResult.Type.ENTITY);
        check(offHits, "switch off: the 0.3 margin is gone");
        h.succeed();
    }

    @GameTest(template = BOX, batch = "rentity_border")
    public static void rent_throwable_hits_world_border(GameTestHelper h) {
        WorldBorder border = h.getLevel().getWorldBorder();
        double cx = border.getCenterX();
        double cz = border.getCenterZ();
        double size = border.getSize();
        Vec3 from = h.absoluteVec(new Vec3(3.5, 3.5, 3.5));
        HitResult hit;
        try {
            border.setCenter(from.x + 2.5 - 100.0, from.z);
            border.setSize(200.0);
            Snowball ball = new Snowball(h.getLevel(), from.x, from.y, from.z);
            ball.setDeltaMovement(5.0, 0.0, 0.0);
            hit = ProjectileUtil.getHitResultOnMoveVector(ball, e -> false);
        } finally {
            border.setCenter(cx, cz);
            border.setSize(size);
        }
        check(hit instanceof BlockHitResult && hit.getType() == HitResult.Type.BLOCK, "the snowball flew through the world border");
        near(from.x + 2.5 - 1.0E-5F, hit.getLocation().x, 1.0E-4, "hit on the border");
        h.succeed();
    }

    // ------------------------------------------------------------------ RES-ENT-P07

    @GameTest(template = BOX, timeoutTicks = 40)
    public static void rent_arrow_portal_inside_step(GameTestHelper h) {
        // The target is a husk, not a zombie: the box is open to the sky, and a zombie catches fire on a random daylight
        // tick (Mob.isSunBurnTick) and takes a fire hit, which read as an arrow hit. The check is on the arrow's damage.
        Husk target = still(h, EntityType.HUSK, new Vec3(9.5, 2, 8.5));
        target.setNoGravity(true);
        Vec3 from = h.absoluteVec(new Vec3(5.5, 3.0, 8.5));
        Arrow arrow = new Arrow(h.getLevel(), from.x, from.y, from.z, new ItemStack(Items.ARROW), null);
        arrow.setDeltaMovement(5.0, 0.0, 0.0);
        arrow.setNoGravity(true);
        Portal away = new Portal() {
            @Override
            public DimensionTransition getPortalDestination(ServerLevel level, Entity entity, BlockPos pos) {
                entity.discard();
                return null;
            }
        };
        arrow.portalProcess = new PortalProcessor(away, arrow.blockPosition());
        h.getLevel().addFreshEntity(arrow);
        h.runAfterDelay(3, () -> {
            check(arrow.isRemoved(), "the arrow did not go through the portal");
            DamageSource last = target.getLastDamageSource();
            check(last == null || !last.is(DamageTypes.ARROW), "the arrow hit the mob behind the portal before it teleported");
            h.succeed();
        });
    }
}
