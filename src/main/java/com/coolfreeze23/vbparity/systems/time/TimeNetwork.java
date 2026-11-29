package com.coolfreeze23.vbparity.systems.time;

import com.coolfreeze23.vbparity.VBParity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Network setup for the time slice: the world-border time unit payload (SYS-21). */
@EventBusSubscriber(modid = VBParity.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class TimeNetwork {
    private TimeNetwork() {
    }

    @SubscribeEvent
    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToClient(WorldBorderTicks.ModePayload.TYPE, WorldBorderTicks.ModePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> WorldBorderTicks.setClientTicks(payload.ticks())));
    }

    @EventBusSubscriber(modid = VBParity.MOD_ID, value = Dist.CLIENT)
    public static final class ClientEvents {
        private ClientEvents() {
        }

        @SubscribeEvent
        public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
            WorldBorderTicks.setClientTicks(false);
        }
    }
}
