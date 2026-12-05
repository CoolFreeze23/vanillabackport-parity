package com.coolfreeze23.vbparity.fnet;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.fnet.mixin.ServerConfigurationListenerAccessor;
import java.util.Map;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.event.RegisterConfigurationTasksEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/** Optional payloads of the final network round; each only flows when both sides have this mod. */
public final class FnetNetwork {
    private FnetNetwork() {
    }

    @EventBusSubscriber(modid = VBParity.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
    public static final class ModEvents {
        private ModEvents() {
        }

        @SubscribeEvent
        public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
            var registrar = event.registrar("1").optional();
            registrar.configurationToClient(CodeOfConduct.Payload.TYPE, CodeOfConduct.Payload.STREAM_CODEC, (payload, context) -> {
                if (FMLEnvironment.dist.isClient()) {
                    com.coolfreeze23.vbparity.fnet.client.ClientCodeOfConduct.receive(payload.text(), context);
                }
            });
            registrar.configurationToServer(CodeOfConduct.Accept.TYPE, CodeOfConduct.Accept.STREAM_CODEC,
                (payload, context) -> context.finishCurrentTask(CodeOfConduct.TASK_TYPE));
            registrar.playToClient(TabHats.Payload.TYPE, TabHats.Payload.STREAM_CODEC, (payload, context) -> TabHats.receive(payload));
            registrar.playToClient(EntityMotionSync.Payload.TYPE, EntityMotionSync.Payload.STREAM_CODEC, (payload, context) -> {
                if (FMLEnvironment.dist.isClient()) {
                    com.coolfreeze23.vbparity.fnet.client.FnetClient.applyMotion(payload);
                }
            });
            registrar.playToClient(DialogMenus.Payload.TYPE, DialogMenus.Payload.STREAM_CODEC, (payload, context) -> DialogMenus.receive(payload));
        }

        /** FIN-SERVER-20: native addOptionalTasks adds the Code of Conduct task when the server has texts. */
        @SubscribeEvent
        public static void onRegisterConfigurationTasks(RegisterConfigurationTasksEvent event) {
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (!CodeOfConduct.on() || !(server instanceof CodeOfConduct.Host host)) {
                return;
            }
            Map<String, String> texts = host.vbp$codeOfConducts();
            if (texts.isEmpty() || !event.getListener().hasChannel(CodeOfConduct.Payload.TYPE)
                || !(event.getListener() instanceof ServerConfigurationPacketListenerImpl listener)) {
                return;
            }
            event.register(new CodeOfConduct.Task(() ->
                CodeOfConduct.pick(texts, ((ServerConfigurationListenerAccessor) listener).vbp$clientInformation().language())));
        }
    }

    @EventBusSubscriber(modid = VBParity.MOD_ID)
    public static final class GameEvents {
        private GameEvents() {
        }

        @SubscribeEvent
        public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
            if (event.getEntity() instanceof ServerPlayer player) {
                TabHats.onJoin(player);
            }
        }

        /** On join and after every reload, as the dialog tags change with data packs. */
        @SubscribeEvent
        public static void onDatapackSync(OnDatapackSyncEvent event) {
            event.getRelevantPlayers().forEach(DialogMenus::send);
        }
    }
}
