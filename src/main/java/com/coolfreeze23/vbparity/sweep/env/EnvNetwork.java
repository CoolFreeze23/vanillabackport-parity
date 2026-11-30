package com.coolfreeze23.vbparity.sweep.env;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.systems.time.ServerClocks;
import com.coolfreeze23.vbparity.systems.time.TimeRegistries;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Syncing the environment data to clients. Native syncs dimension types and biomes with their attributes and the
 * timelines registry; here the registries stay 1.21.1 (so vanilla clients and servers still connect), and the syncable
 * attributes and tracks travel in the optional {@code vbparity:environment} payload. A server with the switch off sends
 * an empty payload, which turns the client hooks off. Datapack clocks (other than the overworld and End clocks, which the
 * client already has) are sent once a second as {@code vbparity:environment_clocks}.
 */
public final class EnvNetwork {
    private EnvNetwork() {
    }

    public record Payload(CompoundTag data) implements CustomPacketPayload {
        public static final Type<Payload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(VBParity.MOD_ID, "environment"));
        public static final StreamCodec<FriendlyByteBuf, Payload> STREAM_CODEC =
                ByteBufCodecs.TRUSTED_COMPOUND_TAG.map(Payload::new, Payload::data).cast();

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Native ClockNetworkState for datapack clocks: total ticks, rate, paused, at the game time they were read. */
    public record ClocksPayload(CompoundTag clocks, long gameTime) implements CustomPacketPayload {
        public static final Type<ClocksPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(VBParity.MOD_ID, "environment_clocks"));
        public static final StreamCodec<FriendlyByteBuf, ClocksPayload> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.TRUSTED_COMPOUND_TAG, ClocksPayload::clocks,
                ByteBufCodecs.VAR_LONG, ClocksPayload::gameTime,
                ClocksPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Client handlers, installed by the client class (no client classes are loaded on a dedicated server). */
    public static volatile java.util.function.Consumer<Payload> clientHandler = p -> {
    };
    public static volatile java.util.function.Consumer<ClocksPayload> clientClocksHandler = p -> {
    };

    public static void send(ServerPlayer player) {
        if (player.connection == null || !player.connection.hasChannel(Payload.TYPE)) {
            return;
        }
        MinecraftServer server = player.server;
        CompoundTag tag = new CompoundTag();
        if (EnvRuntime.enabled()) {
            EnvData data = EnvRuntime.serverData(server);
            if (data != null) {
                tag = data.toNetwork(server.registryAccess());
            }
        }
        PacketDistributor.sendToPlayer(player, new Payload(tag));
        sendClocks(server, player);
    }

    private static Set<ResourceLocation> datapackClocks(MinecraftServer server) {
        Set<ResourceLocation> ids = new HashSet<>();
        EnvData data = EnvRuntime.serverData(server);
        if (data != null) {
            for (ResourceLocation clock : data.timelineClocks.values()) {
                if (!clock.equals(TimeRegistries.OVERWORLD.location()) && !clock.equals(TimeRegistries.THE_END.location())) {
                    ids.add(clock);
                }
            }
        }
        return ids;
    }

    private static void sendClocks(MinecraftServer server, ServerPlayer only) {
        Set<ResourceLocation> ids = datapackClocks(server);
        if (ids.isEmpty()) {
            return;
        }
        CompoundTag clocks = new CompoundTag();
        for (ResourceLocation id : ids) {
            ResourceKey<TimeRegistries.WorldClockDef> key = ResourceKey.create(TimeRegistries.WORLD_CLOCK, id);
            CompoundTag c = new CompoundTag();
            c.putLong("total_ticks", ServerClocks.getTotalTicks(server, key));
            c.putFloat("rate", ServerClocks.getRate(server, key));
            c.putBoolean("paused", ServerClocks.isPaused(server, key) || !server.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DAYLIGHT));
            clocks.put(id.toString(), c);
        }
        ClocksPayload payload = new ClocksPayload(clocks, server.overworld().getGameTime());
        for (ServerPlayer player : only != null ? java.util.List.of(only) : server.getPlayerList().getPlayers()) {
            if (player.connection != null && player.connection.hasChannel(ClocksPayload.TYPE)) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        }
    }

    @EventBusSubscriber(modid = VBParity.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
    public static final class ModEvents {
        private ModEvents() {
        }

        @SubscribeEvent
        public static void registerPayloads(RegisterPayloadHandlersEvent event) {
            event.registrar("1").optional()
                    .playToClient(Payload.TYPE, Payload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> clientHandler.accept(payload)))
                    .playToClient(ClocksPayload.TYPE, ClocksPayload.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> clientClocksHandler.accept(payload)));
        }
    }

    @EventBusSubscriber(modid = VBParity.MOD_ID)
    public static final class GameEvents {
        private GameEvents() {
        }

        @SubscribeEvent
        public static void onTagsUpdated(TagsUpdatedEvent event) {
            if (event.getUpdateCause() == TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD) {
                EnvRuntime.invalidateServerData();
            }
        }

        @SubscribeEvent
        public static void onDatapackSync(OnDatapackSyncEvent event) {
            if (event.getPlayer() == null) {
                EnvRuntime.invalidateServerData();
                event.getRelevantPlayers().forEach(EnvNetwork::send);
            }
        }

        @SubscribeEvent
        public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
            if (event.getEntity() instanceof ServerPlayer player) {
                send(player);
            }
        }

        @SubscribeEvent
        public static void onLevelTick(LevelTickEvent.Pre event) {
            EnvRuntime.invalidateTick(event.getLevel());
        }

        @SubscribeEvent
        public static void onServerTick(ServerTickEvent.Post event) {
            MinecraftServer server = event.getServer();
            if (server.getTickCount() % 20 == 0 && EnvRuntime.enabled()) {
                sendClocks(server, null);
            }
        }
    }
}
