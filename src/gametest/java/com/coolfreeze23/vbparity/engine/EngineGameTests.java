package com.coolfreeze23.vbparity.engine;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.engine.mixin.ChunkMapPlayersAccessor;
import com.coolfreeze23.vbparity.engine.mixin.ExplosionRandomAccessor;
import com.coolfreeze23.vbparity.misc.EndClock;
import com.coolfreeze23.vbparity.misc.mixin.AbstractHorseInventoryAccessor;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.core.ChunkActivity;
import com.coolfreeze23.vbparity.systems.core.mixin.DistanceManagerAccessor;
import com.coolfreeze23.vbparity.systems.core.mixin.ServerLevelEmptyTimeAccessor;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ChunkLevel;
import net.minecraft.server.level.DistanceManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.Ticket;
import net.minecraft.server.level.TicketType;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.entity.projectile.windcharge.WindCharge;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.CustomSpawner;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Residual engine findings (ENG-*): clock order, dimension activity, explosions, borders, collisions, game events. */
@GameTestHolder(VBParity.MOD_ID)
@PrefixGameTestTemplate(false)
public class EngineGameTests {
    private static final String T = "mayhem_small";

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static void set(ModConfigSpec.BooleanValue sw, boolean on) {
        sw.set(on);
    }

    /** Records the vanilla game events of one kind caused by the given entities. */
    private static final class Events implements Consumer<VanillaGameEvent> {
        final List<Holder<GameEvent>> seen = new ArrayList<>();
        final List<Entity> causes = new ArrayList<>();
        final List<BlockPos> positions = new ArrayList<>();

        @Override
        public void accept(VanillaGameEvent event) {
            Entity cause = event.getCause();
            if (cause != null && this.causes.contains(cause)) {
                this.seen.add(event.getVanillaEvent());
            } else if (cause == null && !this.positions.isEmpty() && this.positions.contains(BlockPos.containing(event.getEventPosition()))) {
                this.seen.add(event.getVanillaEvent());
            }
        }

        long count(Holder<GameEvent> event) {
            return this.seen.stream().filter(e -> e.is(event)).count();
        }

        Events start() {
            NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.NORMAL, false, VanillaGameEvent.class, this);
            return this;
        }

        void stop() {
            NeoForge.EVENT_BUS.unregister(this);
        }
    }

    /** A real (placed) server player whose isSpectator() is fixed, for chunk-map and spawning rules. */
    private static ServerPlayer placePlayer(GameTestHelper helper, boolean spectator) {
        MinecraftServer server = helper.getLevel().getServer();
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "eng-player"), false);
        ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation()) {
            @Override
            public boolean isSpectator() {
                return spectator;
            }

            @Override
            public boolean isCreative() {
                return !spectator;
            }
        };
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        return player;
    }

    private static void removePlayer(ServerPlayer player) {
        player.getServer().getPlayerList().remove(player);
    }

    // ------------------------------------------------------------------ ENG-A01

    private static void clockTest(GameTestHelper helper, boolean on) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerLevel overworld = server.overworld();
        GameRules.BooleanValue daylight = server.getGameRules().getRule(GameRules.RULE_DAYLIGHT);
        boolean oldDaylight = daylight.get();
        daylight.set(true, server);
        set(ParityConfig.NATIVE_CLOCK_BEFORE_LEVELS, on);
        long start = overworld.getDayTime();
        long endStart = EndClock.data(server).totalTicks;
        long[] atOverworldTick = {Long.MIN_VALUE};
        Consumer<LevelTickEvent.Pre> listener = event -> {
            if (event.getLevel() == overworld && atOverworldTick[0] == Long.MIN_VALUE) {
                atOverworldTick[0] = overworld.getDayTime();
            }
        };
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.NORMAL, false, LevelTickEvent.Pre.class, listener);
        helper.runAfterDelay(1, () -> {
            NeoForge.EVENT_BUS.unregister(listener);
            long end = overworld.getDayTime();
            long endClock = EndClock.data(server).totalTicks;
            daylight.set(oldDaylight, server);
            set(ParityConfig.NATIVE_CLOCK_BEFORE_LEVELS, true);
            check(atOverworldTick[0] != Long.MIN_VALUE, "test setup: the overworld did not tick");
            check(end == start + 1, "day time moved " + (end - start) + " ticks in one server tick");
            check(endClock == endStart + 1, "the End clock moved " + (endClock - endStart) + " ticks in one server tick");
            if (on) {
                check(atOverworldTick[0] == start + 1, "the overworld started its tick at day time " + atOverworldTick[0] + "; natively the clock has already advanced to " + (start + 1));
            } else {
                check(atOverworldTick[0] == start, "switch off: the overworld should start its tick at the old day time " + start + ", saw " + atOverworldTick[0]);
            }
            helper.succeed();
        });
    }

    @GameTest(template = T, batch = "eng_clock")
    public static void eng_clock_before_levels(GameTestHelper helper) {
        clockTest(helper, true);
    }

    @GameTest(template = T, batch = "eng_clock_off")
    public static void eng_clock_before_levels_switch_off(GameTestHelper helper) {
        clockTest(helper, false);
    }

    // ------------------------------------------------------------------ ENG-A02

    @GameTest(template = T, batch = "eng_empty_time", timeoutTicks = 100)
    public static void eng_empty_time_counts_active_tick(GameTestHelper helper) {
        ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
        DistanceManager manager = ChunkActivity.distanceManager(nether);
        ChunkPos pos = new ChunkPos(-9300, -9000);
        BlockPos portal = pos.getWorldPosition();
        int unloaded = ChunkLevel.MAX_LEVEL + 1;
        manager.addTicket(TicketType.PORTAL, pos, unloaded, portal);
        helper.runAfterDelay(3, () -> {
            int active = ((ServerLevelEmptyTimeAccessor) nether).vbp$emptyTime();
            set(ParityConfig.NATIVE_DIMENSION_ACTIVITY, false);
            helper.runAfterDelay(3, () -> {
                int offActive = ((ServerLevelEmptyTimeAccessor) nether).vbp$emptyTime();
                manager.removeTicket(TicketType.PORTAL, pos, unloaded, portal);
                set(ParityConfig.NATIVE_DIMENSION_ACTIVITY, true);
                check(active == 1, "after an active tick the empty timer is " + active + "; natively it is reset and then counted (1)");
                check(offActive >= 3, "switch off: the 1.21.1 timer keeps counting (portal tickets do not keep the Nether active), saw " + offActive);
                helper.succeed();
            });
        });
    }

    // ------------------------------------------------------------------ ENG-A04

    @GameTest(template = T)
    public static void eng_loading_player_tickets_do_not_keep_active(GameTestHelper helper) {
        ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
        DistanceManager manager = ChunkActivity.distanceManager(nether);
        ChunkPos pos = new ChunkPos(-9400, -9000);
        check(!ChunkActivity.hasActiveTickets(nether), "test setup: the Nether already has a keep-active ticket");
        manager.addTicket(TicketType.PLAYER, pos, 31, pos);
        boolean withPlayerTicket = ChunkActivity.hasActiveTickets(nether);
        manager.removeTicket(TicketType.PLAYER, pos, 31, pos);
        manager.addTicket(TicketType.PORTAL, pos, ChunkLevel.MAX_LEVEL + 1, pos.getWorldPosition());
        boolean withPortal = ChunkActivity.hasActiveTickets(nether);
        manager.removeTicket(TicketType.PORTAL, pos, ChunkLevel.MAX_LEVEL + 1, pos.getWorldPosition());
        check(!withPlayerTicket, "a loading PLAYER ticket without a player kept the Nether active (native PLAYER_LOADING has no keep-active flag)");
        check(withPortal, "a portal ticket no longer keeps the Nether active");
        helper.succeed();
    }

    @GameTest(template = T, batch = "eng_player_tp", timeoutTicks = 60)
    public static void eng_no_post_teleport_ticket(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = placePlayer(helper, false);
        try {
            BlockPos far = helper.absolutePos(new BlockPos(1, 2, 1)).offset(4000, 0, 4000);
            ChunkPos chunk = new ChunkPos(far);
            player.teleportTo(level, far.getX() + 0.5, far.getY(), far.getZ() + 0.5, Set.of(), 0.0F, 0.0F);
            boolean onTicket = hasTicket(level, chunk, TicketType.POST_TELEPORT);
            set(ParityConfig.NATIVE_DIMENSION_ACTIVITY, false);
            BlockPos far2 = far.offset(64, 0, 0);
            player.teleportTo(level, far2.getX() + 0.5, far2.getY(), far2.getZ() + 0.5, Set.of(), 0.0F, 0.0F);
            boolean offTicket = hasTicket(level, new ChunkPos(far2), TicketType.POST_TELEPORT);
            set(ParityConfig.NATIVE_DIMENSION_ACTIVITY, true);
            check(!onTicket, "a teleport still added the 1.21.1 post_teleport ticket");
            check(offTicket, "switch off: the 1.21.1 post_teleport ticket is gone");
        } finally {
            set(ParityConfig.NATIVE_DIMENSION_ACTIVITY, true);
            removePlayer(player);
        }
        helper.succeed();
    }

    private static boolean hasTicket(ServerLevel level, ChunkPos chunk, TicketType<?> type) {
        var tickets = ((DistanceManagerAccessor) ChunkActivity.distanceManager(level)).vbp$tickets().get(chunk.toLong());
        if (tickets == null) {
            return false;
        }
        for (Ticket<?> ticket : tickets) {
            if (ticket.getType() == type) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ ENG-A03

    @GameTest(template = T, batch = "eng_player_tick", timeoutTicks = 80)
    public static void eng_ticketless_spectator_still_ticks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        GameRules.BooleanValue generate = server.getGameRules().getRule(GameRules.RULE_SPECTATORSGENERATECHUNKS);
        boolean old = generate.get();
        generate.set(false, server);
        ServerPlayer player = placePlayer(helper, true);
        BlockPos far = helper.absolutePos(new BlockPos(1, 2, 1)).offset(8000, 0, -8000);
        player.teleportTo(level, far.getX() + 0.5, far.getY(), far.getZ() + 0.5, Set.of(), 0.0F, 0.0F);
        helper.runAfterDelay(5, () -> {
            boolean ignored = ((ChunkMapPlayersAccessor) level.getChunkSource().chunkMap).vbp$playerMap().ignored(player);
            int before = player.tickCount;
            helper.runAfterDelay(5, () -> {
                int onTicks = player.tickCount - before;
                set(ParityConfig.NATIVE_PLAYERS_ALWAYS_TICK, false);
                int offBefore = player.tickCount;
                helper.runAfterDelay(5, () -> {
                    int offTicks = player.tickCount - offBefore;
                    set(ParityConfig.NATIVE_PLAYERS_ALWAYS_TICK, true);
                    generate.set(old, server);
                    removePlayer(player);
                    check(ignored, "test setup: the spectator is not ignored by the chunk map");
                    check(onTicks >= 4, "a player outside entity-ticking chunks ticked " + onTicks + " times in 5 ticks; natively every ServerPlayer is ticked");
                    check(offTicks == 0, "switch off: 1.21.1 skips the player outside entity-ticking chunks, it ticked " + offTicks + " times");
                    helper.succeed();
                });
            });
        });
    }

    // ------------------------------------------------------------------ ENG-A05

    @GameTest(template = T, batch = "eng_spawn_animals", timeoutTicks = 40)
    public static void eng_spawn_animals_property_ignored(GameTestHelper helper) throws ReflectiveOperationException {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        Field field = ServerLevel.class.getDeclaredField("customSpawners");
        field.setAccessible(true);
        @SuppressWarnings("unchecked")
        List<CustomSpawner> spawners = (List<CustomSpawner>) field.get(level);
        List<Boolean> seen = new ArrayList<>();
        CustomSpawner probe = (l, enemies, friendlies) -> {
            seen.add(friendlies);
            return 0;
        };
        List<CustomSpawner> replaced = new ArrayList<>(spawners);
        replaced.add(probe);
        field.set(level, replaced);
        GameRules.BooleanValue spawning = server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING);
        boolean oldSpawning = spawning.get();
        spawning.set(true, server);
        level.setSpawnSettings(false, false);
        helper.runAfterDelay(1, () -> {
            boolean on = !seen.isEmpty() && seen.get(seen.size() - 1);
            set(ParityConfig.NATIVE_SERVER_PROPERTIES, false);
            seen.clear();
            helper.runAfterDelay(1, () -> {
                boolean off = !seen.isEmpty() && seen.get(seen.size() - 1);
                set(ParityConfig.NATIVE_SERVER_PROPERTIES, true);
                spawning.set(oldSpawning, server);
                level.setSpawnSettings(server.isSpawningMonsters(), server.isSpawningAnimals());
                try {
                    field.set(level, spawners);
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException(e);
                }
                check(on, "spawn-animals=false still turned friendly spawning off for the custom spawners (native has no such property)");
                check(!off, "switch off: 1.21.1 passes spawn-animals=false on");
                helper.succeed();
            });
        });
    }

    // ------------------------------------------------------------------ ENG-A06

    @GameTest(template = T, batch = "eng_player_portal", timeoutTicks = 60)
    public static void eng_portal_spawns_near_spectator(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        ServerPlayer player = placePlayer(helper, true);
        BlockPos portal = helper.absolutePos(new BlockPos(2, 3, 2));
        player.setPos(portal.getX() + 0.5, portal.getY() + 5, portal.getZ() + 0.5);
        level.getChunkSource().move(player);
        helper.runAfterDelay(5, () -> {
            DistanceManager manager = level.getChunkSource().chunkMap.getDistanceManager();
            int distance = SpawnDistance.distance(manager, new ChunkPos(portal).toLong());
            boolean perPlayer = ((com.coolfreeze23.vbparity.vblocks.mixin.ChunkMapInvoker) level.getChunkSource().chunkMap)
                .vbp$anyPlayerCloseEnoughForSpawning(new ChunkPos(portal));
            GameRules.BooleanValue spawning = server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING);
            boolean oldSpawning = spawning.get();
            spawning.set(true, server);
            helper.setBlock(new BlockPos(2, 2, 2), Blocks.STONE);
            level.setBlock(portal, Blocks.NETHER_PORTAL.defaultBlockState(), 2 | 16);
            RandomSource zero = new net.minecraft.world.level.levelgen.LegacyRandomSource(0L) {
                @Override
                public int nextInt(int bound) {
                    return 0;
                }
            };
            AABB box = new AABB(portal).inflate(3);
            int before = level.getEntitiesOfClass(net.minecraft.world.entity.monster.ZombifiedPiglin.class, box).size();
            Blocks.NETHER_PORTAL.defaultBlockState().randomTick(level, portal, zero);
            int after = level.getEntitiesOfClass(net.minecraft.world.entity.monster.ZombifiedPiglin.class, box).size();
            spawning.set(oldSpawning, server);
            level.setBlock(portal, Blocks.AIR.defaultBlockState(), 2 | 16);
            level.getEntitiesOfClass(net.minecraft.world.entity.monster.ZombifiedPiglin.class, box).forEach(Entity::discard);
            removePlayer(player);
            check(distance <= SpawnDistance.INSCRIBED_SQUARE_SPAWN_DISTANCE_CHUNK, "test setup: the spectator is " + distance + " chunks away");
            check(!perPlayer, "test setup: the per-player check accepted a spectator");
            check(after > before, "a nether portal next to a chunk-generating spectator spawned no zombified piglin (native TriState: within 5 chunks is close enough)");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------ ENG-A07

    @GameTest(template = T, batch = "eng_inhabited", timeoutTicks = 120)
    public static void eng_inhabited_time_in_block_ticking_ring(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        ServerPlayer player = placePlayer(helper, false);
        BlockPos at = helper.absolutePos(new BlockPos(1, 2, 1)).offset(2000, 0, 2000);
        player.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        level.getChunkSource().move(player);
        ChunkPos baseChunk = new ChunkPos(at);
        ChunkPos chosenRing = new ChunkPos(baseChunk.x + 5, baseChunk.z);
        DistanceManager dm = ChunkActivity.distanceManager(level);
        BlockPos ticketKey = chosenRing.getWorldPosition();
        dm.addRegionTicket(TicketType.PORTAL, chosenRing, 1, ticketKey);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.getChunk(chosenRing.x + dx, chosenRing.z + dz);
            }
        }
        helper.runAfterDelay(20, () -> {
            LevelChunk chunk = level.getChunkSource().getChunkNow(chosenRing.x, chosenRing.z);
            boolean entityTicking = level.isNaturalSpawningAllowed(chosenRing);
            long start = chunk == null ? -1 : chunk.getInhabitedTime();
            helper.runAfterDelay(5, () -> {
                long onGain = chunk == null ? -1 : chunk.getInhabitedTime() - start;
                set(ParityConfig.NATIVE_SPAWNING_CHUNKS, false);
                long offStart = chunk == null ? -1 : chunk.getInhabitedTime();
                helper.runAfterDelay(5, () -> {
                    long offGain = chunk == null ? -1 : chunk.getInhabitedTime() - offStart;
                    set(ParityConfig.NATIVE_SPAWNING_CHUNKS, true);
                    dm.removeRegionTicket(TicketType.PORTAL, chosenRing, 1, ticketKey);
                    removePlayer(player);
                    check(chunk != null && level.shouldTickBlocksAt(chosenRing.toLong()), "test setup: the ring chunk is not block-ticking");
                    check(!entityTicking, "test setup: the ring chunk is entity-ticking");
                    check(onGain >= 4, "a block-ticking chunk 3 chunks from a player gained " + onGain + " inhabited ticks in 5; natively every spawning chunk gains it");
                    check(offGain == 0, "switch off: 1.21.1 needs an entity-ticking chunk for inhabited time, gained " + offGain);
                    helper.succeed();
                });
            });
        });
    }

    // ------------------------------------------------------------------ ENG-A09

    @GameTest(template = T)
    public static void eng_item_spawn_uses_entity_random(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 pos = helper.absoluteVec(new Vec3(2.5, 3, 2.5));
        level.random.setSeed(1234L);
        ItemEntity item = new ItemEntity(level, pos.x, pos.y, pos.z, new ItemStack(Items.STICK));
        int next = level.random.nextInt();
        set(ParityConfig.NATIVE_ITEM_SPAWN_RANDOM, false);
        level.random.setSeed(1234L);
        ItemEntity old = new ItemEntity(level, pos.x, pos.y, pos.z, new ItemStack(Items.STICK));
        int nextOff = level.random.nextInt();
        set(ParityConfig.NATIVE_ITEM_SPAWN_RANDOM, true);
        RandomSource expected = RandomSource.create(1234L);
        int fresh = expected.nextInt();
        Vec3 v = item.getDeltaMovement();
        check(next == fresh, "a dropped item drew from the level random");
        check(v.y == 0.2 && Math.abs(v.x) <= 0.1 && Math.abs(v.z) <= 0.1 && (v.x != 0.0 || v.z != 0.0), "unexpected initial motion " + v);
        check(nextOff != fresh && old.getDeltaMovement().y == 0.2, "switch off: 1.21.1 draws the motion from the level random");
        helper.succeed();
    }

    // ------------------------------------------------------------------ ENG-B01

    @GameTest(template = T)
    public static void eng_blocklike_explosion_rules(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        GameRules.BooleanValue griefing = level.getGameRules().getRule(GameRules.RULE_MOBGRIEFING);
        boolean oldGriefing = griefing.get();
        Vec3 centre = helper.absoluteVec(new Vec3(2.5, 3, 2.5));
        Creeper creeper = helper.spawn(EntityType.CREEPER, new Vec3(0.5, 2, 0.5));
        creeper.setNoAi(true);
        ArmorStand stand = helper.spawn(EntityType.ARMOR_STAND, new Vec3(3.5, 2, 2.5));
        helper.setBlock(new BlockPos(2, 3, 4), Blocks.STONE);
        ItemFrame frame = new ItemFrame(level, helper.absolutePos(new BlockPos(2, 3, 3)), Direction.NORTH);
        level.addFreshEntity(frame);
        griefing.set(false, level.getServer());
        level.explode(creeper, centre.x, centre.y, centre.z, 2.0F, Level.ExplosionInteraction.MOB);
        boolean standSurvived = stand.isAlive();
        boolean frameSurvived = frame.isAlive();
        griefing.set(oldGriefing, level.getServer());
        // wind charges never move armor stands
        WindCharge charge = EntityType.WIND_CHARGE.create(level);
        charge.moveTo(centre.x, centre.y + 0.5, centre.z);
        stand.setDeltaMovement(Vec3.ZERO);
        level.explode(charge, centre.x, centre.y, centre.z, 1.2F, Level.ExplosionInteraction.TRIGGER);
        Vec3 standMotion = stand.getDeltaMovement();
        // switch off: 1.21.1 breaks both
        set(ParityConfig.NATIVE_BLOCKLIKE_EXPLOSION_RULES, false);
        griefing.set(false, level.getServer());
        level.explode(creeper, centre.x, centre.y, centre.z, 2.0F, Level.ExplosionInteraction.MOB);
        griefing.set(oldGriefing, level.getServer());
        set(ParityConfig.NATIVE_BLOCKLIKE_EXPLOSION_RULES, true);
        boolean offStand = stand.isAlive();
        boolean offFrame = frame.isAlive();
        creeper.discard();
        stand.discard();
        frame.discard();
        check(standSurvived, "a block-keeping explosion with mobGriefing off broke an armor stand");
        check(frameSurvived, "a block-keeping explosion with mobGriefing off broke an item frame");
        check(standMotion.lengthSqr() == 0.0, "a wind charge burst moved an armor stand: " + standMotion);
        check(!offStand && !offFrame, "switch off: the 1.21.1 explosion should break both");
        helper.succeed();
    }

    // ------------------------------------------------------------------ ENG-B02

    @GameTest(template = T)
    public static void eng_explosion_push(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 centre = helper.absoluteVec(new Vec3(2.5, 3, 2.5));
        WindCharge charge = EntityType.WIND_CHARGE.create(level);
        charge.moveTo(centre.x + 1.0, centre.y, centre.z);
        charge.setDeltaMovement(0.0, 0.0, 0.5);
        ItemEntity item = new ItemEntity(level, centre.x - 1.5, centre.y, centre.z, new ItemStack(Items.STICK), 0, 0, 0);
        level.addFreshEntity(item);
        level.addFreshEntity(charge);
        item.hasImpulse = false;
        level.explode(null, centre.x, centre.y, centre.z, 1.0F, Level.ExplosionInteraction.NONE);
        Vec3 chargeMotion = charge.getDeltaMovement();
        boolean impulse = item.hasImpulse;
        set(ParityConfig.NATIVE_EXPLOSION_PUSH, false);
        item.hasImpulse = false;
        level.explode(null, centre.x, centre.y, centre.z, 1.0F, Level.ExplosionInteraction.NONE);
        set(ParityConfig.NATIVE_EXPLOSION_PUSH, true);
        Vec3 offMotion = charge.getDeltaMovement();
        boolean offImpulse = item.hasImpulse;
        charge.discard();
        item.discard();
        check(chargeMotion.equals(new Vec3(0.0, 0.0, 0.5)), "an explosion moved a wind charge: " + chargeMotion);
        check(impulse, "an item pushed by an explosion is not marked for sync (native push sets needsSync)");
        check(!offMotion.equals(new Vec3(0.0, 0.0, 0.5)) && !offImpulse, "switch off: 1.21.1 sets the wind charge's motion directly");
        helper.succeed();
    }

    // ------------------------------------------------------------------ ENG-B03

    @GameTest(template = T)
    public static void eng_explosion_redirects_fireball(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 centre = helper.absoluteVec(new Vec3(2.5, 3, 2.5));
        Zombie first = helper.spawn(EntityType.ZOMBIE, new Vec3(0.5, 2, 0.5));
        Zombie bomber = helper.spawn(EntityType.ZOMBIE, new Vec3(4.5, 2, 4.5));
        first.setNoAi(true);
        bomber.setNoAi(true);
        LargeFireball fireball = new LargeFireball(EntityType.FIREBALL, level);
        fireball.moveTo(centre.x + 1.0, centre.y, centre.z);
        fireball.setOwner(first);
        level.addFreshEntity(fireball);
        level.explode(bomber, centre.x, centre.y, centre.z, 2.0F, Level.ExplosionInteraction.NONE);
        Entity owner = fireball.getOwner();
        level.explode(null, centre.x, centre.y, centre.z, 2.0F, Level.ExplosionInteraction.NONE);
        Entity unowned = fireball.getOwner();
        fireball.setOwner(first);
        set(ParityConfig.NATIVE_EXPLOSION_REDIRECTS_PROJECTILES, false);
        level.explode(bomber, centre.x, centre.y, centre.z, 2.0F, Level.ExplosionInteraction.NONE);
        set(ParityConfig.NATIVE_EXPLOSION_REDIRECTS_PROJECTILES, true);
        Entity offOwner = fireball.getOwner();
        fireball.discard();
        first.discard();
        bomber.discard();
        check(owner == bomber, "the explosion's cause did not take over the fireball (owner " + owner + ")");
        check(unowned == null, "an unowned explosion did not clear the fireball's owner (" + unowned + ")");
        check(offOwner == first, "switch off: 1.21.1 keeps the fireball's owner");
        helper.succeed();
    }

    // ------------------------------------------------------------------ ENG-B04

    @GameTest(template = T)
    public static void eng_explosion_hurts_entity_at_centre(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new Vec3(2.5, 2, 2.5));
        zombie.setNoAi(true);
        float full = zombie.getHealth();
        zombie.setDeltaMovement(Vec3.ZERO);
        level.explode(null, zombie.getX(), zombie.getEyeY(), zombie.getZ(), 2.0F, Level.ExplosionInteraction.NONE);
        float after = zombie.getHealth();
        Vec3 motion = zombie.getDeltaMovement();
        zombie.setHealth(full);
        zombie.invulnerableTime = 0;
        set(ParityConfig.NATIVE_EXPLOSION_CENTRE_ENTITY, false);
        level.explode(null, zombie.getX(), zombie.getEyeY(), zombie.getZ(), 2.0F, Level.ExplosionInteraction.NONE);
        set(ParityConfig.NATIVE_EXPLOSION_CENTRE_ENTITY, true);
        float offAfter = zombie.getHealth();
        zombie.discard();
        check(after < full, "an entity whose eyes are at the explosion centre was not hurt");
        check(motion.lengthSqr() == 0.0, "the centre entity got knockback " + motion);
        check(offAfter == full, "switch off: 1.21.1 skips an entity at the exact centre");
        helper.succeed();
    }

    // ------------------------------------------------------------------ ENG-B06

    @GameTest(template = T)
    public static void eng_explosion_fire_level_random(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 sky = helper.absoluteVec(new Vec3(2.5, 40, 2.5));
        Explosion explosion = new Explosion(level, null, sky.x, sky.y, sky.z, 1.0F, true, Explosion.BlockInteraction.KEEP);
        ((ExplosionRandomAccessor) explosion).vbp$random().setSeed(77L);
        explosion.explode();
        explosion.finalizeExplosion(false);
        int privateNext = ((ExplosionRandomAccessor) explosion).vbp$random().nextInt();
        set(ParityConfig.NATIVE_EXPLOSION_FIRE_RANDOM, false);
        Explosion old = new Explosion(level, null, sky.x, sky.y, sky.z, 1.0F, true, Explosion.BlockInteraction.KEEP);
        ((ExplosionRandomAccessor) old).vbp$random().setSeed(77L);
        old.explode();
        old.finalizeExplosion(false);
        int oldNext = ((ExplosionRandomAccessor) old).vbp$random().nextInt();
        set(ParityConfig.NATIVE_EXPLOSION_FIRE_RANDOM, true);
        int fresh = RandomSource.create(77L).nextInt();
        check(!explosion.getToBlow().isEmpty(), "test setup: nothing to set on fire");
        check(privateNext == fresh, "explosion fire drew from the explosion's private random (native: level.random)");
        check(oldNext != fresh, "switch off: 1.21.1 draws fire from the private random");
        helper.succeed();
    }

    // ------------------------------------------------------------------ ENG-B07

    @GameTest(template = T)
    public static void eng_boat_passenger_touches_water_above(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Boat boat = helper.spawn(EntityType.BOAT, new Vec3(2.5, 2, 2.5));
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new Vec3(2.5, 2, 2.5));
        zombie.setNoAi(true);
        zombie.startRiding(boat, true);
        boat.positionRider(zombie);
        helper.setBlock(new BlockPos(2, 3, 2), Blocks.WATER);
        check(!boat.isUnderWater(), "test setup: the boat is under water");
        zombie.baseTick();
        boolean inWater = zombie.isInWater();
        set(ParityConfig.NATIVE_BOAT_PASSENGER_FLUIDS, false);
        zombie.baseTick();
        boolean offInWater = zombie.isInWater();
        set(ParityConfig.NATIVE_BOAT_PASSENGER_FLUIDS, true);
        helper.setBlock(new BlockPos(2, 3, 2), Blocks.AIR);
        zombie.discard();
        boat.discard();
        check(inWater, "a boat passenger with water at its body above the boat does not touch water");
        check(!offInWater, "switch off: 1.21.1 reports no fluid for a boat passenger");
        helper.succeed();
    }

    // ------------------------------------------------------------------ ENG-C01

    @GameTest(template = T, batch = "eng_border")
    public static void eng_projectile_hits_world_border(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        WorldBorder border = level.getWorldBorder();
        double oldSize = border.getSize();
        double oldX = border.getCenterX();
        double oldZ = border.getCenterZ();
        Vec3 centre = helper.absoluteVec(new Vec3(2.5, 3, 2.5));
        border.setCenter(centre.x, centre.z);
        border.setSize(8.0);
        try {
            Snowball snowball = new Snowball(EntityType.SNOWBALL, level);
            snowball.moveTo(centre.x + 3.5, centre.y + 20, centre.z);
            snowball.setDeltaMovement(2.0, 0.0, 0.0);
            HitResult hit = ProjectileUtil.getHitResultOnMoveVector(snowball, e -> false);
            set(ParityConfig.NATIVE_PROJECTILE_BORDER_HIT, false);
            HitResult off = ProjectileUtil.getHitResultOnMoveVector(snowball, e -> false);
            set(ParityConfig.NATIVE_PROJECTILE_BORDER_HIT, true);
            double expected = border.getMaxX() - 1.0E-5F;
            check(BorderClip.isWorldBorderHit(hit), "a snowball flying through the world border did not hit it (" + hit.getType() + ")");
            check(hit.getLocation().x == expected, "border hit at x " + hit.getLocation().x + ", native " + expected);
            check(off.getType() == HitResult.Type.MISS, "switch off: 1.21.1 flies through the border");
        } finally {
            set(ParityConfig.NATIVE_PROJECTILE_BORDER_HIT, true);
            border.setCenter(oldX, oldZ);
            border.setSize(oldSize);
        }
        helper.succeed();
    }

    // ------------------------------------------------------------------ ENG-C02

    @GameTest(template = T)
    public static void eng_portal_fall_reset_for_players(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 3, 2));
        CollisionContext player = CollisionContext.of(FakePlayerFactory.getMinecraft(level));
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new Vec3(0.5, 2, 0.5));
        CollisionContext mob = CollisionContext.of(zombie);
        ClipContext.Block reset = ClipContext.Block.FALLDAMAGE_RESETTING;
        boolean gateway = !reset.get(Blocks.END_GATEWAY.defaultBlockState(), level, pos, player).isEmpty();
        boolean endPortal = !reset.get(Blocks.END_PORTAL.defaultBlockState(), level, pos, player).isEmpty();
        boolean mobPortal = !reset.get(Blocks.END_PORTAL.defaultBlockState(), level, pos, mob).isEmpty();
        GameRules.IntegerValue delay = level.getGameRules().getRule(GameRules.RULE_PLAYERS_NETHER_PORTAL_DEFAULT_DELAY);
        int oldDelay = delay.get();
        delay.set(0, level.getServer());
        boolean netherZero = !reset.get(Blocks.NETHER_PORTAL.defaultBlockState(), level, pos, player).isEmpty();
        delay.set(80, level.getServer());
        boolean netherEighty = !reset.get(Blocks.NETHER_PORTAL.defaultBlockState(), level, pos, player).isEmpty();
        delay.set(oldDelay, level.getServer());
        set(ParityConfig.NATIVE_PORTAL_FALL_RESET, false);
        boolean offGateway = !reset.get(Blocks.END_GATEWAY.defaultBlockState(), level, pos, player).isEmpty();
        set(ParityConfig.NATIVE_PORTAL_FALL_RESET, true);
        zombie.discard();
        check(gateway && endPortal, "end gateways and end portals do not stop a player's fall-reset ray");
        check(!mobPortal, "an end portal stops a mob's fall-reset ray (native: players only)");
        check(netherZero && !netherEighty, "nether portal: delay 0 " + netherZero + ", delay 80 " + netherEighty);
        check(!offGateway, "switch off: 1.21.1 only uses the fall_damage_resetting tag");
        helper.succeed();
    }

    // ------------------------------------------------------------------ ENG-C03

    @GameTest(template = T)
    public static void eng_no_physics_move_clears_collision(GameTestHelper helper) {
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new Vec3(2.5, 2, 2.5));
        zombie.setNoAi(true);
        zombie.noPhysics = true;
        zombie.horizontalCollision = true;
        zombie.verticalCollision = true;
        zombie.verticalCollisionBelow = true;
        zombie.minorHorizontalCollision = true;
        zombie.move(MoverType.SELF, new Vec3(0.1, 0.0, 0.0));
        boolean cleared = !zombie.horizontalCollision && !zombie.verticalCollision && !zombie.verticalCollisionBelow && !zombie.minorHorizontalCollision;
        zombie.horizontalCollision = true;
        set(ParityConfig.NATIVE_NO_PHYSICS_COLLISION_RESET, false);
        zombie.move(MoverType.SELF, new Vec3(0.1, 0.0, 0.0));
        set(ParityConfig.NATIVE_NO_PHYSICS_COLLISION_RESET, true);
        boolean offKept = zombie.horizontalCollision;
        zombie.discard();
        check(cleared, "a no-physics move kept the collision flags");
        check(offKept, "switch off: 1.21.1 keeps the flags");
        helper.succeed();
    }

    // ------------------------------------------------------------------ ENG-C04 / ENG-C05

    @GameTest(template = T)
    public static void eng_border_clamp_margin(GameTestHelper helper) {
        WorldBorder border = new WorldBorder();
        border.setSize(101.0);
        int x = border.clampToBounds(100.0, 64.0, 0.0).getX();
        set(ParityConfig.NATIVE_BORDER_CLAMP, false);
        int offX = border.clampToBounds(100.0, 64.0, 0.0).getX();
        set(ParityConfig.NATIVE_BORDER_CLAMP, true);
        check(x == 50, "clamp to a border at x 50.5 gave block " + x + ", native 50");
        check(offX == 49, "switch off: 1.21.1 clamps to max - 1 (49), gave " + offX);
        helper.succeed();
    }

    @GameTest(template = T)
    public static void eng_moving_border_previous_tick_bounds(GameTestHelper helper) {
        WorldBorder border = new WorldBorder();
        border.setSize(10.0);
        border.lerpSizeBetween(10.0, 8.0, 20L);
        border.tick();
        double max = border.getMaxX();
        double size = border.getSize();
        set(ParityConfig.NATIVE_BORDER_PREVIOUS_TICK_BOUNDS, false);
        double offMax = border.getMaxX();
        set(ParityConfig.NATIVE_BORDER_PREVIOUS_TICK_BOUNDS, true);
        check(Math.abs(size - 9.9) < 1.0E-9, "test setup: a tick-time border is not moving in ticks (size " + size + ")");
        check(max == 5.0, "after one tick the border's max x is " + max + "; natively the bounds use last tick's size (5.0)");
        check(offMax == size / 2.0, "switch off: bounds use the current size, gave " + offMax);
        helper.succeed();
    }

    // ------------------------------------------------------------------ ENG-C06

    @GameTest(template = T)
    public static void eng_dragon_parts_in_lookups(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EnderDragon dragon = helper.spawn(EntityType.ENDER_DRAGON, new Vec3(2.5, 3, 2.5));
        dragon.setNoAi(true);
        Vec3 away = dragon.position().add(0.0, 30.0, 0.0);
        for (EnderDragonPart part : dragon.getSubEntities()) {
            part.setPos(away.x, away.y, away.z);
        }
        AABB body = dragon.getBoundingBox();
        AABB parts = new AABB(away, away).inflate(3.0);
        List<Entity> typed = level.getEntities(EntityTypeTest.forClass(Entity.class), body, e -> true);
        List<Entity> untyped = level.getEntities(dragon, parts, e -> true);
        set(ParityConfig.NATIVE_DRAGON_PART_LOOKUPS, false);
        List<Entity> offTyped = level.getEntities(EntityTypeTest.forClass(Entity.class), body, e -> true);
        List<Entity> offUntyped = level.getEntities(dragon, parts, e -> true);
        set(ParityConfig.NATIVE_DRAGON_PART_LOOKUPS, true);
        dragon.discard();
        int index = typed.indexOf(dragon);
        long typedParts = typed.stream().filter(e -> e instanceof EnderDragonPart p && p.parentMob == dragon).count();
        check(index >= 0, "test setup: the dragon was not found");
        check(typedParts == 8 && typed.get(index + 1) instanceof EnderDragonPart, "a typed lookup over the dragon's body found " + typedParts + " parts; natively all 8 follow the dragon");
        check(untyped.stream().noneMatch(e -> e instanceof EnderDragonPart p && p.parentMob == dragon), "a lookup excluding the dragon still returned its parts");
        check(offTyped.stream().noneMatch(e -> e instanceof EnderDragonPart), "switch off: NeoForge box-tests the parts");
        check(offUntyped.stream().anyMatch(e -> e instanceof EnderDragonPart), "switch off: NeoForge returns the excluded dragon's parts");
        helper.succeed();
    }

    // ------------------------------------------------------------------ ENG-D01

    @GameTest(template = T)
    public static void eng_silent_mounts_and_dismounts(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Events events = new Events().start();
        try {
            Boat boat = helper.spawn(EntityType.BOAT, new Vec3(1.5, 2, 1.5));
            Zombie zombie = helper.spawn(EntityType.ZOMBIE, new Vec3(1.5, 2, 1.5));
            zombie.setNoAi(true);
            events.causes.add(zombie);
            zombie.startRiding(boat, true);
            long loudMount = events.count(GameEvent.ENTITY_MOUNT);
            CompoundTag tag = new CompoundTag();
            boat.saveAsPassenger(tag);
            events.seen.clear();
            List<Entity> loaded = new ArrayList<>();
            Entity loadedBoat = EntityType.loadEntityRecursive(tag, level, e -> {
                loaded.add(e);
                events.causes.add(e);
                return e;
            });
            long loadMount = events.count(GameEvent.ENTITY_MOUNT);
            boolean remounted = loadedBoat != null && !loadedBoat.getPassengers().isEmpty();
            // unload: passengers first, then the vehicle (PersistentEntitySectionManager order)
            events.seen.clear();
            zombie.setRemoved(Entity.RemovalReason.UNLOADED_TO_CHUNK);
            boat.setRemoved(Entity.RemovalReason.UNLOADED_TO_CHUNK);
            long unloadDismount = events.count(GameEvent.ENTITY_DISMOUNT);
            Boat boat2 = helper.spawn(EntityType.BOAT, new Vec3(3.5, 2, 3.5));
            Zombie zombie2 = helper.spawn(EntityType.ZOMBIE, new Vec3(3.5, 2, 3.5));
            zombie2.setNoAi(true);
            events.causes.add(zombie2);
            zombie2.startRiding(boat2, true);
            events.seen.clear();
            zombie2.stopRiding();
            long loudDismount = events.count(GameEvent.ENTITY_DISMOUNT);
            // switch off: loading emits the mount event again
            set(ParityConfig.NATIVE_MOUNT_EVENTS, false);
            events.seen.clear();
            EntityType.loadEntityRecursive(tag, level, e -> {
                events.causes.add(e);
                return e;
            });
            long offLoadMount = events.count(GameEvent.ENTITY_MOUNT);
            set(ParityConfig.NATIVE_MOUNT_EVENTS, true);
            zombie2.discard();
            boat2.discard();
            check(loudMount == 1, "a normal mount emitted " + loudMount + " entity_mount events");
            check(remounted, "test setup: the loaded boat has no passenger");
            check(loadMount == 0, "loading a ridden boat emitted " + loadMount + " entity_mount events (native: silent)");
            check(unloadDismount == 0, "unloading a ridden boat emitted " + unloadDismount + " entity_dismount events (native: silent)");
            check(loudDismount == 1, "a normal dismount emitted " + loudDismount + " entity_dismount events");
            check(offLoadMount == 1, "switch off: 1.21.1 loading emits entity_mount, saw " + offLoadMount);
        } finally {
            set(ParityConfig.NATIVE_MOUNT_EVENTS, true);
            events.stop();
        }
        helper.succeed();
    }

    // ------------------------------------------------------------------ ENG-D02

    @GameTest(template = T, timeoutTicks = 40)
    public static void eng_saddle_equip_events(GameTestHelper helper) {
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new Vec3(1.5, 2, 1.5));
        zombie.setNoAi(true);
        Horse horse = helper.spawn(EntityType.HORSE, new Vec3(3.5, 2, 3.5));
        horse.setNoAi(true);
        horse.setTamed(true);
        helper.runAfterDelay(2, () -> {
            Events events = new Events().start();
            try {
                events.causes.add(zombie);
                events.causes.add(horse);
                zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(Items.SADDLE));
                long handEquip = events.count(GameEvent.EQUIP);
                long handUnequip = events.count(GameEvent.UNEQUIP);
                events.seen.clear();
                var inventory = ((AbstractHorseInventoryAccessor) horse).vbp$inventory();
                inventory.setItem(AbstractHorse.INV_SLOT_SADDLE, new ItemStack(Items.SADDLE));
                long saddleOn = events.count(GameEvent.EQUIP);
                events.seen.clear();
                inventory.setItem(AbstractHorse.INV_SLOT_SADDLE, ItemStack.EMPTY);
                long saddleOff = events.count(GameEvent.UNEQUIP);
                events.seen.clear();
                zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                events.seen.clear();
                set(ParityConfig.NATIVE_EQUIP_EVENTS, false);
                zombie.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(Items.SADDLE));
                inventory.setItem(AbstractHorse.INV_SLOT_SADDLE, new ItemStack(Items.SADDLE));
                long offUnequip = events.count(GameEvent.UNEQUIP);
                long offEquip = events.count(GameEvent.EQUIP);
                set(ParityConfig.NATIVE_EQUIP_EVENTS, true);
                check(handEquip == 1 && handUnequip == 0, "a saddle put into a hand gave equip " + handEquip + ", unequip " + handUnequip + " (native: one equip)");
                check(saddleOn == 1, "saddling a horse through its inventory gave " + saddleOn + " equip events (native: one)");
                check(saddleOff == 1, "unsaddling a horse through its inventory gave " + saddleOff + " unequip events (native: one)");
                check(offUnequip == 1 && offEquip == 0, "switch off: 1.21.1 gives unequip for the hand saddle and nothing for the horse");
            } finally {
                set(ParityConfig.NATIVE_EQUIP_EVENTS, true);
                events.stop();
                zombie.discard();
                horse.discard();
            }
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------ ENG-D03

    @GameTest(template = T, timeoutTicks = 20)
    public static void eng_jukebox_removal_stops(GameTestHelper helper) {
        BlockPos rel = new BlockPos(2, 2, 2);
        BlockPos pos = helper.absolutePos(rel);
        BlockPos rel2 = new BlockPos(1, 2, 3);
        BlockPos pos2 = helper.absolutePos(rel2);
        helper.setBlock(rel, Blocks.JUKEBOX);
        helper.setBlock(rel2, Blocks.JUKEBOX);
        Events events = new Events();
        events.positions.add(pos);
        events.positions.add(pos2);
        events.start();
        try {
            helper.setBlock(rel, Blocks.AIR);
            long stops = events.count(GameEvent.JUKEBOX_STOP_PLAY);
            events.seen.clear();
            set(ParityConfig.NATIVE_JUKEBOX_REMOVAL_STOP, false);
            helper.setBlock(rel2, Blocks.AIR);
            long offStops = events.count(GameEvent.JUKEBOX_STOP_PLAY);
            set(ParityConfig.NATIVE_JUKEBOX_REMOVAL_STOP, true);
            check(stops == 1, "removing a jukebox emitted " + stops + " jukebox_stop_play events (native: one)");
            check(offStops == 0, "switch off: 1.21.1 emits nothing for an idle jukebox");
        } finally {
            set(ParityConfig.NATIVE_JUKEBOX_REMOVAL_STOP, true);
            events.stop();
        }
        helper.succeed();
    }
}
