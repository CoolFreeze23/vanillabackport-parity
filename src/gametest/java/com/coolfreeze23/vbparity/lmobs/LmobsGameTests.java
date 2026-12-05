package com.coolfreeze23.vbparity.lmobs;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.core.NativeAttributes;
import com.coolfreeze23.vbparity.systems.core.TemptRange;
import com.coolfreeze23.vbparity.systems.time.TimeRegistries;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.SharedConstants;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerPlayerConnection;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Leftover mob, systems and engine items (lmobs track). */
@GameTestHolder(VBParity.MOD_ID)
@PrefixGameTestTemplate(false)
public class LmobsGameTests {
    private static final String T = "vblocks_box";
    /** Keeps a far chunk loaded at FULL status (level 33): entities there are tracked but not ticked. */
    private static final TicketType<ChunkPos> FULL_ONLY = TicketType.create("vbparity_lmobs_full", Comparator.comparingLong(ChunkPos::toLong), 400);

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static <T> T withSwitch(ModConfigSpec.BooleanValue sw, boolean value, java.util.function.Supplier<T> body) {
        boolean old = sw.get();
        sw.set(value);
        try {
            return body.get();
        } finally {
            sw.set(old);
        }
    }

    // ------------------------------------------------------------------ SYS-19: modded animals and tempt_range

    @GameTest(template = T)
    public static void lmobs_modded_animal_tempt_range(GameTestHelper helper) {
        Holder<Attribute> tempt = NativeAttributes.temptRange();
        check(tempt != null, "test setup: tempt_range is not registered");
        EntityType<Cow> type = LmobsTestEntities.moddedAnimal;
        check(!net.minecraft.world.entity.ai.attributes.DefaultAttributes.getSupplier(type).hasAttribute(tempt),
            "test setup: the test animal's own attributes already have tempt_range");
        Cow animal = helper.spawnWithNoFreeWill(type, new Vec3(4.5, 1.0, 4.5));
        AttributeInstance instance = animal.getAttribute(tempt);
        check(instance != null, "an animal from another mod has no tempt_range (native: Animal.createAnimalAttributes gives 10)");
        check(instance.getBaseValue() == 10.0, "modded animal tempt_range base " + instance.getBaseValue() + ", native 10");
        check(TemptRange.of(animal, -1.0) == 10.0, "the tempt goals read " + TemptRange.of(animal, -1.0) + " for the modded animal");
        instance.setBaseValue(3.0);
        check(TemptRange.of(animal, -1.0) == 3.0, "the tempt goals do not follow the modded animal's tempt_range");
        Cow off = withSwitch(ParityConfig.NATIVE_ATTRIBUTES, false, () -> type.create(helper.getLevel()));
        check(off.getAttribute(tempt) == null, "switch off: the modded animal still got tempt_range");
        Cow vanilla = EntityType.COW.create(helper.getLevel());
        check(vanilla.getAttribute(tempt) != null && vanilla.getAttribute(tempt).getBaseValue() == 10.0, "a vanilla cow lost its tempt_range");
        helper.succeed();
    }

    // ------------------------------------------------------------------ SYS-22: a time marker defined twice

    private static String timeline(String marker) {
        return "{\"clock\": \"minecraft:overworld\", \"time_markers\": {\"" + marker + "\": 10}}";
    }

    private static Registry<?> loadTimelines(MinecraftServer server, String markerA, String markerB) {
        MapResourceManager files = new MapResourceManager(server.getResourceManager().listPacks().findFirst().orElseThrow())
            .add(ResourceLocation.fromNamespaceAndPath(VBParity.MOD_ID, "timeline/lmobs_a.json"), timeline(markerA))
            .add(ResourceLocation.fromNamespaceAndPath(VBParity.MOD_ID, "timeline/lmobs_b.json"), timeline(markerB));
        RegistryDataLoader.RegistryData<TimeRegistries.TimelineDef> data =
            new RegistryDataLoader.RegistryData<>(TimeRegistries.TIMELINE, TimeRegistries.TimelineDef.DIRECT_CODEC, false);
        return RegistryDataLoader.load(files, server.registryAccess(), List.of(data)).registryOrThrow(TimeRegistries.TIMELINE);
    }

    private static boolean refused(MinecraftServer server, String markerA, String markerB) {
        try {
            loadTimelines(server, markerA, markerB);
            return false;
        } catch (IllegalStateException e) {
            return true;
        }
    }

    @GameTest(template = T)
    public static void lmobs_duplicate_time_markers_refused(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        Registry<?> distinct = loadTimelines(server, "vbparity:lmobs_first", "vbparity:lmobs_second");
        check(distinct.size() == 2, "test setup: two timelines with their own markers loaded " + distinct.size());
        check(refused(server, "vbparity:lmobs_same", "vbparity:lmobs_same"),
            "two timelines of one clock defining the same time marker loaded (native: a loading error, the pack is refused)");
        boolean offRefused = withSwitch(ParityConfig.NATIVE_TIME, false, () -> refused(server, "vbparity:lmobs_same", "vbparity:lmobs_same"));
        check(!offRefused, "switch off: the duplicate marker is still refused");
        helper.succeed();
    }

    // ------------------------------------------------------------------ ENG-A08: impulse sync outside entity ticking

    /** Records what the server sends to one watcher; its player is a placed mock player (used only on removal). */
    private static final class Watcher implements ServerPlayerConnection {
        final ServerPlayer player;
        final List<Packet<?>> sent = new ArrayList<>();

        Watcher(ServerPlayer player) {
            this.player = player;
        }

        @Override
        public ServerPlayer getPlayer() {
            return this.player;
        }

        @Override
        public void send(Packet<?> packet) {
            if (packet instanceof ClientboundBundlePacket bundle) {
                bundle.subPackets().forEach(this.sent::add);
            } else {
                this.sent.add(packet);
            }
        }

        boolean sawMotion(int entityId) {
            return this.sent.stream().anyMatch(p -> p instanceof ClientboundSetEntityMotionPacket m && m.getId() == entityId);
        }
    }

    private static ServerPlayer placePlayer(GameTestHelper helper, UUID id, String name) {
        MinecraftServer server = helper.getLevel().getServer();
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(id, name), false);
        ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        return player;
    }

    @SuppressWarnings("unchecked")
    private static Set<ServerPlayerConnection> seenBy(ServerLevel level, int entityId) {
        try {
            Field map = ChunkMap.class.getDeclaredField("entityMap");
            map.setAccessible(true);
            Object tracked = ((it.unimi.dsi.fastutil.ints.Int2ObjectMap<?>) map.get(level.getChunkSource().chunkMap)).get(entityId);
            if (tracked == null) {
                return null;
            }
            Field seen = tracked.getClass().getDeclaredField("seenBy");
            seen.setAccessible(true);
            return (Set<ServerPlayerConnection>) seen.get(tracked);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @GameTest(template = T, batch = "lmobs_players", timeoutTicks = 100)
    public static void lmobs_impulse_sync_outside_entity_ticking(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        ChunkPos chunk = new ChunkPos(origin.offset(3000, 0, 0));
        level.getChunkSource().addRegionTicket(FULL_ONLY, chunk, 0, chunk);
        level.getChunk(chunk.x, chunk.z);
        ServerPlayer player = placePlayer(helper, UUID.randomUUID(), "lmobs-watcher");
        Watcher watcher = new Watcher(player);
        BlockPos at = chunk.getMiddleBlockPosition(origin.getY() + 40);
        ArmorStand stand = new ArmorStand(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        stand.setNoGravity(true);
        level.addFreshEntity(stand);
        Set<ServerPlayerConnection> seen = seenBy(level, stand.getId());
        Runnable cleanup = () -> {
            Set<ServerPlayerConnection> s = seenBy(level, stand.getId());
            if (s != null) {
                s.remove(watcher);
            }
            stand.discard();
            level.getChunkSource().removeRegionTicket(FULL_ONLY, chunk, 0, chunk);
            player.getServer().getPlayerList().remove(player);
        };
        try {
            check(seen != null, "test setup: the stand in the loaded far chunk is not tracked");
            check(!level.isPositionEntityTicking(at), "test setup: the far chunk is entity-ticking");
            seen.add(watcher);
            stand.setDeltaMovement(0.2, 0.0, 0.0);
            stand.hasImpulse = true;
        } catch (RuntimeException e) {
            cleanup.run();
            throw e;
        }
        helper.runAfterDelay(2, () -> {
            try {
                // The first sendChanges of a new ServerEntity sends no motion (tickCount 0) but clears the impulse.
                check(!stand.hasImpulse, "an entity outside entity-ticking range kept its impulse: its changes were never sent (native: needsSync sends them)");
                stand.setDeltaMovement(0.35, 0.1, 0.0);
                stand.hasImpulse = true;
            } catch (RuntimeException e) {
                cleanup.run();
                throw e;
            }
            helper.runAfterDelay(2, () -> {
                try {
                    check(watcher.sawMotion(stand.getId()), "no motion packet was sent for a pushed entity outside entity-ticking range");
                } finally {
                    cleanup.run();
                }
                helper.succeed();
            });
        });
    }

    // ------------------------------------------------------------------ ENG-B05: exposure taken once, before the hurt

    @GameTest(template = T, timeoutTicks = 60)
    public static void lmobs_explosion_exposure_before_hurt_teleport(GameTestHelper helper) {
        // A sealed obsidian column at x 12, z 8 (floor y 1, inside y 2 to 4, roof y 5), far outside the explosion radius.
        for (int x = 11; x <= 13; x++) {
            for (int z = 7; z <= 9; z++) {
                for (int y = 1; y <= 5; y++) {
                    boolean inside = x == 12 && z == 8 && y >= 2 && y <= 4;
                    helper.setBlock(new BlockPos(x, y, z), inside ? Blocks.AIR : Blocks.OBSIDIAN);
                }
            }
        }
        BlockPos column = helper.absolutePos(new BlockPos(12, 2, 8));
        EnderMan enderman = helper.spawnWithNoFreeWill(EntityType.ENDERMAN, new Vec3(4.5, 1.0, 8.5));
        enderman.setNoGravity(true);
        enderman.setDeltaMovement(Vec3.ZERO);
        Vec3 center = helper.absoluteVec(new Vec3(2.5, 2.5, 8.5));
        Vec3 inColumn = new Vec3(column.getX() + 0.5, column.getY(), column.getZ() + 0.5);
        HurtTeleport teleport = new HurtTeleport(enderman, inColumn).start();
        Vec3 push;
        try {
            enderman.invulnerableTime = 0;
            helper.getLevel().explode(null, center.x, center.y, center.z, 2.0F, Level.ExplosionInteraction.NONE);
            push = enderman.getDeltaMovement();
        } finally {
            teleport.stop();
        }
        check(teleport.hurt, "test setup: the explosion did not hurt the enderman");
        check(enderman.blockPosition().equals(column), "test setup: the hurt enderman is not in the sealed column but at " + enderman.blockPosition());
        // Seen fully before the hurt (exposure 1): native pushes it away from the blast (about 0.19 here). 1.21.1 measures
        // the exposure again inside the sealed column (0) and gives no push.
        check(push.x > 0.05, "the enderman that teleported out of sight when hurt got knockback x " + push.x
            + " (native: the exposure measured before the hurt pushes it)");
        enderman.discard();
        helper.succeed();
    }

    // ------------------------------------------------------------------ ENG-D01: started_riding on login

    private static ListTag pos(Vec3 v) {
        ListTag list = new ListTag();
        list.add(DoubleTag.valueOf(v.x));
        list.add(DoubleTag.valueOf(v.y));
        list.add(DoubleTag.valueOf(v.z));
        return list;
    }

    private static void deletePlayerFiles(MinecraftServer server, UUID id) {
        try {
            Files.deleteIfExists(server.getWorldPath(LevelResource.PLAYER_DATA_DIR).resolve(id + ".dat"));
            Files.deleteIfExists(server.getWorldPath(LevelResource.PLAYER_DATA_DIR).resolve(id + ".dat_old"));
            Files.deleteIfExists(server.getWorldPath(LevelResource.PLAYER_ADVANCEMENTS_DIR).resolve(id + ".json"));
            Files.deleteIfExists(server.getWorldPath(LevelResource.PLAYER_STATS_DIR).resolve(id + ".json"));
        } catch (IOException e) {
            VBParity.LOG.warn("Could not delete the lmobs test player's files", e);
        }
    }

    @GameTest(template = T, batch = "lmobs_players", timeoutTicks = 40)
    public static void lmobs_login_on_vehicle_no_started_riding(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        AdvancementHolder advancement = server.getAdvancements().get(ResourceLocation.withDefaultNamespace("husbandry/ride_a_boat_with_a_goat"));
        check(advancement != null, "test setup: husbandry/ride_a_boat_with_a_goat is missing");
        UUID id = UUID.randomUUID();
        UUID boatId = UUID.randomUUID();
        Vec3 boatPos = helper.absoluteVec(new Vec3(8.5, 1.0, 8.5));
        CompoundTag goat = new CompoundTag();
        goat.putString("id", "minecraft:goat");
        goat.put("Pos", pos(boatPos));
        goat.putUUID("UUID", UUID.randomUUID());
        goat.putBoolean("NoAI", true);
        ListTag passengers = new ListTag();
        passengers.add(goat);
        CompoundTag boat = new CompoundTag();
        boat.putString("id", "minecraft:boat");
        boat.put("Pos", pos(boatPos));
        boat.putUUID("UUID", boatId);
        boat.put("Passengers", passengers);
        CompoundTag root = new CompoundTag();
        root.put("Entity", boat);
        root.putUUID("Attach", boatId);
        CompoundTag data = new CompoundTag();
        data.putInt("DataVersion", SharedConstants.getCurrentVersion().getDataVersion().getVersion());
        data.put("Pos", pos(boatPos));
        data.putString("Dimension", helper.getLevel().dimension().location().toString());
        data.put("RootVehicle", root);
        Path file = server.getWorldPath(LevelResource.PLAYER_DATA_DIR).resolve(id + ".dat");
        try {
            Files.createDirectories(file.getParent());
            NbtIo.writeCompressed(data, file);
        } catch (IOException e) {
            throw new GameTestAssertException("test setup: could not write the player data: " + e);
        }
        ServerPlayer player = placePlayer(helper, id, "lmobs-rider");
        boolean onLogin;
        boolean riding;
        boolean onRemount;
        try {
            riding = player.getVehicle() != null && player.getVehicle().getPassengers().stream().anyMatch(e -> e.getType() == EntityType.GOAT);
            onLogin = player.getAdvancements().getOrStartProgress(advancement).isDone();
            net.minecraft.world.entity.Entity vehicle = player.getVehicle();
            if (vehicle != null) {
                player.stopRiding();
                player.startRiding(vehicle, true);
            }
            onRemount = player.getAdvancements().getOrStartProgress(advancement).isDone();
        } finally {
            server.getPlayerList().remove(player);
            deletePlayerFiles(server, id);
        }
        check(riding, "test setup: the player did not log in on the boat with the goat");
        check(!onLogin, "logging in on a boat with a goat fired started_riding (native: login remounts silently)");
        check(onRemount, "test setup: mounting the boat by hand did not grant the advancement");
        helper.succeed();
    }
}
