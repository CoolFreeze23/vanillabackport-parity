package com.coolfreeze23.vbparity.fnet;

import static com.coolfreeze23.vbparity.fnet.FnetTestUtil.check;
import static com.coolfreeze23.vbparity.fnet.FnetTestUtil.get;
import static com.coolfreeze23.vbparity.fnet.FnetTestUtil.hasSystemMessage;
import static com.coolfreeze23.vbparity.fnet.FnetTestUtil.invoke;
import static com.coolfreeze23.vbparity.fnet.FnetTestUtil.set;
import static com.coolfreeze23.vbparity.fnet.FnetTestUtil.withSwitch;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.fnet.FnetTestUtil.TestPlayer;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ServerboundChatCommandPacket;
import net.minecraft.network.protocol.game.ServerboundEditBookPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dedicated.DedicatedServerProperties;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.PlayerChunkSender;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.rcon.RconConsoleSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(VBParity.MOD_ID)
@PrefixGameTestTemplate(false)
public class FnetGameTests {
    private static final String T = "ghast_small";
    private static final Class<?> LISTENER = ServerGamePacketListenerImpl.class;

    // ---- FIN-SERVER-19 ----

    @GameTest(template = T)
    public static void fnet_chunk_view_sends_diagonal_neighbours(GameTestHelper helper) {
        ChunkTrackingView view = ChunkTrackingView.of(new ChunkPos(0, 0), 10);
        check(view.contains(9, 9, true), "chunk (9,9) at view distance 10 is not sent (native buffer of 2 on both axes)");
        check(!view.contains(10, 10, true), "chunk (10,10) is sent at view distance 10");
        check(!view.isInViewDistance(9, 9), "the view-distance test without neighbours changed");
        boolean off = withSwitch(ParityConfig.NATIVE_CHUNK_TRACKING_SHAPE, false, () -> view.contains(9, 9, true));
        check(!off, "switch off: chunk (9,9) is still sent");
        helper.succeed();
    }

    // ---- FIN-SERVER-25 ----

    @GameTest(template = T)
    public static void fnet_chunk_batch_counter_never_negative(GameTestHelper helper) {
        PlayerChunkSender sender = new PlayerChunkSender(false);
        sender.onChunkBatchReceivedByClient(10.0F);
        check((int) get(sender, PlayerChunkSender.class, "unacknowledgedBatches") == 0, "an extra acknowledgement drove the batch counter below 0");
        PlayerChunkSender old = new PlayerChunkSender(false);
        int off = withSwitch(ParityConfig.NATIVE_CHUNK_BATCH_CLAMP, false, () -> {
            old.onChunkBatchReceivedByClient(10.0F);
            return (int) get(old, PlayerChunkSender.class, "unacknowledgedBatches");
        });
        check(off == -1, "switch off: the counter is " + off + ", 1.21.1 -1");
        helper.succeed();
    }

    // ---- FIN-SERVER-27 ----

    @GameTest(template = T)
    public static void fnet_rcon_output_without_newlines(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        String on = withSwitch(ParityConfig.NATIVE_RCON_OUTPUT, true, () -> {
            RconConsoleSource source = new RconConsoleSource(server);
            source.sendSystemMessage(Component.literal("a"));
            source.sendSystemMessage(Component.literal("b"));
            return source.getCommandResponse();
        });
        check(on.equals("ab"), "RCON reply with the switch on is '" + on + "', native 'ab'");
        String off = withSwitch(ParityConfig.NATIVE_RCON_OUTPUT, false, () -> {
            RconConsoleSource source = new RconConsoleSource(server);
            source.sendSystemMessage(Component.literal("a"));
            return source.getCommandResponse();
        });
        check(off.equals("a\n"), "switch off: NeoForge's newline is gone: '" + off + "'");
        helper.succeed();
    }

    // ---- FIN-SERVER-28 ----

    @GameTest(template = T)
    public static void fnet_interact_reach_plus_three(GameTestHelper helper) {
        FnetTestUtil.clearArea(helper);
        Cow cow = helper.spawn(EntityType.COW, new Vec3(1.5, 1.0, 6.5));
        cow.setNoAi(true);
        TestPlayer test = FnetTestUtil.player(helper, "fnet-reach", new Vec3(1.5, 1.0, 1.5));
        try {
            ServerPlayer player = test.player();
            double distance = Math.sqrt(cow.getBoundingBox().distanceToSqr(player.getEyePosition()));
            check(distance > 4.0 && distance < 6.0, "test setup: the cow is " + distance + " blocks away");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
            player.connection.handleInteract(ServerboundInteractPacket.createInteractionPacket(cow, false, InteractionHand.MAIN_HAND));
            check(player.getMainHandItem().is(Items.MILK_BUCKET), "milking a cow " + distance + " blocks away was refused (native range + 3)");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
            boolean off = withSwitch(ParityConfig.NATIVE_INTERACT_REACH, false, () -> {
                player.connection.handleInteract(ServerboundInteractPacket.createInteractionPacket(cow, false, InteractionHand.MAIN_HAND));
                return player.getMainHandItem().is(Items.MILK_BUCKET);
            });
            check(!off, "switch off: the 1.21.1 range + 1 still allowed it");
        } finally {
            test.remove();
            cow.discard();
        }
        helper.succeed();
    }

    // ---- FIN-SERVER-30 ----

    @GameTest(template = T)
    public static void fnet_spam_counters_split(GameTestHelper helper) {
        TestPlayer test = FnetTestUtil.player(helper, "fnet-spam", new Vec3(1.5, 1.0, 1.5));
        try {
            for (int i = 0; i < 11; i++) {
                invoke(test.player().connection, LISTENER, "detectRateSpam", new Class<?>[0]);
            }
            SpamThrottle.Counters counters = (SpamThrottle.Counters) test.player().connection;
            check(counters.vbp$commandSpamCount() == 220 && counters.vbp$chatSpamCount() == 0,
                "command spam counted " + counters.vbp$commandSpamCount() + " / chat " + counters.vbp$chatSpamCount() + ", native 220 / 0");
            check(!test.disconnected(test.drain()), "a player was kicked for spam on a server without a spam threshold (native: integrated/LAN servers never kick)");
        } finally {
            test.remove();
        }
        // native threshold rule: the tenth message of a 10 s threshold kicks (1.21.1: the eleventh)
        check(!SpamThrottle.isUnderThreshold(200, 200) && SpamThrottle.isUnderThreshold(180, 200) && SpamThrottle.isUnderThreshold(1000, 0),
            "native isUnderThreshold differs");
        Properties props = new Properties();
        SpamThrottle.Properties defaults = (SpamThrottle.Properties) (Object) new DedicatedServerProperties(props);
        check(defaults.vbp$chatSpamThresholdSeconds() == 10 && defaults.vbp$commandSpamThresholdSeconds() == 10, "spam threshold properties do not default to 10");
        TestPlayer old = FnetTestUtil.player(helper, "fnet-spam-off", new Vec3(1.5, 1.0, 1.5));
        try {
            boolean kicked = withSwitch(ParityConfig.NATIVE_SPAM_THROTTLE, false, () -> {
                for (int i = 0; i < 11; i++) {
                    invoke(old.player().connection, LISTENER, "detectRateSpam", new Class<?>[0]);
                }
                return old.disconnected(old.drain());
            });
            check(kicked, "switch off: the 1.21.1 shared counter no longer kicks");
        } finally {
            old.remove();
        }
        helper.succeed();
    }

    // ---- FIN-SERVER-31 ----

    @GameTest(template = T)
    public static void fnet_idle_walking_is_activity(GameTestHelper helper) {
        FnetTestUtil.clearArea(helper);
        check(walkResetsIdle(helper, "fnet-idle"), "walking did not reset the idle timer");
        check(!withSwitch(ParityConfig.NATIVE_IDLE_ACTIVITY, false, () -> walkResetsIdle(helper, "fnet-idle-off")), "switch off: walking still resets it");
        helper.succeed();
    }

    private static boolean walkResetsIdle(GameTestHelper helper, String name) {
        TestPlayer test = FnetTestUtil.player(helper, name, new Vec3(1.5, 1.0, 1.5));
        try {
            ServerPlayer player = test.player();
            set(player.connection, LISTENER, "tickCount", 5);
            set(player.connection, LISTENER, "awaitingPositionFromClient", null);
            invoke(player.connection, LISTENER, "resetPosition", new Class<?>[0]);
            set(player, ServerPlayer.class, "lastActionTime", 1L);
            Vec3 target = player.position().add(0.5, 0.0, 0.0);
            player.connection.handleMovePlayer(new ServerboundMovePlayerPacket.Pos(target.x, target.y, target.z, true));
            check(player.position().distanceTo(target) < 1.0E-3, "test setup: the move was refused, player at " + player.position());
            return player.getLastActionTime() > 1L;
        } finally {
            test.remove();
        }
    }

    @GameTest(template = T)
    public static void fnet_idle_no_kick_in_end_credits(GameTestHelper helper) {
        check(!creditsIdleKick(helper, "fnet-credits"), "a player in the end credits was kicked as idle");
        check(withSwitch(ParityConfig.NATIVE_IDLE_ACTIVITY, false, () -> creditsIdleKick(helper, "fnet-credits-off")), "switch off: the 1.21.1 idle kick is gone");
        helper.succeed();
    }

    private static boolean creditsIdleKick(GameTestHelper helper, String name) {
        MinecraftServer server = helper.getLevel().getServer();
        int timeout = server.getPlayerIdleTimeout();
        TestPlayer test = FnetTestUtil.player(helper, name, new Vec3(1.5, 1.0, 1.5));
        try {
            ServerPlayer player = test.player();
            player.wonGame = true;
            set(player, ServerPlayer.class, "lastActionTime", 1L);
            server.setPlayerIdleTimeout(1);
            player.connection.tick();
            return test.disconnected(test.drain());
        } finally {
            server.setPlayerIdleTimeout(timeout);
            test.remove();
        }
    }

    // ---- FIN-SERVER-32 ----

    @GameTest(template = T)
    public static void fnet_build_too_low_message(GameTestHelper helper) {
        check(tooLowMessage(helper, "fnet-low"), "using a block below the world sent no 'minimum height' message");
        check(!withSwitch(ParityConfig.NATIVE_BUILD_MESSAGES, false, () -> tooLowMessage(helper, "fnet-low-off")), "switch off: the message is still sent");
        helper.succeed();
    }

    private static boolean tooLowMessage(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        TestPlayer test = FnetTestUtil.player(helper, name, new Vec3(1.5, 1.0, 1.5));
        try {
            ServerPlayer player = test.player();
            BlockPos column = helper.absolutePos(new BlockPos(1, 1, 1));
            player.teleportTo(level, column.getX() + 0.5, level.getMinBuildHeight(), column.getZ() + 0.5, 0.0F, 90.0F);
            FnetTestUtil.clearTeleport(player);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE));
            BlockPos below = new BlockPos(column.getX(), level.getMinBuildHeight() - 1, column.getZ());
            test.drain();
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(below), Direction.UP, below, false);
            player.connection.handleUseItemOn(new ServerboundUseItemOnPacket(InteractionHand.MAIN_HAND, hit, 1));
            return hasSystemMessage(test.drain(), "build.tooLow", true);
        } finally {
            test.remove();
        }
    }

    // ---- FIN-SERVER-33 ----

    @GameTest(template = T)
    public static void fnet_move_check_uses_pre_move_height(GameTestHelper helper) {
        FnetTestUtil.clearArea(helper);
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.SCAFFOLDING);
        TestPlayer test = FnetTestUtil.player(helper, "fnet-scaffold", new Vec3(2.5, 2.0, 2.5));
        try {
            ServerPlayer player = test.player();
            Vec3 top = helper.absoluteVec(new Vec3(2.5, 2.0, 2.5));
            player.setPos(top);
            AABB oldBox = player.getBoundingBox();
            Vec3 into = top.add(0.0, -0.1, 0.0);
            player.setPos(into);
            Class<?>[] types = {LevelReader.class, AABB.class, double.class, double.class, double.class};
            boolean on = (boolean) invoke(player.connection, LISTENER, "isPlayerCollidingWithAnythingNew", types, player.level(), oldBox, into.x, into.y, into.z);
            check(on, "sinking into the top of scaffolding from above was not a new collision (native: shapes at the pre-move height)");
            boolean off = withSwitch(ParityConfig.NATIVE_MOVE_CHECKS, false,
                () -> (boolean) invoke(player.connection, LISTENER, "isPlayerCollidingWithAnythingNew", types, player.level(), oldBox, into.x, into.y, into.z));
            check(!off, "switch off: the 1.21.1 post-move shape still collides");
        } finally {
            test.remove();
            helper.setBlock(new BlockPos(2, 1, 2), Blocks.AIR);
        }
        helper.succeed();
    }

    @GameTest(template = T)
    public static void fnet_vehicle_move_into_wall_rejected(GameTestHelper helper) {
        FnetTestUtil.clearArea(helper);
        helper.setBlock(new BlockPos(5, 1, 2), Blocks.STONE);
        helper.setBlock(new BlockPos(5, 2, 2), Blocks.STONE);
        double on = boatPushedIntoWall(helper, "fnet-boat");
        double wallX = helper.absolutePos(new BlockPos(5, 1, 2)).getX();
        check(Math.abs(on - (wallX - 0.6875)) < 1.0E-6, "a boat moved 0.03 into a wall stayed at " + on + " (native puts it back at " + (wallX - 0.6875) + ")");
        double off = withSwitch(ParityConfig.NATIVE_MOVE_CHECKS, false, () -> boatPushedIntoWall(helper, "fnet-boat-off"));
        check(Math.abs(off - (wallX - 0.6875 + 0.03)) < 1.0E-6, "switch off: the 1.21.1 0.0625 margin no longer accepts it, boat at " + off);
        helper.setBlock(new BlockPos(5, 1, 2), Blocks.AIR);
        helper.setBlock(new BlockPos(5, 2, 2), Blocks.AIR);
        helper.succeed();
    }

    private static double boatPushedIntoWall(GameTestHelper helper, String name) {
        ServerLevel level = helper.getLevel();
        double wallX = helper.absolutePos(new BlockPos(5, 1, 2)).getX();
        Vec3 start = new Vec3(wallX - 0.6875, helper.absolutePos(new BlockPos(0, 1, 0)).getY(), helper.absolutePos(new BlockPos(0, 1, 2)).getZ() + 0.5);
        Boat boat = new Boat(level, start.x, start.y, start.z);
        level.addFreshEntity(boat);
        TestPlayer test = FnetTestUtil.player(helper, name, new Vec3(1.5, 1.0, 1.5));
        try {
            ServerPlayer player = test.player();
            check(player.startRiding(boat, true), "test setup: the player could not ride the boat");
            set(player.connection, LISTENER, "lastVehicle", boat);
            set(player.connection, LISTENER, "awaitingPositionFromClient", null);
            for (String axis : new String[] {"X", "Y", "Z"}) {
                double value = axis.equals("X") ? start.x : axis.equals("Y") ? start.y : start.z;
                set(player.connection, LISTENER, "vehicleFirstGood" + axis, value);
                set(player.connection, LISTENER, "vehicleLastGood" + axis, value);
            }
            boat.setPos(start.x + 0.03, start.y, start.z);
            ServerboundMoveVehiclePacket packet = new ServerboundMoveVehiclePacket(boat);
            boat.setPos(start);
            player.connection.handleMoveVehicle(packet);
            return boat.getX();
        } finally {
            test.player().stopRiding();
            test.remove();
            boat.discard();
        }
    }

    @GameTest(template = T)
    public static void fnet_rotation_applied_while_teleporting(GameTestHelper helper) {
        FnetTestUtil.clearArea(helper);
        check(turnWhileTeleporting(helper, "fnet-turn") == 90.0F, "the head turn of a move packet was dropped while a teleport was pending");
        check(withSwitch(ParityConfig.NATIVE_MOVE_CHECKS, false, () -> turnWhileTeleporting(helper, "fnet-turn-off")) == 0.0F, "switch off: the turn is still applied");
        helper.succeed();
    }

    private static float turnWhileTeleporting(GameTestHelper helper, String name) {
        TestPlayer test = FnetTestUtil.player(helper, name, new Vec3(1.5, 1.0, 1.5));
        try {
            ServerPlayer player = test.player();
            set(player.connection, LISTENER, "tickCount", 5);
            player.connection.teleport(player.getX(), player.getY(), player.getZ(), 0.0F, 0.0F);
            check(get(player.connection, LISTENER, "awaitingPositionFromClient") != null, "test setup: no teleport pending");
            player.connection.handleMovePlayer(new ServerboundMovePlayerPacket.Rot(90.0F, 10.0F, true));
            return player.getYRot();
        } finally {
            test.remove();
        }
    }

    // ---- FIN-SERVER-35 ----

    @GameTest(template = T)
    public static void fnet_full_velocity_follow_up(GameTestHelper helper) {
        ClientboundSetEntityMotionPacket fast = new ClientboundSetEntityMotionPacket(42, new Vec3(10.0, -0.5, 0.0));
        ClientboundSetEntityMotionPacket slow = new ClientboundSetEntityMotionPacket(43, new Vec3(1.0, 0.0, 0.0));
        List<Packet<? super ClientGamePacketListener>> parts = new ArrayList<>();
        parts.add(slow);
        parts.add(fast);
        List<EntityMotionSync.Payload> single = EntityMotionSync.followUps(fast);
        check(single.size() == 1 && single.get(0).entityId() == 42 && single.get(0).motion().x == 10.0 && !single.get(0).added(),
            "a 10 blocks/tick velocity got no full-velocity follow-up: " + single);
        check(EntityMotionSync.followUps(slow).isEmpty(), "a velocity inside the clamp got a follow-up");
        List<EntityMotionSync.Payload> bundled = EntityMotionSync.followUps(new ClientboundBundlePacket(parts));
        check(bundled.size() == 1 && bundled.get(0).entityId() == 42, "a bundle's fast velocity got no follow-up: " + bundled);
        check(withSwitch(ParityConfig.NATIVE_FULL_VELOCITY_SYNC, false, () -> EntityMotionSync.followUps(fast)).isEmpty(), "switch off: follow-ups are still made");
        helper.succeed();
    }

    // ---- FIN-SERVER-36 ----

    @GameTest(template = T)
    public static void fnet_commands_with_hidden_chat(GameTestHelper helper) {
        check(hiddenChatCommandRuns(helper, "fnet-hidden"), "a command was refused while chat is Hidden");
        check(!withSwitch(ParityConfig.NATIVE_COMMANDS_WITH_HIDDEN_CHAT, false, () -> hiddenChatCommandRuns(helper, "fnet-hidden-off")),
            "switch off: commands are no longer refused with Hidden chat");
        helper.succeed();
    }

    private static boolean hiddenChatCommandRuns(GameTestHelper helper, String name) {
        TestPlayer test = FnetTestUtil.player(helper, name, new Vec3(1.5, 1.0, 1.5));
        try {
            ServerPlayer player = test.player();
            player.updateOptions(new ClientInformation("en_us", 2, ChatVisiblity.HIDDEN, true, 0, HumanoidArm.RIGHT, false, false));
            test.drain();
            player.connection.handleChatCommand(new ServerboundChatCommandPacket("list"));
            boolean refused = hasSystemMessage(test.drain(), "chat.disabled.options", false);
            return !refused;
        } finally {
            test.remove();
        }
    }

    // ---- FIN-SERVER-37 ----

    @GameTest(template = T)
    public static void fnet_book_packet_limits(GameTestHelper helper) {
        check(!bookKicks(helper, "fnet-book-ok", List.of("x".repeat(1024)), Optional.of("y".repeat(32))), "a book inside the native limits was refused");
        check(bookKicks(helper, "fnet-book-page", List.of("x".repeat(1025)), Optional.empty()), "a 1025-character page was accepted (native limit 1024)");
        check(bookKicks(helper, "fnet-book-title", List.of("x"), Optional.of("y".repeat(33))), "a 33-character title was accepted (native limit 32)");
        List<String> pages = new ArrayList<>();
        for (int i = 0; i < 101; i++) {
            pages.add("p");
        }
        check(bookKicks(helper, "fnet-book-pages", pages, Optional.empty()), "101 pages were accepted (native limit 100)");
        check(!withSwitch(ParityConfig.NATIVE_BOOK_PACKET_LIMITS, false, () -> bookKicks(helper, "fnet-book-off", List.of("x".repeat(1025)), Optional.empty())),
            "switch off: the native limit still applies");
        helper.succeed();
    }

    private static boolean bookKicks(GameTestHelper helper, String name, List<String> pages, Optional<String> title) {
        TestPlayer test = FnetTestUtil.player(helper, name, new Vec3(1.5, 1.0, 1.5));
        try {
            test.player().connection.handleEditBook(new ServerboundEditBookPacket(0, pages, title));
            return test.disconnected(test.drain());
        } finally {
            test.remove();
        }
    }

    // ---- FIN-SERVER-20 / FIN-CLIENTUI-12 ----

    @GameTest(template = T)
    public static void fnet_code_of_conduct_property_and_files(GameTestHelper helper) throws Exception {
        Properties props = new Properties();
        check(!((CodeOfConduct.Properties) (Object) new DedicatedServerProperties(props)).vbp$codeOfConduct(), "enable-code-of-conduct does not default to false");
        props.setProperty("enable-code-of-conduct", "true");
        check(((CodeOfConduct.Properties) (Object) new DedicatedServerProperties(props)).vbp$codeOfConduct(), "enable-code-of-conduct=true is not read");
        check(!withSwitch(ParityConfig.NATIVE_CODE_OF_CONDUCT, false,
            () -> ((CodeOfConduct.Properties) (Object) new DedicatedServerProperties(props)).vbp$codeOfConduct()), "switch off: the property is still read");
        Path dir = Files.createTempDirectory("vbp-coc");
        Path en = dir.resolve("en_us.txt");
        Path pt = dir.resolve("PT_BR.txt");
        Path other = dir.resolve("notes.md");
        try {
            Files.writeString(en, "\u00a7cBe nice\nline two", StandardCharsets.UTF_8);
            Files.writeString(pt, "Seja gentil", StandardCharsets.UTF_8);
            Files.writeString(other, "ignored", StandardCharsets.UTF_8);
            Map<String, String> texts = CodeOfConduct.read(dir);
            check(texts.size() == 2 && texts.get("en_us").equals("Be nice\nline two") && texts.get("pt_br").equals("Seja gentil"),
                "Code of Conduct files read as " + texts);
            check(CodeOfConduct.pick(texts, "pt_BR").equals("Seja gentil") && CodeOfConduct.pick(texts, "de_de").equals("Be nice\nline two"),
                "the text is not picked by language, then en_us");
            boolean missing = false;
            try {
                CodeOfConduct.read(dir.resolve("absent"));
            } catch (IllegalArgumentException e) {
                missing = true;
            }
            check(missing, "a missing Code of Conduct folder did not stop the start-up");
        } finally {
            Files.deleteIfExists(en);
            Files.deleteIfExists(pt);
            Files.deleteIfExists(other);
            Files.deleteIfExists(dir);
        }
        helper.succeed();
    }

    // ---- FIN-SERVER-23 ----

    @GameTest(template = T)
    public static void fnet_dialog_menus_sent(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        DialogMenus.Payload on = DialogMenus.compute(server);
        check(on.serverLinks().isPresent(), "the server-links dialog is not sent");
        check(on.pauseAddition().isEmpty() && on.quickActions().isEmpty(), "empty native tags still produced a menu: " + on);
        DialogMenus.Payload off = withSwitch(ParityConfig.NATIVE_DIALOGS, false, () -> DialogMenus.compute(server));
        check(off.serverLinks().isEmpty(), "switch off: dialogs are still sent");
        helper.succeed();
    }

    // ---- FIN-SERVER-34 / FIN-CLIENTUI-03 ----

    @GameTest(template = T)
    public static void fnet_tab_hat_flag(GameTestHelper helper) {
        TestPlayer test = FnetTestUtil.player(helper, "fnet-hat", new Vec3(1.5, 1.0, 1.5));
        UUID other = UUID.randomUUID();
        try {
            ServerPlayer player = test.player();
            check(TabHats.payload(player).player().equals(player.getUUID()), "the hat payload names another player");
            TabHats.receive(new TabHats.Payload(other, true));
            check(TabHats.shown(other, false), "a hat flag from the server was not used for an unloaded player");
            check(!withSwitch(ParityConfig.NATIVE_TAB_HAT, false, () -> TabHats.shown(other, false)), "switch off: the server's hat flag is still used");
        } finally {
            TabHats.clearClient();
            test.remove();
        }
        helper.succeed();
    }
}
