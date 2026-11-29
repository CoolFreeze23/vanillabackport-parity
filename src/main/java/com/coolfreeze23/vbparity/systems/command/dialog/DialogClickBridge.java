package com.coolfreeze23.vbparity.systems.command.dialog;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.text.NativeClickHooks;
import net.minecraft.core.Holder;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Connects the text components' {@code show_dialog} and {@code custom} click actions to the dialog system, as native
 * {@code ClickEvent.ShowDialog} (resolved against the dialog registry) and {@code ServerboundCustomClickActionPacket}.
 * The dialog registry is not synced, so a client click on a dialog id asks the server to open it; an inline dialog is
 * shown by the client itself, as native.
 */
@EventBusSubscriber(modid = VBParity.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class DialogClickBridge {
    private DialogClickBridge() {
    }

    @SubscribeEvent
    static void onCommonSetup(FMLCommonSetupEvent event) {
        NativeClickHooks.setServerDialogOpener(DialogClickBridge::open);
        NativeClickHooks.setCustomClickHandler((server, id, payload) ->
            VBParity.LOG.debug("Received custom click action {} with payload {}", id, payload.orElse(null)));
    }

    @SubscribeEvent
    static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional()
            .playToServer(OpenDialogRequest.TYPE, OpenDialogRequest.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player) {
                    open(player, payload.dialog());
                }
            }));
    }

    /** Resolves a dialog id or inline dialog against the server's registries and shows it. */
    public static boolean open(ServerPlayer player, Tag dialog) {
        if (!ParityConfig.NATIVE_DIALOGS.get()) {
            return false;
        }
        RegistryOps<Tag> ops = RegistryOps.create(NbtOps.INSTANCE, player.server.registryAccess());
        Holder<Dialog> holder = Dialog.CODEC.parse(ops, dialog)
            .resultOrPartial(error -> VBParity.LOG.warn("Failed to resolve dialog {}: {}", dialog, error)).orElse(null);
        return holder != null && DialogNetwork.openDialog(player, holder);
    }

    /** Client to server: open a dialog named by a clicked {@code show_dialog} event. */
    public record OpenDialogRequest(Tag dialog) implements CustomPacketPayload {
        public static final Type<OpenDialogRequest> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(VBParity.MOD_ID, "open_dialog_click"));
        public static final StreamCodec<RegistryFriendlyByteBuf, OpenDialogRequest> STREAM_CODEC =
            ByteBufCodecs.TRUSTED_TAG.<RegistryFriendlyByteBuf>cast().map(OpenDialogRequest::new, OpenDialogRequest::dialog);

        @Override
        public Type<OpenDialogRequest> type() {
            return TYPE;
        }
    }
}
