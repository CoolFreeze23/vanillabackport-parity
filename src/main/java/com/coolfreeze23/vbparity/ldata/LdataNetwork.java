package com.coolfreeze23.vbparity.ldata;

import com.coolfreeze23.vbparity.VBParity;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Optional payloads of the leftover data-code fixes; each only flows when both sides have this mod. */
public final class LdataNetwork {
    private LdataNetwork() {
    }

    @EventBusSubscriber(modid = VBParity.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
    public static final class ModEvents {
        private ModEvents() {
        }

        @SubscribeEvent
        public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
            var registrar = event.registrar("1").optional();
            registrar.playToServer(NativeInput.Payload.TYPE, NativeInput.Payload.STREAM_CODEC, (payload, context) -> {
                if (context.player() instanceof ServerPlayer player) {
                    NativeInput.receive(player, payload.keys());
                }
            });
            // client handlers run on the client's main thread in packet order (the registrar's default), so a quiet update
            // is applied exactly where the native packet would be
            registrar.playToClient(QuietAdvancements.Payload.TYPE, QuietAdvancements.Payload.STREAM_CODEC,
                (payload, context) -> com.coolfreeze23.vbparity.ldata.client.LdataClient.applyQuietly(payload));
            registrar.playToClient(RecipeNotifications.Payload.TYPE, RecipeNotifications.Payload.STREAM_CODEC,
                (payload, context) -> RecipeNotifications.receive(payload));
        }
    }

    @EventBusSubscriber(modid = VBParity.MOD_ID)
    public static final class GameEvents {
        private GameEvents() {
        }

        /** On join and after every reload, as the recipes themselves are synced. */
        @SubscribeEvent
        public static void onDatapackSync(OnDatapackSyncEvent event) {
            event.getRelevantPlayers().forEach(RecipeNotifications::send);
        }
    }
}
