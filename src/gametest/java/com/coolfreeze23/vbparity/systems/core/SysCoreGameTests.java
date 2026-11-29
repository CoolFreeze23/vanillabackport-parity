package com.coolfreeze23.vbparity.systems.core;

import com.blackgear.vanillabackport.common.registries.entities.ModEntityTypes;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.core.mixin.DistanceManagerAccessor;
import com.coolfreeze23.vbparity.systems.core.mixin.ServerLevelEmptyTimeAccessor;
import com.coolfreeze23.vbparity.systems.core.mixin.TicketAccessor;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Dynamic;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Properties;
import java.util.function.Supplier;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.commands.GameRuleCommand;
import net.minecraft.server.dedicated.DedicatedServerProperties;
import net.minecraft.server.level.ChunkLevel;
import net.minecraft.server.level.DistanceManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.Ticket;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.RandomSource;
import net.minecraft.util.SortedArraySet;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.sensing.TemptingSensor;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BaseCommandBlock;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.CommandBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.entity.TrialSpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Native 26.2 server, chunk, game-rule, player and attribute systems (SYS-01..19). */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class SysCoreGameTests {
    private static final String T = "mayhem_small";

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

    private static CommandSourceStack source(MinecraftServer server) {
        return server.createCommandSourceStack().withPermission(4).withSuppressedOutput();
    }

    private static int command(MinecraftServer server, String command) throws CommandSyntaxException {
        return server.getCommands().getDispatcher().execute(command, source(server));
    }

    private static boolean parses(MinecraftServer server, String command) {
        return !server.getCommands().getDispatcher().parse(command, source(server)).getReader().canRead()
            && server.getCommands().getDispatcher().parse(command, source(server)).getExceptions().isEmpty();
    }

    private static boolean hasTicket(ServerLevel level, ChunkPos pos, TicketType<?> type) {
        SortedArraySet<Ticket<?>> set = ((DistanceManagerAccessor) ChunkActivity.distanceManager(level)).vbp$tickets().get(pos.toLong());
        if (set == null) {
            return false;
        }
        for (Ticket<?> ticket : set) {
            if (ticket.getType() == type) {
                return true;
            }
        }
        return false;
    }

    /** A spot in the Nether, far from every test, where no player ever is. */
    private static BlockPos netherSpot(ServerLevel nether, int dx) {
        BlockPos base = new BlockPos(4096 + dx * 16, 100, 4096);
        nether.getChunk(base);
        for (BlockPos p : BlockPos.betweenClosed(base.offset(-3, -3, -3), base.offset(3, 4, 3))) {
            nether.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
        }
        return base;
    }

    // ---- SYS-01 ----

    @GameTest(template = T, batch = "sys_core_spawn_chunks")
    public static void sys_core_no_spawn_chunks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel().getServer().overworld();
        BlockPos spawn = level.getSharedSpawnPos();
        ChunkPos chunk = new ChunkPos(spawn);
        level.setDefaultSpawnPos(spawn, level.getSharedSpawnAngle());
        check(!hasTicket(level, chunk, TicketType.START), "spawn chunks still have a start ticket");
        run(ParityConfig.NATIVE_NO_SPAWN_CHUNKS, false, () -> level.setDefaultSpawnPos(spawn, level.getSharedSpawnAngle()));
        check(hasTicket(level, chunk, TicketType.START), "switch off: no 1.21.1 start ticket");
        level.setDefaultSpawnPos(spawn, level.getSharedSpawnAngle());
        check(!hasTicket(level, chunk, TicketType.START), "switching back on did not remove the start ticket");
        helper.succeed();
    }

    // ---- SYS-02 ----

    @GameTest(template = T, batch = "sys_core_nether", timeoutTicks = 200)
    public static void sys_core_portal_ticket_keeps_dimension_active(GameTestHelper helper) {
        ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
        DistanceManager manager = ChunkActivity.distanceManager(nether);
        ChunkPos pos = new ChunkPos(-9000, -9000);
        BlockPos portal = pos.getWorldPosition();
        int unloaded = ChunkLevel.MAX_LEVEL + 1;
        check(!ChunkActivity.keepsDimensionActive(TicketType.DRAGON) && !ChunkActivity.keepsDimensionActive(TicketType.START)
            && !ChunkActivity.keepsDimensionActive(TicketType.POST_TELEPORT), "dragon/start/post-teleport keep a dimension active");
        manager.addTicket(TicketType.PORTAL, pos, unloaded, portal);
        ((ServerLevelEmptyTimeAccessor) nether).vbp$setEmptyTime(400);
        helper.runAfterDelay(3, () -> {
            int empty = ((ServerLevelEmptyTimeAccessor) nether).vbp$emptyTime();
            manager.removeTicket(TicketType.PORTAL, pos, unloaded, portal);
            check(empty <= 1, "a portal ticket did not keep the Nether active (empty time " + empty + ")");
            ParityConfig.NATIVE_DIMENSION_ACTIVITY.set(false);
            manager.addTicket(TicketType.PORTAL, pos, unloaded, portal);
            ((ServerLevelEmptyTimeAccessor) nether).vbp$setEmptyTime(400);
            helper.runAfterDelay(3, () -> {
                int offEmpty = ((ServerLevelEmptyTimeAccessor) nether).vbp$emptyTime();
                manager.removeTicket(TicketType.PORTAL, pos, unloaded, portal);
                ParityConfig.NATIVE_DIMENSION_ACTIVITY.set(true);
                check(offEmpty >= 400, "switch off: the portal ticket still kept the Nether active (" + offEmpty + ")");
                helper.succeed();
            });
        });
    }

    // ---- SYS-03 ----

    @GameTest(template = T, batch = "sys_core_nether")
    public static void sys_core_portal_tickets_saved(GameTestHelper helper) {
        ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
        DistanceManager manager = ChunkActivity.distanceManager(nether);
        DistanceManagerAccessor accessor = (DistanceManagerAccessor) manager;
        ChunkPos pos = new ChunkPos(-9100, -9000);
        BlockPos portal = pos.getWorldPosition().above(64);
        int unloaded = ChunkLevel.MAX_LEVEL + 1;
        manager.addTicket(TicketType.PORTAL, pos, unloaded, portal);
        for (Ticket<?> ticket : accessor.vbp$tickets().get(pos.toLong())) {
            if (ticket.getType() == TicketType.PORTAL) {
                TicketAccessor t = (TicketAccessor) (Object) ticket;
                t.vbp$setCreatedTick(accessor.vbp$ticketTickCounter() - 100L);
            }
        }
        PortalTickets data = PortalTickets.get(nether);
        check(data.isDirty(), "portal ticket data is not saved");
        CompoundTag tag = data.save(new CompoundTag(), nether.registryAccess());
        manager.removeTicket(TicketType.PORTAL, pos, unloaded, portal);
        List<PortalTickets.Entry> entries = PortalTickets.read(tag).stream().filter(e -> e.chunk() == pos.toLong()).toList();
        check(entries.size() == 1, "the portal ticket was not saved: " + tag);
        PortalTickets.Entry entry = entries.get(0);
        check(entry.ticksLeft() == 200L && entry.level() == unloaded && entry.portal().equals(portal), "wrong saved ticket " + entry);
        PortalTickets.restore(nether, entries);
        boolean restored = false;
        for (Ticket<?> ticket : accessor.vbp$tickets().get(pos.toLong())) {
            if (ticket.getType() == TicketType.PORTAL) {
                long left = 300L - (accessor.vbp$ticketTickCounter() - ((TicketAccessor) (Object) ticket).vbp$createdTick());
                restored = left == 200L;
            }
        }
        manager.removeTicket(TicketType.PORTAL, pos, unloaded, portal);
        check(restored, "the restored ticket does not have its remaining time");
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_core_ticket_countdown_pauses_while_busy(GameTestHelper helper) {
        ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
        DistanceManager manager = ChunkActivity.distanceManager(nether);
        DistanceManagerAccessor accessor = (DistanceManagerAccessor) manager;
        ChunkPos pos = new ChunkPos(-9200, -9000);
        BlockPos portal = pos.getWorldPosition();
        int unloaded = ChunkLevel.MAX_LEVEL + 1;
        manager.addTicket(TicketType.PORTAL, pos, unloaded, portal);
        TicketAccessor ticket = null;
        for (Ticket<?> t : accessor.vbp$tickets().get(pos.toLong())) {
            if (t.getType() == TicketType.PORTAL) {
                ticket = (TicketAccessor) (Object) t;
            }
        }
        long created = ticket.vbp$createdTick();
        ChunkActivity.pauseCountdowns(accessor.vbp$tickets(), chunk -> chunk == pos.toLong());
        long paused = ticket.vbp$createdTick();
        ChunkActivity.pauseCountdowns(accessor.vbp$tickets(), chunk -> false);
        long running = ticket.vbp$createdTick();
        manager.removeTicket(TicketType.PORTAL, pos, unloaded, portal);
        check(paused == created + 1 && running == paused, "countdown pause: " + created + " -> " + paused + " -> " + running);
        helper.succeed();
    }

    // ---- SYS-04 ----

    @GameTest(template = T, batch = "sys_core_fire")
    public static void sys_core_fire_needs_nearby_player(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerLevel nether = server.getLevel(Level.NETHER);
        GameRules.Value<?> rule = NativeRules.rule(server.getGameRules(), NativeRules.FIRE_SPREAD_RADIUS);
        check(rule instanceof GameRules.IntegerValue v && v.get() == 128, "fire_spread_radius_around_player is not registered with 128");
        GameRules.IntegerValue radius = (GameRules.IntegerValue) rule;
        // The test server turns doFireTick off; the fire rule only matters with it on.
        GameRules.BooleanValue fireTick = server.getGameRules().getRule(GameRules.RULE_DOFIRETICK);
        boolean previousFireTick = fireTick.get();
        fireTick.set(true, server);
        BlockPos pos = netherSpot(nether, 0);
        // Old fire (age 4) on stone with nothing to burn: its spread tick removes it, natively only with a player near.
        BlockState fire = Blocks.FIRE.defaultBlockState().setValue(net.minecraft.world.level.block.FireBlock.AGE, 4);
        nether.setBlock(pos.below(), Blocks.STONE.defaultBlockState(), 2 | 16);
        nether.setBlock(pos, fire, 2 | 16);
        check(nether.getBlockState(pos).is(Blocks.FIRE), "test setup: fire did not stay");
        nether.getBlockState(pos).tick(nether, pos, nether.getRandom());
        check(nether.getBlockState(pos).is(Blocks.FIRE), "fire far from every player still ran its spread tick");
        radius.set(-1, server);
        try {
            nether.getBlockState(pos).tick(nether, pos, nether.getRandom());
            check(!nether.getBlockState(pos).is(Blocks.FIRE), "radius -1: burnt-out fire was not removed");
            radius.set(128, server);
            nether.setBlock(pos, fire, 2 | 16);
            run(ParityConfig.NATIVE_FIRE_SPREAD_RADIUS, false, () -> nether.getBlockState(pos).tick(nether, pos, nether.getRandom()));
            check(!nether.getBlockState(pos).is(Blocks.FIRE), "switch off: fire far from players did not tick");

            // Lava next to planks: no ignition without a player near.
            BlockPos lava = netherSpot(nether, 1);
            nether.setBlock(lava, Fluids.LAVA.getSource(false).createLegacyBlock(), 2 | 16);
            for (BlockPos p : BlockPos.betweenClosed(lava.offset(-2, 1, -2), lava.offset(2, 3, 2))) {
                if ((p.getX() + p.getY() + p.getZ() & 1) == 0) {
                    nether.setBlock(p, Blocks.OAK_PLANKS.defaultBlockState(), 2 | 16);
                }
            }
            RandomSource random = RandomSource.create(42L);
            for (int i = 0; i < 400; i++) {
                nether.getFluidState(lava).randomTick(nether, lava, random);
            }
            check(countFire(nether, lava) == 0, "lava far from players set fire");
            radius.set(-1, server);
            for (int i = 0; i < 400; i++) {
                nether.getFluidState(lava).randomTick(nether, lava, random);
            }
            check(countFire(nether, lava) > 0, "radius -1: lava never set fire");

            // Lightning on netherrack.
            if (nether.getDifficulty() == Difficulty.NORMAL || nether.getDifficulty() == Difficulty.HARD) {
                BlockPos strike = netherSpot(nether, 2);
                nether.setBlock(strike.below(), Blocks.NETHERRACK.defaultBlockState(), 2 | 16);
                radius.set(128, server);
                bolt(nether, strike).tick();
                check(!nether.getBlockState(strike).is(Blocks.FIRE), "lightning far from players placed fire");
                radius.set(-1, server);
                bolt(nether, strike).tick();
                check(nether.getBlockState(strike).is(Blocks.FIRE), "radius -1: lightning placed no fire");
            }
        } finally {
            radius.set(128, server);
            fireTick.set(previousFireTick, server);
        }
        helper.succeed();
    }

    private static LightningBolt bolt(ServerLevel level, BlockPos pos) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        bolt.moveTo(Vec3.atBottomCenterOf(pos));
        return bolt;
    }

    private static int countFire(ServerLevel level, BlockPos center) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-3, -1, -3), center.offset(3, 4, 3))) {
            if (level.getBlockState(p).is(Blocks.FIRE)) {
                n++;
            }
        }
        return n;
    }

    @GameTest(template = T)
    public static void sys_core_fire_radius_distance(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        player.moveTo(Vec3.atLowerCornerOf(pos).add(127.5, 0, 0));
        boolean near = FireSpread.canSpreadFireAround(helper.getLevel(), pos);
        player.moveTo(Vec3.atLowerCornerOf(pos).add(128.0, 0, 0));
        boolean edge = FireSpread.canSpreadFireAround(helper.getLevel(), pos) && helper.getLevel().players().stream()
            .filter(p -> p != player && !p.isSpectator()).noneMatch(p -> p.position().distanceTo(Vec3.atLowerCornerOf(pos)) < 128);
        player.discard();
        check(near, "a player 127.5 blocks away does not let fire spread");
        check(!edge, "a player exactly 128 blocks away lets fire spread (native: strictly less)");
        helper.succeed();
    }

    // ---- SYS-05 ----

    private static final class FakeHost implements PauseWhenEmpty.Host {
        int ticks;

        @Override
        public int vbp$emptyTicks() {
            return this.ticks;
        }

        @Override
        public void vbp$setEmptyTicks(int ticks) {
            this.ticks = ticks;
        }
    }

    @GameTest(template = T)
    public static void sys_core_pause_when_empty(GameTestHelper helper) {
        Properties raw = new Properties();
        DedicatedServerProperties properties = new DedicatedServerProperties(raw);
        check(properties instanceof PauseWhenEmpty.Properties p && p.vbp$pauseWhenEmptySeconds() == 60,
            "pause-when-empty-seconds does not default to 60");
        check("60".equals(raw.getProperty("pause-when-empty-seconds")), "pause-when-empty-seconds is not written to server.properties");
        Properties five = new Properties();
        five.setProperty("pause-when-empty-seconds", "5");
        check(((PauseWhenEmpty.Properties) new DedicatedServerProperties(five)).vbp$pauseWhenEmptySeconds() == 5, "the property value is not read");

        FakeHost host = new FakeHost();
        for (int i = 1; i < 20; i++) {
            check(PauseWhenEmpty.evaluate(host, 1, 0, false) == PauseWhenEmpty.Outcome.RUN, "paused before 20 empty ticks");
        }
        check(PauseWhenEmpty.evaluate(host, 1, 0, false) == PauseWhenEmpty.Outcome.PAUSE_NOW, "no pause at 20 empty ticks");
        check(PauseWhenEmpty.evaluate(host, 1, 0, false) == PauseWhenEmpty.Outcome.PAUSED, "not paused after 20 empty ticks");
        check(PauseWhenEmpty.evaluate(host, 1, 0, true) == PauseWhenEmpty.Outcome.RUN && host.ticks == 0, "sprinting did not reset the counter");
        host.ticks = 21;
        check(PauseWhenEmpty.evaluate(host, 1, 1, false) == PauseWhenEmpty.Outcome.RUN && host.ticks == 0, "a player did not reset the counter");
        check(PauseWhenEmpty.evaluate(host, 0, 0, false) == PauseWhenEmpty.Outcome.RUN, "0 seconds paused");
        check(!PauseWhenEmpty.tick(helper.getLevel().getServer(), 0), "a 0-second threshold paused the server");
        check(PauseWhenEmpty.seconds(helper.getLevel().getServer()) == 0, "a non-dedicated server has a pause threshold");
        helper.succeed();
    }

    // ---- SYS-06 ----

    @GameTest(template = T)
    public static void sys_core_bee_rabbit_dimensions(GameTestHelper helper) {
        EntityDimensions bee = EntityType.BEE.getDimensions();
        check(bee.width() == 0.55F && bee.height() == 0.5F && bee.eyeHeight() == 0.3F, "bee box " + bee);
        EntityDimensions rabbit = EntityType.RABBIT.getDimensions();
        check(rabbit.width() == 0.49F && rabbit.height() == 0.6F && rabbit.eyeHeight() == 0.59F, "rabbit box " + rabbit);
        Rabbit baby = helper.spawn(EntityType.RABBIT, new BlockPos(2, 2, 2));
        baby.setBaby(true);
        baby.refreshDimensions();
        EntityDimensions babyDims = baby.getDimensions(Pose.STANDING);
        check(babyDims.width() == 0.24F && babyDims.height() == 0.4F && baby.getEyeHeight() == 0.39F, "baby rabbit box " + babyDims);
        check(Math.abs(baby.getBbWidth() - 0.24F) < 1e-6, "baby rabbit entity box " + baby.getBbWidth());
        run(ParityConfig.NATIVE_MOB_DIMENSIONS, false, () -> {
            EntityDimensions old = EntityType.BEE.getDimensions();
            check(old.width() == 0.7F && old.height() == 0.6F, "switch off: bee box " + old);
            check(baby.getDimensions(Pose.STANDING).width() == 0.2F, "switch off: baby rabbit box");
        });
        helper.succeed();
    }

    // ---- SYS-07 ----

    @GameTest(template = T)
    public static void sys_core_pvp_rule(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerPlayer a = helper.makeMockServerPlayerInLevel();
        ServerPlayer b = helper.makeMockServerPlayerInLevel();
        GameRules.Value<?> rule = NativeRules.rule(server.getGameRules(), NativeRules.PVP);
        check(rule instanceof GameRules.BooleanValue v && v.get(), "pvp rule missing or not true");
        GameRules.BooleanValue pvp = (GameRules.BooleanValue) rule;
        boolean serverPvp = server.isPvpAllowed();
        server.setPvpAllowed(true);
        boolean before = a.canHarmPlayer(b);
        pvp.set(false, server);
        boolean off = a.canHarmPlayer(b);
        boolean switchOff = with(ParityConfig.NATIVE_PVP_GAMERULE, false, () -> a.canHarmPlayer(b));
        pvp.set(true, server);
        server.setPvpAllowed(serverPvp);
        a.discard();
        b.discard();
        check(before, "players cannot harm each other with pvp true");
        check(!off, "pvp false still lets players harm each other");
        check(switchOff, "switch off: the rule still blocks pvp");
        helper.succeed();
    }

    // ---- SYS-08 ----

    @GameTest(template = T)
    public static void sys_core_nether_portal_rule(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        GameRules.BooleanValue rule = (GameRules.BooleanValue) NativeRules.rule(server.getGameRules(), NativeRules.ALLOW_ENTERING_NETHER);
        check(rule != null && rule.get(), "allow_entering_nether_using_portals missing or not true");
        BlockPos rel = new BlockPos(3, 2, 3);
        BlockPos abs = helper.absolutePos(rel);
        helper.getLevel().setBlock(abs, Blocks.NETHER_PORTAL.defaultBlockState(), 2 | 16);
        Pig pig = helper.spawn(EntityType.PIG, rel);
        pig.setNoAi(true);
        rule.set(false, server);
        pig.setAsInsidePortal((net.minecraft.world.level.block.Portal) Blocks.NETHER_PORTAL, abs);
        helper.runAfterDelay(5, () -> {
            boolean stayed = !pig.isRemoved() && pig.level() == helper.getLevel();
            rule.set(true, server);
            check(stayed, "an entity entered the Nether with allow_entering_nether_using_portals false");
            check(with(ParityConfig.NATIVE_NETHER_PORTAL_GAMERULE, false, () -> NativeRules.netherPortals(server)), "switch off: the rule still applies");
            pig.discard();
            helper.succeed();
        });
    }

    // ---- SYS-09 ----

    @GameTest(template = T)
    public static void sys_core_command_blocks_rule(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        GameRules.BooleanValue rule = (GameRules.BooleanValue) NativeRules.rule(server.getGameRules(), NativeRules.COMMAND_BLOCKS_WORK);
        check(rule != null && rule.get(), "command_blocks_work missing or not true");
        BlockPos rel = new BlockPos(1, 2, 1);
        helper.setBlock(rel, Blocks.COMMAND_BLOCK);
        CommandBlockEntity be = (CommandBlockEntity) helper.getBlockEntity(rel);
        BaseCommandBlock block = be.getCommandBlock();
        block.setCommand("setblock ~ ~1 ~ minecraft:stone");
        rule.set(false, server);
        boolean ranWhileOff;
        try {
            block.performCommand(helper.getLevel());
            ranWhileOff = helper.getBlockState(rel.above()).is(Blocks.STONE);
        } finally {
            rule.set(true, server);
        }
        check(!ranWhileOff, "a command block ran with command_blocks_work false");
        helper.runAfterDelay(1, () -> {
            block.performCommand(helper.getLevel());
            check(helper.getBlockState(rel.above()).is(Blocks.STONE), "a command block did not run with command_blocks_work true");
            helper.setBlock(rel.above(), Blocks.AIR);
            helper.runAfterDelay(1, () -> {
                rule.set(false, server);
                ParityConfig.NATIVE_COMMAND_BLOCKS_GAMERULE.set(false);
                try {
                    block.performCommand(helper.getLevel());
                } finally {
                    ParityConfig.NATIVE_COMMAND_BLOCKS_GAMERULE.set(true);
                    rule.set(true, server);
                }
                check(helper.getBlockState(rel.above()).is(Blocks.STONE), "switch off: the rule still stopped the command block");
                helper.succeed();
            });
        });
    }

    // ---- SYS-10 ----

    @GameTest(template = T)
    public static void sys_core_spawner_blocks_rule(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        GameRules.BooleanValue rule = (GameRules.BooleanValue) NativeRules.rule(server.getGameRules(), NativeRules.SPAWNER_BLOCKS_WORK);
        check(rule != null && rule.get(), "spawner_blocks_work missing or not true");
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        BlockPos rel = new BlockPos(3, 2, 3);
        player.moveTo(Vec3.atCenterOf(helper.absolutePos(rel.above(2))));
        helper.setBlock(rel, Blocks.SPAWNER);
        SpawnerBlockEntity spawner = (SpawnerBlockEntity) helper.getBlockEntity(rel);
        spawner.setEntityId(EntityType.PIG, helper.getLevel().getRandom());
        BlockPos abs = helper.absolutePos(rel);
        rule.set(false, server);
        try {
            int before = spawnDelay(spawner);
            spawner.getSpawner().serverTick(helper.getLevel(), abs);
            check(spawnDelay(spawner) == before, "a spawner ticked with spawner_blocks_work false");
            UseOnContext context = new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs), net.minecraft.core.Direction.UP, abs, false));
            ItemStack egg = new ItemStack(Items.COW_SPAWN_EGG);
            player.setItemInHand(InteractionHand.MAIN_HAND, egg);
            InteractionResult result = egg.getItem().useOn(context);
            check(result == InteractionResult.FAIL && egg.getCount() == 1, "a spawn egg retyped a spawner with spawner_blocks_work false: " + result);
            helper.setBlock(rel.east(), Blocks.TRIAL_SPAWNER);
            TrialSpawnerBlockEntity trial = (TrialSpawnerBlockEntity) helper.getBlockEntity(rel.east());
            check(!trial.getTrialSpawner().canSpawnInLevel(helper.getLevel()), "a trial spawner can spawn with spawner_blocks_work false");
            run(ParityConfig.NATIVE_SPAWNER_BLOCKS_GAMERULE, false,
                () -> check(trial.getTrialSpawner().canSpawnInLevel(helper.getLevel()) == trialAllowed(helper), "switch off: the rule still stops trial spawners"));
        } finally {
            rule.set(true, server);
        }
        int before = spawnDelay(spawner);
        spawner.getSpawner().serverTick(helper.getLevel(), abs);
        player.discard();
        check(spawnDelay(spawner) != before, "a spawner near a player did not tick with spawner_blocks_work true");
        helper.succeed();
    }

    private static boolean trialAllowed(GameTestHelper helper) {
        return helper.getLevel().getDifficulty() != Difficulty.PEACEFUL && helper.getLevel().getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING);
    }

    private static int spawnDelay(SpawnerBlockEntity spawner) {
        CompoundTag tag = spawner.getSpawner().save(new CompoundTag());
        return tag.getShort("Delay");
    }

    // ---- SYS-11 ----

    @GameTest(template = T)
    public static void sys_core_player_movement_rule(GameTestHelper helper) throws Exception {
        MinecraftServer server = helper.getLevel().getServer();
        GameRules.BooleanValue rule = (GameRules.BooleanValue) NativeRules.rule(server.getGameRules(), NativeRules.PLAYER_MOVEMENT_CHECK);
        check(rule != null && rule.get(), "player_movement_check missing or not true");
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ((ClientLoaded.State) player.connection).vbp$markClientLoaded();
        Field awaiting = net.minecraft.server.network.ServerGamePacketListenerImpl.class.getDeclaredField("awaitingPositionFromClient");
        awaiting.setAccessible(true);
        Field tickCount = net.minecraft.server.network.ServerGamePacketListenerImpl.class.getDeclaredField("tickCount");
        tickCount.setAccessible(true);
        tickCount.setInt(player.connection, 5);
        Vec3 start = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(3, 3, 3)));
        player.setNoGravity(true);
        try {
            Vec3 checked = move(player, awaiting, start, start.add(0, 30, 0));
            check(checked.distanceTo(start) < 1.0E-3, "moving 30 blocks up in one packet was not refused with player_movement_check true");
            rule.set(false, server);
            Vec3 unchecked = move(player, awaiting, start, start.add(0, 30, 0));
            check(unchecked.distanceTo(start.add(0, 30, 0)) < 1.0E-3, "player_movement_check false still refused the move: " + unchecked);
            ParityConfig.NATIVE_PLAYER_MOVEMENT_GAMERULE.set(false);
            Vec3 switchOff = move(player, awaiting, start, start.add(0, 30, 0));
            check(switchOff.distanceTo(start) < 1.0E-3, "switch off: the rule still disabled the check");
        } finally {
            ParityConfig.NATIVE_PLAYER_MOVEMENT_GAMERULE.set(true);
            rule.set(true, server);
            player.discard();
        }
        helper.succeed();
    }

    private static Vec3 move(ServerPlayer player, Field awaiting, Vec3 start, Vec3 target) throws Exception {
        player.connection.teleport(start.x, start.y, start.z, 0.0F, 0.0F);
        awaiting.set(player.connection, null);
        Method reset = net.minecraft.server.network.ServerGamePacketListenerImpl.class.getDeclaredMethod("resetPosition");
        reset.setAccessible(true);
        reset.invoke(player.connection);
        player.connection.handleMovePlayer(new ServerboundMovePlayerPacket.Pos(target.x, target.y, target.z, false));
        awaiting.set(player.connection, null);
        return player.position();
    }

    // ---- SYS-12 ----

    @GameTest(template = T)
    public static void sys_core_creative_portal_delay_default(GameTestHelper helper) {
        check(new GameRules().getInt(GameRules.RULE_PLAYERS_NETHER_PORTAL_CREATIVE_DELAY) == 0, "new worlds do not get creative delay 0");
        check(with(ParityConfig.NATIVE_PORTAL_CREATIVE_DELAY, false, () -> new GameRules().getInt(GameRules.RULE_PLAYERS_NETHER_PORTAL_CREATIVE_DELAY)) == 1,
            "switch off: creative delay default is not 1");
        CompoundTag saved = new CompoundTag();
        saved.putString("playersNetherPortalCreativeDelay", "7");
        check(new GameRules(new Dynamic<>(NbtOps.INSTANCE, saved)).getInt(GameRules.RULE_PLAYERS_NETHER_PORTAL_CREATIVE_DELAY) == 7, "a saved value is overwritten");
        helper.succeed();
    }

    // ---- SYS-13 ----

    @GameTest(template = T)
    public static void sys_core_client_loaded_protection(GameTestHelper helper) throws Exception {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        DamageSource fall = helper.getLevel().damageSources().magic();
        player.getAbilities().invulnerable = false;
        ClientLoaded.State state = (ClientLoaded.State) player.connection;
        check(player.isInvulnerableTo(fall), "a player that has not loaded can be hurt");
        player.connection.handlePlayerCommand(new ServerboundPlayerCommandPacket(player, ServerboundPlayerCommandPacket.Action.START_SPRINTING));
        check(!player.isSprinting(), "a command packet was handled before the client loaded");
        state.vbp$markClientLoaded();
        check(!player.isInvulnerableTo(fall), "a loaded player is still invulnerable");
        player.connection.handlePlayerCommand(new ServerboundPlayerCommandPacket(player, ServerboundPlayerCommandPacket.Action.START_SPRINTING));
        check(player.isSprinting(), "a loaded player's command packet was ignored");
        // The 1.21.1 fixed 60-tick protection is gone: spawnInvulnerableTime is still 60 here.
        Field spawnInvulnerable = ServerPlayer.class.getDeclaredField("spawnInvulnerableTime");
        spawnInvulnerable.setAccessible(true);
        check(spawnInvulnerable.getInt(player) > 0, "test setup: spawnInvulnerableTime already ran out");
        float health = player.getHealth();
        player.hurt(fall, 2.0F);
        check(player.getHealth() < health, "the 1.21.1 spawn protection still blocks damage");
        player.invulnerableTime = 0;
        float health2 = player.getHealth();
        run(ParityConfig.NATIVE_SPAWN_INVULNERABILITY, false, () -> player.hurt(fall, 2.0F));
        check(player.getHealth() == health2, "switch off: the 1.21.1 spawn protection is gone");
        // Ender pearl damage while changing dimension.
        Field changing = ServerPlayer.class.getDeclaredField("isChangingDimension");
        changing.setAccessible(true);
        changing.setBoolean(player, true);
        boolean pearl = PearlDamage.active();
        boolean[] pearlInvulnerable = new boolean[1];
        PearlDamage.run(() -> pearlInvulnerable[0] = player.isInvulnerableTo(fall));
        boolean otherInvulnerable = player.isInvulnerableTo(fall);
        changing.setBoolean(player, false);
        check(!pearl && !pearlInvulnerable[0], "ender pearl damage is blocked while changing dimension");
        check(otherInvulnerable, "other damage is not blocked while changing dimension");
        // Death: not loaded until respawn.
        state.vbp$markClientUnloadedAfterDeath();
        check(player.isInvulnerableTo(fall), "a dead player waiting for respawn counts as loaded");
        state.vbp$restartClientLoadTimerAfterRespawn();
        for (int i = 0; i < ClientLoaded.TIMEOUT; i++) {
            state.vbp$tickClientLoadTimeout();
        }
        check(state.vbp$hasClientLoaded(), "the 60-tick timeout did not mark the client loaded");
        player.discard();
        helper.succeed();
    }

    // ---- SYS-14 ----

    @GameTest(template = T)
    public static void sys_core_respawn_search_avoids_liquid(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        GameRules.IntegerValue spawnRadius = server.getGameRules().getRule(GameRules.RULE_SPAWN_RADIUS);
        int previous = spawnRadius.get();
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        BlockPos floor = helper.absolutePos(new BlockPos(3, 1, 3));
        helper.getLevel().setBlock(floor, Blocks.STONE.defaultBlockState(), 3);
        helper.getLevel().setBlock(floor.above(), Blocks.WATER.defaultBlockState(), 3);
        helper.getLevel().setBlock(floor.above(2), Blocks.WATER.defaultBlockState(), 3);
        for (int y = 3; y < 12; y++) {
            helper.getLevel().setBlock(floor.above(y), Blocks.AIR.defaultBlockState(), 3);
        }
        spawnRadius.set(0, server);
        try {
            BlockPos nativePos = player.adjustSpawnLocation(helper.getLevel(), floor.above());
            check(nativePos.equals(floor.above(3)), "respawn search put the player into water: " + nativePos.subtract(floor));
            BlockPos oldPos = with(ParityConfig.NATIVE_RESPAWN_SEARCH, false, () -> player.adjustSpawnLocation(helper.getLevel(), floor.above()));
            check(oldPos.equals(floor.above()), "switch off: 1.21.1 search did not keep the water spot: " + oldPos.subtract(floor));
        } finally {
            spawnRadius.set(previous, server);
            player.discard();
        }
        helper.succeed();
    }

    // ---- SYS-16 / SYS-17 ----

    @GameTest(template = T)
    public static void sys_core_native_gamerule_ids(GameTestHelper helper) throws CommandSyntaxException {
        MinecraftServer server = helper.getLevel().getServer();
        GameRules rules = server.getGameRules();
        boolean keep = rules.getBoolean(GameRules.RULE_KEEPINVENTORY);
        boolean raids = rules.getBoolean(GameRules.RULE_DISABLE_RAIDS);
        try {
            command(server, "gamerule keep_inventory true");
            check(rules.getBoolean(GameRules.RULE_KEEPINVENTORY), "gamerule keep_inventory did not set keepInventory");
            check(command(server, "gamerule minecraft:keep_inventory") == 1, "qualified query result");
            command(server, "gamerule minecraft:keep_inventory false");
            check(!rules.getBoolean(GameRules.RULE_KEEPINVENTORY), "qualified set");
            command(server, "gamerule raids false");
            check(rules.getBoolean(GameRules.RULE_DISABLE_RAIDS), "raids false did not set disableRaids true");
            check(command(server, "gamerule raids") == 0, "raids query is not in the native sense");
            command(server, "gamerule keepInventory true");
            check(rules.getBoolean(GameRules.RULE_KEEPINVENTORY), "the 1.21.1 id no longer works");
            check(!parses(server, "gamerule random_tick_speed -1"), "random_tick_speed accepts -1");
            check(!parses(server, "gamerule randomTickSpeed -1"), "randomTickSpeed accepts -1 (native bounds)");
            check(!parses(server, "gamerule max_snow_accumulation_height 9"), "snow height accepts 9");
            check(parses(server, "gamerule minecraft:spawn_monsters true") && parses(server, "gamerule minecraft:tnt_explodes true")
                && parses(server, "gamerule minecraft:pvp false") && parses(server, "gamerule minecraft:fire_spread_radius_around_player -1"),
                "native rules lack their minecraft: ids");
            check(!parses(server, "gamerule fire_spread_radius_around_player -2"), "fire radius accepts -2");
        } finally {
            rules.getRule(GameRules.RULE_KEEPINVENTORY).set(keep, server);
            rules.getRule(GameRules.RULE_DISABLE_RAIDS).set(raids, server);
        }
        // Saved rules under native ids and out-of-range values.
        CompoundTag saved = new CompoundTag();
        saved.putString("keep_inventory", "true");
        saved.putString("minecraft:raids", "false");
        saved.putString("randomTickSpeed", "-3");
        GameRules loaded = new GameRules(new Dynamic<>(NbtOps.INSTANCE, saved));
        check(loaded.getBoolean(GameRules.RULE_KEEPINVENTORY) && loaded.getBoolean(GameRules.RULE_DISABLE_RAIDS), "native ids in a save are not read");
        check(loaded.getInt(GameRules.RULE_RANDOMTICKING) == 0, "a negative random tick speed is not clamped on load");
        // Switch off: 1.21.1 grammar and values.
        ParityConfig.NATIVE_GAMERULE_IDS.set(false);
        try {
            CommandDispatcher<CommandSourceStack> fresh = new CommandDispatcher<>();
            GameRuleCommand.register(fresh);
            check(fresh.getRoot().getChild("gamerule").getChild("keep_inventory") == null, "switch off: native literals still added");
            check(fresh.parse("gamerule randomTickSpeed -1", source(server)).getExceptions().isEmpty()
                && !fresh.parse("gamerule randomTickSpeed -1", source(server)).getReader().canRead(), "switch off: bounds still applied");
            GameRules oldLoad = new GameRules(new Dynamic<>(NbtOps.INSTANCE, saved));
            check(!oldLoad.getBoolean(GameRules.RULE_KEEPINVENTORY) && oldLoad.getInt(GameRules.RULE_RANDOMTICKING) == -3, "switch off: native load still applied");
        } finally {
            ParityConfig.NATIVE_GAMERULE_IDS.set(true);
        }
        helper.succeed();
    }

    // ---- SYS-18 / SYS-19 ----

    @GameTest(template = T)
    public static void sys_core_attribute_aliases(GameTestHelper helper) throws CommandSyntaxException {
        check(BuiltInRegistries.ATTRIBUTE.get(ResourceLocation.withDefaultNamespace("scale")) == Attributes.SCALE.value(), "minecraft:scale does not resolve");
        check(BuiltInRegistries.ATTRIBUTE.get(ResourceLocation.withDefaultNamespace("block_interaction_range")) == Attributes.BLOCK_INTERACTION_RANGE.value(),
            "minecraft:block_interaction_range does not resolve");
        check(BuiltInRegistries.ATTRIBUTE.get(ResourceLocation.withDefaultNamespace("spawn_reinforcements")) == Attributes.SPAWN_REINFORCEMENTS_CHANCE.value(),
            "minecraft:spawn_reinforcements does not resolve");
        check(Attribute.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, new com.google.gson.JsonPrimitive("minecraft:max_health")).result()
            .filter(h -> h.value() == Attributes.MAX_HEALTH.value()).isPresent(), "the attribute codec does not read minecraft:max_health");
        Pig pig = helper.spawn(EntityType.PIG, new BlockPos(2, 2, 2));
        pig.addTag("sys_core_attr");
        MinecraftServer server = helper.getLevel().getServer();
        int result = command(server, "attribute @e[tag=sys_core_attr,limit=1] minecraft:max_health base get");
        check(result == 10, "attribute minecraft:max_health base get returned " + result);
        check(BuiltInRegistries.ATTRIBUTE.get(ResourceLocation.withDefaultNamespace("generic.scale")) == Attributes.SCALE.value(), "the 1.21.1 id no longer resolves");
        pig.discard();
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_core_new_attributes(GameTestHelper helper) {
        Holder<Attribute> tempt = NativeAttributes.temptRange();
        Holder<Attribute> camera = NativeAttributes.cameraDistance();
        Holder<Attribute> nameTag = NativeAttributes.nameTagDistance();
        Holder<Attribute> below = NativeAttributes.belowNameDistance();
        check(tempt != null && camera != null && nameTag != null && below != null, "native attributes missing");
        check(DefaultAttributes.getSupplier(EntityType.COW).getBaseValue(tempt) == 10.0, "cow tempt range");
        check(!DefaultAttributes.getSupplier(EntityType.ZOMBIE).hasAttribute(tempt), "zombie has a tempt range");
        check(DefaultAttributes.getSupplier(ModEntityTypes.HAPPY_GHAST.get()).getBaseValue(tempt) == 16.0, "happy ghast tempt range");
        check(DefaultAttributes.getSupplier(ModEntityTypes.SULFUR_CUBE.get()).getBaseValue(tempt) == 8.0, "sulfur cube tempt range");
        check(DefaultAttributes.getSupplier(EntityType.ENDER_DRAGON).getBaseValue(camera) == 16.0
            && DefaultAttributes.getSupplier(EntityType.GHAST).getBaseValue(camera) == 8.0
            && DefaultAttributes.getSupplier(EntityType.GIANT).getBaseValue(camera) == 16.0
            && DefaultAttributes.getSupplier(ModEntityTypes.HAPPY_GHAST.get()).getBaseValue(camera) == 8.0, "camera distances");
        check(DefaultAttributes.getSupplier(EntityType.ARMOR_STAND).getBaseValue(camera) == 4.0
            && DefaultAttributes.getSupplier(EntityType.ZOMBIE).getBaseValue(nameTag) == 64.0
            && DefaultAttributes.getSupplier(EntityType.ZOMBIE).getBaseValue(below) == 10.0
            && DefaultAttributes.getSupplier(EntityType.ZOMBIE).hasAttribute(Attributes.ENTITY_INTERACTION_RANGE), "living attributes");
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_core_tempt_range_attribute(GameTestHelper helper) throws Exception {
        Holder<Attribute> tempt = NativeAttributes.temptRange();
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT));
        Cow cow = helper.spawn(EntityType.COW, new BlockPos(3, 2, 3));
        cow.setNoAi(true);
        player.moveTo(cow.position().add(15.0, 0.0, 0.0));
        TemptGoal goal = null;
        for (WrappedGoal wrapped : cow.goalSelector.getAvailableGoals()) {
            if (wrapped.getGoal() instanceof TemptGoal t) {
                goal = t;
            }
        }
        check(goal != null, "cow has no tempt goal");
        boolean atTen = goal.canUse();
        cow.getAttribute(tempt).setBaseValue(20.0);
        boolean atTwenty = goal.canUse();
        TemptGoal g = goal;
        boolean switchOff = with(ParityConfig.NATIVE_ATTRIBUTES, false, g::canUse);
        // Brain mobs: the tempting sensor.
        Goat goat = helper.spawn(EntityType.GOAT, new BlockPos(3, 2, 3));
        goat.setNoAi(true);
        goat.getAttribute(tempt).setBaseValue(20.0);
        TemptingSensor sensor = new TemptingSensor(stack -> stack.is(Items.WHEAT));
        Method doTick = TemptingSensor.class.getDeclaredMethod("doTick", ServerLevel.class, net.minecraft.world.entity.PathfinderMob.class);
        doTick.setAccessible(true);
        doTick.invoke(sensor, helper.getLevel(), goat);
        boolean sensed = goat.getBrain().getMemory(MemoryModuleType.TEMPTING_PLAYER).filter(p -> p == player).isPresent();
        player.discard();
        cow.discard();
        goat.discard();
        check(!atTen, "a player 15 blocks away tempts a cow with tempt range 10");
        check(atTwenty, "tempt_range 20 does not reach a player 15 blocks away");
        check(!switchOff, "switch off: the attribute still sets the range");
        check(sensed, "the tempting sensor ignores tempt_range");
        helper.succeed();
    }
}
