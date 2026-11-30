package com.coolfreeze23.vbparity.rentity;

import static com.coolfreeze23.vbparity.rentity.RTest.check;
import static com.coolfreeze23.vbparity.rentity.RTest.near;
import static com.coolfreeze23.vbparity.rentity.RTest.withSwitch;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.animal.sniffer.Sniffer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.vehicle.Minecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Residual entity parity (findings/residual-entity.md): LivingEntity and the shared Mob / Animal / horse / player parts. */
@GameTestHolder(VBParity.MOD_ID)
@PrefixGameTestTemplate(false)
public class REntityLivingTests {
    private static final String BOX = "vblocks_box";

    static {
        RTest.listen();
    }

    private static <T extends Entity> T still(GameTestHelper h, EntityType<T> type, Vec3 pos) {
        T entity = h.spawn(type, pos);
        if (entity instanceof Mob mob) {
            mob.setNoAi(true);
        }
        return entity;
    }

    private static void fill(GameTestHelper h, net.minecraft.world.level.block.Block block, int x0, int y0, int z0, int x1, int y1, int z1) {
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    h.setBlock(x, y, z, block);
                }
            }
        }
    }

    private static FakePlayer fake(GameTestHelper h, ItemStack held) {
        FakePlayer player = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "rentity-fake"));
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        return player;
    }

    // ------------------------------------------------------------------ RES-ENT-L01

    @GameTest(template = BOX, timeoutTicks = 40)
    public static void rent_respiration_draws_nothing_on_land(GameTestHelper h) {
        Cow plain = still(h, EntityType.COW, new Vec3(3.5, 2, 3.5));
        Cow helmet = still(h, EntityType.COW, new Vec3(8.5, 2, 8.5));
        helmet.getAttribute(Attributes.OXYGEN_BONUS).setBaseValue(3.0);
        RTest.CountingRandom a = new RTest.CountingRandom(1L);
        RTest.CountingRandom b = new RTest.CountingRandom(1L);
        RTest.setEntityRandom(plain, a);
        RTest.setEntityRandom(helmet, b);
        h.runAfterDelay(20, () -> {
            check(b.count() == a.count(), "Respiration on land drew " + (b.count() - a.count()) + " extra entity-random numbers in 20 ticks");
            h.succeed();
        });
    }

    @GameTest(template = BOX, timeoutTicks = 40)
    public static void rent_drowning_hit_draws_nothing(GameTestHelper h) {
        fill(h, Blocks.WATER, 2, 2, 2, 4, 4, 4);
        fill(h, Blocks.WATER, 9, 2, 9, 11, 4, 11);
        Cow on = still(h, EntityType.COW, new Vec3(3.5, 2, 3.5));
        Cow off = still(h, EntityType.COW, new Vec3(10.5, 2, 10.5));
        RTest.CountingRandom a = new RTest.CountingRandom(2L);
        RTest.CountingRandom b = new RTest.CountingRandom(2L);
        h.runAfterDelay(3, () -> {
            on.setAirSupply(-19);
            RTest.setEntityRandom(on, a);
            on.baseTick();
            int onDraws = a.count();
            off.setAirSupply(-19);
            RTest.setEntityRandom(off, b);
            withSwitch(ParityConfig.NATIVE_BREATHING, false, off::baseTick);
            int offDraws = b.count();
            check(on.getAirSupply() == 0 && off.getAirSupply() == 0, "the cows did not take a drowning hit");
            check(offDraws - onDraws == 48, "a drowning hit drew " + (offDraws - onDraws) + " fewer numbers than the 48 bubble draws of 1.21.1");
            h.succeed();
        });
    }

    // ------------------------------------------------------------------ RES-ENT-L02

    @GameTest(template = BOX, timeoutTicks = 40)
    public static void rent_water_breathing_refills_air(GameTestHelper h) {
        fill(h, Blocks.WATER, 2, 2, 2, 4, 4, 4);
        fill(h, Blocks.LAVA, 9, 2, 9, 11, 4, 11);
        Cow diver = still(h, EntityType.COW, new Vec3(3.5, 2, 3.5));
        Cow lava = still(h, EntityType.COW, new Vec3(10.5, 2, 10.5));
        diver.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 400));
        h.runAfterDelay(3, () -> {
            diver.setAirSupply(100);
            lava.setAirSupply(100);
            h.runAfterDelay(3, () -> {
                check(diver.getAirSupply() > 100, "Water Breathing under water does not refill air (" + diver.getAirSupply() + ")");
                check(lava.getAirSupply() > 100, "eyes in lava do not refill air (" + lava.getAirSupply() + ")");
                lava.discard();
                h.succeed();
            });
        });
    }

    // ------------------------------------------------------------------ RES-ENT-L03

    @GameTest(template = BOX, timeoutTicks = 40)
    public static void rent_input_decays_before_ai(GameTestHelper h) {
        Zombie zombie = h.spawn(EntityType.ZOMBIE, new Vec3(3.5, 2, 3.5));
        Zombie old = h.spawn(EntityType.ZOMBIE, new Vec3(10.5, 2, 10.5));
        h.runAfterDelay(2, () -> {
            zombie.getMoveControl().setWantedPosition(zombie.getX() + 30.0, zombie.getY(), zombie.getZ() + 30.0, 1.0);
            zombie.aiStep();
            check(zombie.getSpeed() > 0.0F, "test setup: the move control did not run");
            near(zombie.getSpeed(), zombie.zza, 1.0E-7, "forward input after aiStep (native: decayed before the AI)");
            old.getMoveControl().setWantedPosition(old.getX() + 30.0, old.getY(), old.getZ() + 30.0, 1.0);
            withSwitch(ParityConfig.NATIVE_INPUT_ORDER, false, old::aiStep);
            near(old.getSpeed() * 0.98F, old.zza, 1.0E-7, "switch off: 1.21.1 decay after the AI");
            h.succeed();
        });
    }

    // ------------------------------------------------------------------ RES-ENT-L04

    @GameTest(template = BOX, batch = "rentity_player", timeoutTicks = 60)
    public static void rent_steered_mount_runs_no_ai(GameTestHelper h) {
        Horse horse = h.spawn(EntityType.HORSE, new Vec3(3.5, 2, 3.5));
        horse.setTamed(true);
        horse.equipSaddle(new ItemStack(Items.SADDLE), null);
        ServerPlayer player = RTest.player(h, new Vec3(3.5, 2, 3.5), 60);
        int before;
        int after;
        boolean steered;
        try {
            player.startRiding(horse, true);
            steered = horse.getControllingPassenger() == player;
            before = (int) RTest.get(horse, LivingEntity.class, "noActionTime");
            for (int i = 0; i < 5; i++) {
                horse.aiStep();
            }
            after = (int) RTest.get(horse, LivingEntity.class, "noActionTime");
        } finally {
            player.stopRiding();
            RTest.remove(player);
        }
        check(steered, "the player does not steer the horse");
        check(after == before, "the steered horse ran its AI (noActionTime " + before + " -> " + after + ")");
        h.succeed();
    }

    // ------------------------------------------------------------------ RES-ENT-L05

    @GameTest(template = BOX, timeoutTicks = 40)
    public static void rent_effect_particles_draw_nothing_on_server(GameTestHelper h) {
        Cow plain = still(h, EntityType.COW, new Vec3(3.5, 2, 3.5));
        Cow fast = still(h, EntityType.COW, new Vec3(8.5, 2, 8.5));
        fast.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400));
        h.runAfterDelay(2, () -> {
            RTest.CountingRandom a = new RTest.CountingRandom(3L);
            RTest.CountingRandom b = new RTest.CountingRandom(3L);
            RTest.setEntityRandom(plain, a);
            RTest.setEntityRandom(fast, b);
            h.runAfterDelay(20, () -> {
                check(b.count() == a.count(), "effect particles drew " + (b.count() - a.count()) + " entity-random numbers on the server");
                h.succeed();
            });
        });
    }

    // ------------------------------------------------------------------ RES-ENT-L06 / S01

    @GameTest(template = BOX)
    public static void rent_spawn_yaw_from_entity_random(GameTestHelper h) {
        Cow cow = EntityType.COW.create(h.getLevel());
        float expected = RTest.lastFloat(cow.getRandom()) * (float) (Math.PI * 2);
        check(cow.getYRot() == expected, "the spawn yaw " + cow.getYRot() + " is not the entity random's draw " + expected);
        h.succeed();
    }

    @GameTest(template = BOX)
    public static void rent_goat_sensor_delays_from_entity_random(GameTestHelper h) {
        Goat goat = EntityType.GOAT.create(h.getLevel());
        List<net.minecraft.world.entity.ai.sensing.Sensor<?>> sensors =
            List.copyOf(((com.coolfreeze23.vbparity.ai.mixin.BrainAccessor) goat.getBrain()).vbp$sensors().values());
        long seed = RTest.seedOf(goat.getRandom());
        for (int i = sensors.size() - 1; i >= 0; i--) {
            com.coolfreeze23.vbparity.ai.mixin.SensorAccessor sensor = (com.coolfreeze23.vbparity.ai.mixin.SensorAccessor) sensors.get(i);
            int expected = RTest.intFromSeed(seed, sensor.vbp$scanRate());
            check(sensor.vbp$timeToTick() == expected, "sensor " + i + " starts after " + sensor.vbp$timeToTick() + " ticks, not the goat's own draw " + expected);
            seed = RTest.previousSeed(seed);
        }
        float yaw = (int) (seed >> 24) * 5.9604645E-8F * (float) (Math.PI * 2);
        check(goat.getYRot() == yaw, "the goat's yaw is not the draw before its sensor delays");
        h.succeed();
    }

    // ------------------------------------------------------------------ RES-ENT-L08

    @GameTest(template = BOX)
    public static void rent_health_defaults_to_loaded_max(GameTestHelper h) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "minecraft:zombie");
        ListTag attributes = new ListTag();
        CompoundTag maxHealth = new CompoundTag();
        maxHealth.putString("id", "minecraft:max_health");
        maxHealth.putDouble("base", 100.0);
        attributes.add(maxHealth);
        tag.put("attributes", attributes);
        Entity zombie = EntityType.loadEntityRecursive(tag, h.getLevel(), e -> e);
        check(zombie instanceof LivingEntity living && living.getHealth() == 100.0F, "a zombie loaded with max_health 100 and no Health has "
            + (zombie instanceof LivingEntity living ? living.getHealth() : -1));
        h.succeed();
    }

    // ------------------------------------------------------------------ RES-ENT-L09

    @GameTest(template = BOX, timeoutTicks = 40)
    public static void rent_dismount_finds_free_spot(GameTestHelper h) {
        Minecart cart = h.spawn(EntityType.MINECART, new Vec3(3.5, 2, 3.5));
        cart.setNoGravity(true);
        Zombie zombie = still(h, EntityType.ZOMBIE, new Vec3(3.5, 2, 3.5));
        zombie.startRiding(cart, true);
        h.runAfterDelay(1, () -> {
            double offset = zombie.getY() - cart.getY();
            double headTop = h.absolutePos(new BlockPos(0, 5, 0)).getY() + 0.25;
            cart.setPos(cart.getX(), headTop - zombie.getBbHeight() - offset, cart.getZ());
            cart.setDeltaMovement(Vec3.ZERO);
            h.runAfterDelay(1, () -> {
                near(headTop, zombie.getBoundingBox().maxY, 0.05, "rider head height");
                h.setBlock(3, 5, 3, Blocks.STONE);
                cart.discard();
                boolean free = h.getLevel().noCollision(zombie);
                zombie.discard();
                check(free, "the rider of a removed cart was left inside a block");
                h.succeed();
            });
        });
    }

    // ------------------------------------------------------------------ RES-ENT-L10

    @GameTest(template = BOX, timeoutTicks = 20)
    public static void rent_mob_compass_loses_lodestone(GameTestHelper h) {
        Zombie zombie = still(h, EntityType.ZOMBIE, new Vec3(3.5, 2, 3.5));
        ItemStack compass = new ItemStack(Items.COMPASS);
        BlockPos gone = h.absolutePos(new BlockPos(8, 2, 8));
        compass.set(DataComponents.LODESTONE_TRACKER, new LodestoneTracker(Optional.of(GlobalPos.of(h.getLevel().dimension(), gone)), true));
        zombie.setItemSlot(EquipmentSlot.MAINHAND, compass);
        h.runAfterDelay(2, () -> {
            LodestoneTracker tracker = zombie.getMainHandItem().get(DataComponents.LODESTONE_TRACKER);
            check(tracker != null && tracker.target().isEmpty(), "a zombie's compass keeps the target of a missing lodestone");
            h.succeed();
        });
    }

    // ------------------------------------------------------------------ RES-ENT-L11

    @GameTest(template = BOX, timeoutTicks = 20)
    public static void rent_broken_armor_gives_no_armor(GameTestHelper h) {
        Zombie zombie = still(h, EntityType.ZOMBIE, new Vec3(3.5, 2, 3.5));
        ItemStack chest = new ItemStack(Items.DIAMOND_CHESTPLATE);
        chest.setDamageValue(chest.getMaxDamage());
        zombie.setItemSlot(EquipmentSlot.CHEST, chest);
        h.runAfterDelay(2, () -> {
            check(zombie.getArmorValue() == 2, "a broken diamond chestplate still gives armor (" + zombie.getArmorValue() + ")");
            h.succeed();
        });
    }

    // ------------------------------------------------------------------ RES-ENT-M01

    @GameTest(template = BOX)
    public static void rent_feeding_eat_sounds(GameTestHelper h) {
        Frog frog = still(h, EntityType.FROG, new Vec3(2.5, 2, 2.5));
        frog.mobInteract(fake(h, new ItemStack(Items.SLIME_BALL, 10)), InteractionHand.MAIN_HAND);
        check(RTest.sounds(h, SoundEvents.FROG_EAT, frog.position(), 0.5) == 1, "feeding a frog played " + RTest.sounds(h, SoundEvents.FROG_EAT, frog.position(), 0.5) + " eat sounds");
        Goat goat = still(h, EntityType.GOAT, new Vec3(8.5, 2, 2.5));
        goat.mobInteract(fake(h, new ItemStack(Items.WHEAT, 10)), InteractionHand.MAIN_HAND);
        check(RTest.sounds(h, SoundEvents.GOAT_EAT, goat.position(), 0.5) == 2, "feeding a goat played " + RTest.sounds(h, SoundEvents.GOAT_EAT, goat.position(), 0.5) + " eat sounds, not 2");
        Sniffer sniffer = still(h, EntityType.SNIFFER, new Vec3(8.5, 2, 10.5));
        sniffer.mobInteract(fake(h, new ItemStack(Items.TORCHFLOWER_SEEDS, 10)), InteractionHand.MAIN_HAND);
        check(RTest.sounds(h, SoundEvents.SNIFFER_EAT, sniffer.position(), 0.5) == 2, "feeding a sniffer played " + RTest.sounds(h, SoundEvents.SNIFFER_EAT, sniffer.position(), 0.5) + " eat sounds, not 2");
        h.succeed();
    }

    // ------------------------------------------------------------------ RES-ENT-M02

    private static int saddlesAfterDeath(GameTestHelper h, Vec3 pos) {
        Horse horse = h.spawn(EntityType.HORSE, pos);
        horse.setTamed(true);
        horse.equipSaddle(new ItemStack(Items.SADDLE), null);
        horse.kill();
        AABB box = new AABB(horse.position(), horse.position()).inflate(3.0);
        List<ItemEntity> items = h.getLevel().getEntitiesOfClass(ItemEntity.class, box, e -> e.getItem().is(Items.SADDLE));
        items.forEach(Entity::discard);
        return items.size();
    }

    @GameTest(template = BOX, batch = "rentity_mobloot")
    public static void rent_horse_saddle_follows_mob_loot(GameTestHelper h) {
        GameRules.BooleanValue rule = h.getLevel().getGameRules().getRule(GameRules.RULE_DOMOBLOOT);
        boolean old = rule.get();
        int withoutLoot;
        int withLoot;
        try {
            rule.set(false, h.getLevel().getServer());
            withoutLoot = saddlesAfterDeath(h, new Vec3(3.5, 2, 3.5));
            rule.set(true, h.getLevel().getServer());
            withLoot = saddlesAfterDeath(h, new Vec3(10.5, 2, 10.5));
        } finally {
            rule.set(old, h.getLevel().getServer());
        }
        check(withoutLoot == 0, "a saddled horse dropped its saddle with doMobLoot off");
        check(withLoot == 1, "a saddled horse dropped " + withLoot + " saddles with doMobLoot on");
        h.succeed();
    }

    // ------------------------------------------------------------------ RES-ENT-M03

    @GameTest(template = BOX)
    public static void rent_loaded_mob_cannot_pick_up_loot(GameTestHelper h) {
        for (String id : new String[] {"fox", "panda", "dolphin"}) {
            CompoundTag tag = new CompoundTag();
            tag.putString("id", "minecraft:" + id);
            Entity mob = EntityType.loadEntityRecursive(tag, h.getLevel(), e -> e);
            check(mob instanceof Mob m && !m.canPickUpLoot(), "a " + id + " loaded without CanPickUpLoot can pick up loot");
        }
        CompoundTag piglin = new CompoundTag();
        piglin.putString("id", "minecraft:piglin");
        check(EntityType.loadEntityRecursive(piglin, h.getLevel(), e -> e) instanceof Mob p && p.canPickUpLoot(), "a loaded piglin cannot pick up loot");
        h.succeed();
    }

    // ------------------------------------------------------------------ RES-ENT-M04

    @GameTest(template = BOX)
    public static void rent_zombie_refuses_mount_gear(GameTestHelper h) {
        Zombie zombie = still(h, EntityType.ZOMBIE, new Vec3(3.5, 2, 3.5));
        zombie.setCanPickUpLoot(true);
        for (ItemStack gear : new ItemStack[] {new ItemStack(Items.SADDLE), new ItemStack(Items.IRON_HORSE_ARMOR), new ItemStack(Items.WOLF_ARMOR),
            new ItemStack(Items.WHITE_CARPET)}) {
            ItemStack taken = zombie.equipItemIfPossible(gear);
            check(taken.isEmpty() && zombie.getMainHandItem().isEmpty(), "a zombie picked up " + gear);
        }
        check(!zombie.equipItemIfPossible(new ItemStack(Items.IRON_SWORD)).isEmpty(), "a zombie no longer picks up a sword");
        Zombie old = still(h, EntityType.ZOMBIE, new Vec3(8.5, 2, 8.5));
        old.setCanPickUpLoot(true);
        withSwitch(ParityConfig.NATIVE_MOB_ITEM_PICKUP, false, () -> old.equipItemIfPossible(new ItemStack(Items.SADDLE)));
        check(old.getMainHandItem().is(Items.SADDLE), "switch off: the 1.21.1 zombie does not take a saddle");
        h.succeed();
    }

    // ------------------------------------------------------------------ RES-ENT-M05

    @GameTest(template = BOX, batch = "rentity_player", timeoutTicks = 40)
    public static void rent_riding_player_not_on_ground(GameTestHelper h) {
        Pig pig = still(h, EntityType.PIG, new Vec3(3.5, 2, 3.5));
        ServerPlayer player = RTest.player(h, new Vec3(3.5, 2, 3.5), 40);
        boolean nativeGround;
        try {
            player.startRiding(pig, true);
            player.setOnGround(true);
            tickPlayer(player);
            nativeGround = player.onGround();
        } finally {
            player.stopRiding();
            RTest.remove(player);
        }
        check(!nativeGround, "a player riding a pig is on the ground");
        h.succeed();
    }

    /** Player.tick through doTick; the test connection has no mod channels, so later payload sends in the tick may throw. */
    private static void tickPlayer(ServerPlayer player) {
        // Player.tick only (ServerPlayer.doTick would start chunk and waypoint tracking for the test connection)
        try {
            java.lang.invoke.MethodHandles.privateLookupIn(ServerPlayer.class, java.lang.invoke.MethodHandles.lookup())
                .findSpecial(net.minecraft.world.entity.player.Player.class, "tick", java.lang.invoke.MethodType.methodType(void.class), ServerPlayer.class)
                .invoke(player);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new net.minecraft.gametest.framework.GameTestAssertException("Player.tick: " + e);
        }
    }

    // ------------------------------------------------------------------ RES-ENT-M06

    private static int loadedAge(GameTestHelper h, String id) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "minecraft:" + id);
        tag.putInt("Age", -24000);
        Entity mob = EntityType.loadEntityRecursive(tag, h.getLevel(), e -> e);
        return mob instanceof net.minecraft.world.entity.AgeableMob ageable ? ageable.getAge() : 1;
    }

    /** 1.21.1 frogs and parrots already report isBaby() false; natively Age is not loaded either, so they can breed. */
    @GameTest(template = BOX)
    public static void rent_frogs_and_parrots_load_no_age(GameTestHelper h) {
        check(loadedAge(h, "frog") == 0, "a frog loaded with Age -24000 has age " + loadedAge(h, "frog"));
        check(loadedAge(h, "parrot") == 0, "a parrot loaded with Age -24000 has age " + loadedAge(h, "parrot"));
        int off = withSwitch(ParityConfig.NATIVE_MOB_DATA, false, () -> loadedAge(h, "frog"));
        check(off == -24000, "switch off: the frog's Age is not loaded");
        h.succeed();
    }

    // ------------------------------------------------------------------ RES-ENT-M07

    @GameTest(template = BOX)
    public static void rent_horse_rider_faces_horse(GameTestHelper h) {
        Horse horse = still(h, EntityType.HORSE, new Vec3(3.5, 2, 3.5));
        horse.setYRot(90.0F);
        horse.setYHeadRot(90.0F);
        horse.yHeadRotO = 90.0F;
        Zombie zombie = still(h, EntityType.ZOMBIE, new Vec3(3.5, 2, 3.5));
        zombie.setYRot(0.0F);
        zombie.yRotO = 0.0F;
        zombie.startRiding(horse, true);
        float yaw = zombie.getYRot();
        float old = zombie.yRotO;
        zombie.stopRiding();
        check(yaw == 90.0F && old == 90.0F, "a horse rider keeps its own yaw (" + yaw + ", old " + old + ")");
        h.succeed();
    }

    // ------------------------------------------------------------------ RES-ENT-S03

    @GameTest(template = BOX)
    public static void rent_end_respawn_keeps_permanent_modifiers(GameTestHelper h) {
        FakePlayer oldPlayer = fake(h, ItemStack.EMPTY);
        FakePlayer newPlayer = fake(h, ItemStack.EMPTY);
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(VBParity.MOD_ID, "rentity_test_health");
        oldPlayer.getAttribute(Attributes.MAX_HEALTH).addPermanentModifier(new AttributeModifier(id, 20.0, AttributeModifier.Operation.ADD_VALUE));
        oldPlayer.setHealth(40.0F);
        newPlayer.restoreFrom(oldPlayer, true);
        double max = newPlayer.getAttribute(Attributes.MAX_HEALTH).getValue();
        float health = newPlayer.getHealth();
        oldPlayer.getAttribute(Attributes.MAX_HEALTH).removeModifier(id);
        newPlayer.getAttribute(Attributes.MAX_HEALTH).removeModifier(id);
        check(max == 40.0, "the permanent max_health modifier was lost on the End-exit respawn (max " + max + ")");
        check(health == 40.0F, "health was clamped on the End-exit respawn (" + health + ")");
        h.succeed();
    }
}
