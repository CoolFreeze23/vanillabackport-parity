package com.coolfreeze23.vbparity.fnet;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.command.dialog.Dialog;
import com.coolfreeze23.vbparity.systems.command.dialog.DialogNetwork;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.nbt.Tag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * FIN-SERVER-23: native {@code PauseScreen.getCustomAdditions} and {@code Minecraft.getQuickActionsDialog}. The dialog
 * registry is not synced in this game, so the server resolves the two tags the native way and sends the chosen dialogs,
 * inlined, in {@code vbparity:dialog_menus} on join and after every reload:
 * <ul>
 *   <li>pause menu: one {@code #minecraft:pause_screen_additions} entry → that dialog; several →
 *   {@code minecraft:custom_options}; none → nothing (the client then uses {@code minecraft:server_links}, sent too, when
 *   the server has links);</li>
 *   <li>Quick Actions key: one {@code #minecraft:quick_actions} entry → that dialog; several → {@code minecraft:quick_actions};
 *   none → nothing.</li>
 * </ul>
 */
public final class DialogMenus {
    private static volatile Payload clientMenus;

    private DialogMenus() {
    }

    public record Payload(Optional<Tag> pauseAddition, Optional<Tag> serverLinks, Optional<Tag> quickActions) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Payload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(VBParity.MOD_ID, "dialog_menus"));
        public static final StreamCodec<ByteBuf, Payload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.optional(ByteBufCodecs.TRUSTED_TAG), Payload::pauseAddition,
            ByteBufCodecs.optional(ByteBufCodecs.TRUSTED_TAG), Payload::serverLinks,
            ByteBufCodecs.optional(ByteBufCodecs.TRUSTED_TAG), Payload::quickActions,
            Payload::new);
        public static final Payload EMPTY = new Payload(Optional.empty(), Optional.empty(), Optional.empty());

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static boolean on() {
        return ParityConfig.on(ParityConfig.NATIVE_DIALOGS);
    }

    /** The native choice from a tag: one entry → it, several → the fallback list dialog, none → nothing. */
    public static Optional<Holder<Dialog>> choose(Registry<Dialog> registry, Optional<? extends HolderSet<Dialog>> tag,
                                                  net.minecraft.resources.ResourceKey<Dialog> several) {
        if (tag.isEmpty() || tag.get().size() == 0) {
            return Optional.empty();
        }
        if (tag.get().size() == 1) {
            return Optional.of(tag.get().get(0));
        }
        return registry.getHolder(several).map(holder -> holder);
    }

    public static Payload compute(MinecraftServer server) {
        if (!on()) {
            return Payload.EMPTY;
        }
        Optional<Registry<Dialog>> maybe = server.registryAccess().registry(Dialog.REGISTRY);
        if (maybe.isEmpty()) {
            return Payload.EMPTY;
        }
        Registry<Dialog> registry = maybe.get();
        Optional<Holder<Dialog>> pause = choose(registry, registry.getTag(Dialog.PAUSE_SCREEN_ADDITIONS), Dialog.CUSTOM_OPTIONS);
        Optional<Holder<Dialog>> links = registry.getHolder(Dialog.SERVER_LINKS).map(holder -> holder);
        Optional<Holder<Dialog>> quick = choose(registry, registry.getTag(Dialog.QUICK_ACTIONS), Dialog.QUICK_ACTIONS_DIALOG);
        return new Payload(encode(pause, server), encode(links, server), encode(quick, server));
    }

    private static Optional<Tag> encode(Optional<Holder<Dialog>> dialog, MinecraftServer server) {
        return dialog.flatMap(holder -> DialogNetwork.encode(holder.value(), server.registryAccess()));
    }

    public static void send(ServerPlayer player) {
        if (player.connection != null && player.connection.hasChannel(Payload.TYPE)) {
            player.connection.send(compute(player.server));
        }
    }

    // ---- client ----

    public static void receive(Payload payload) {
        clientMenus = payload;
    }

    public static void clearClient() {
        clientMenus = null;
    }

    /** Client: the last menus the server sent, or null when it sent none (no add-on on the server, or switch off there). */
    public static Payload clientMenus() {
        return on() ? clientMenus : null;
    }
}
