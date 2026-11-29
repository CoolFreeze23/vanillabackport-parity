package com.coolfreeze23.vbparity.systems.command.dialog;

import com.coolfreeze23.vbparity.VBParity;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Lifecycle;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;

/**
 * The dialog registry and the native {@code ClientboundShowDialogPacket} / {@code ClientboundClearDialogPacket} /
 * {@code ServerboundCustomClickActionPacket} as optional payloads. The registry is not synced (so clients without this
 * add-on can still join); a shown dialog travels fully inlined (references and tags resolved on the server).
 */
@EventBusSubscriber(modid = VBParity.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class DialogNetwork {
    private DialogNetwork() {
    }

    @SubscribeEvent
    static void onNewDatapackRegistries(DataPackRegistryEvent.NewRegistry event) {
        event.dataPackRegistry(Dialog.REGISTRY, Dialog.DIRECT_CODEC);
    }

    @SubscribeEvent
    static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional()
            .playToClient(ShowDialog.TYPE, ShowDialog.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> {
                if (FMLEnvironment.dist.isClient()) {
                    com.coolfreeze23.vbparity.systems.command.client.ClientDialogs.show(payload.dialog());
                }
            }))
            .playToClient(ClearDialog.TYPE, ClearDialog.STREAM_CODEC, (payload, context) -> context.enqueueWork(() -> {
                if (FMLEnvironment.dist.isClient()) {
                    com.coolfreeze23.vbparity.systems.command.client.ClientDialogs.clear();
                }
            }))
            .playToServer(CustomClickAction.TYPE, CustomClickAction.STREAM_CODEC, (payload, context) -> context.enqueueWork(() ->
                // Native MinecraftServer.handleCustomClickAction (only logs it unless a handler is installed).
                com.coolfreeze23.vbparity.systems.text.NativeClickHooks.customClick(context.player().getServer(), payload.id(), payload.payload())));
    }

    /** Native {@code ServerPlayer.openDialog}. Returns false when the client cannot show dialogs (no add-on). */
    public static boolean openDialog(ServerPlayer player, Holder<Dialog> dialog) {
        if (player.connection == null || !player.connection.hasChannel(ShowDialog.TYPE)) {
            return false;
        }
        Optional<Tag> encoded = encode(dialog.value(), player.server.registryAccess());
        encoded.ifPresent(tag -> PacketDistributor.sendToPlayer(player, new ShowDialog(tag)));
        return encoded.isPresent();
    }

    public static void clearDialog(ServerPlayer player) {
        if (player.connection != null && player.connection.hasChannel(ClearDialog.TYPE)) {
            PacketDistributor.sendToPlayer(player, ClearDialog.INSTANCE);
        }
    }

    /** Encodes a dialog with every dialog reference and tag inlined. */
    public static Optional<Tag> encode(Dialog dialog, HolderLookup.Provider registries) {
        RegistryOps<Tag> ops = RegistryOps.create(NbtOps.INSTANCE, new RegistryOps.RegistryInfoLookup() {
            @Override
            public <T> Optional<RegistryOps.RegistryInfo<T>> lookup(ResourceKey<? extends Registry<? extends T>> key) {
                if (key.equals(Dialog.REGISTRY)) {
                    return Optional.empty();
                }
                return registries.lookup(key).map(l -> RegistryOps.RegistryInfo.fromRegistryLookup((HolderLookup.RegistryLookup<T>) l));
            }
        });
        DataResult<Tag> result = Dialog.DIRECT_CODEC.encodeStart(ops, dialog);
        return result.resultOrPartial(error -> VBParity.LOG.warn("Failed to send dialog: {}", error));
    }

    /** Decodes an inlined dialog; dialog references cannot be resolved (there are none after {@link #encode}). */
    public static DataResult<Dialog> decode(Tag tag, HolderLookup.Provider registries) {
        HolderOwner<Dialog> owner = new HolderOwner<>() {
        };
        HolderGetter<Dialog> empty = new HolderGetter<>() {
            @Override
            public Optional<Holder.Reference<Dialog>> get(ResourceKey<Dialog> key) {
                return Optional.empty();
            }

            @Override
            public Optional<HolderSet.Named<Dialog>> get(TagKey<Dialog> key) {
                return Optional.empty();
            }
        };
        RegistryOps<Tag> ops = RegistryOps.create(NbtOps.INSTANCE, new RegistryOps.RegistryInfoLookup() {
            @Override
            @SuppressWarnings("unchecked")
            public <T> Optional<RegistryOps.RegistryInfo<T>> lookup(ResourceKey<? extends Registry<? extends T>> key) {
                if (key.equals(Dialog.REGISTRY)) {
                    return Optional.of((RegistryOps.RegistryInfo<T>) (Object) new RegistryOps.RegistryInfo<>(owner, empty, Lifecycle.stable()));
                }
                return registries.lookup(key).map(l -> RegistryOps.RegistryInfo.fromRegistryLookup((HolderLookup.RegistryLookup<T>) l));
            }
        });
        return Dialog.DIRECT_CODEC.parse(ops, tag);
    }

    public record ShowDialog(Tag dialog) implements CustomPacketPayload {
        public static final Type<ShowDialog> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(VBParity.MOD_ID, "show_dialog"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ShowDialog> STREAM_CODEC =
            ByteBufCodecs.TRUSTED_TAG.<RegistryFriendlyByteBuf>cast().map(ShowDialog::new, ShowDialog::dialog);

        @Override
        public Type<ShowDialog> type() {
            return TYPE;
        }
    }

    public record ClearDialog() implements CustomPacketPayload {
        public static final ClearDialog INSTANCE = new ClearDialog();
        public static final Type<ClearDialog> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(VBParity.MOD_ID, "clear_dialog"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ClearDialog> STREAM_CODEC = StreamCodec.unit(INSTANCE);

        @Override
        public Type<ClearDialog> type() {
            return TYPE;
        }
    }

    public record CustomClickAction(ResourceLocation id, Optional<Tag> payload) implements CustomPacketPayload {
        public static final Type<CustomClickAction> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(VBParity.MOD_ID, "custom_click_action"));
        public static final StreamCodec<RegistryFriendlyByteBuf, CustomClickAction> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, CustomClickAction::id,
            ByteBufCodecs.optional(ByteBufCodecs.TRUSTED_TAG), CustomClickAction::payload,
            CustomClickAction::new);

        @Override
        public Type<CustomClickAction> type() {
            return TYPE;
        }
    }

}
