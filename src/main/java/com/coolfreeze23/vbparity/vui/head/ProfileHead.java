package com.coolfreeze23.vbparity.vui.head;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.component.ResolvableProfile;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Native 26.2 "player sprite" object text (Component.object(new PlayerSprite(profile, true))) for /fetchprofile.
 * 1.21.1's text component types are a fixed set, so the head travels as an ordinary literal "￼" (native's object
 * placeholder) in a font id {@code vbparity:player_head/<key>}, and the profile it shows goes to the client in an
 * optional payload just before. A client with this add-on draws that font as the player's face and hat (native
 * PlayerGlyphProvider: 8x8, advance 8); every other receiver (a vanilla client, the console, a command block) gets
 * native's plain-text fallback "[name head]" instead, the text native itself prints where object text can't render.
 */
@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.MOD)
public final class ProfileHead {
    private ProfileHead() {
    }

    public static final String FONT_PREFIX = "player_head/";
    public static final String PLACEHOLDER = Character.toString('￼');

    /** The profile behind one head font id. */
    public record Payload(String key, ResolvableProfile profile) implements CustomPacketPayload {
        public static final Type<Payload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("vbparity", "player_head"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Payload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, Payload::key,
            ResolvableProfile.STREAM_CODEC, Payload::profile,
            Payload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToClient(Payload.TYPE, Payload.STREAM_CODEC,
            (payload, context) -> context.enqueueWork(() -> ClientHeads.accept(payload)));
    }

    public static boolean on() {
        return ParityConfig.NATIVE_PROFILE_HEAD.get();
    }

    /** Native PlayerSprite.defaultFallback. */
    public static String fallbackText(ResolvableProfile profile) {
        return profile.name().map(name -> "[" + name + " head]").orElse("[unknown player head]");
    }

    /** A stable font key per profile: its UUID, else the hex of its name. */
    public static String key(ResolvableProfile profile, boolean hat) {
        String id = profile.id().map(uuid -> uuid.toString()).orElseGet(() -> "n" + HexFormat.of().formatHex(profile.name().orElse("").getBytes(StandardCharsets.UTF_8)));
        return (hat ? "h/" : "f/") + id;
    }

    /** The head component for the receiver of a command's feedback (native: an object component). */
    public static MutableComponent headFor(CommandSourceStack source, ResolvableProfile profile) {
        if (source.getEntity() instanceof ServerPlayer player && player.connection.hasChannel(Payload.TYPE)) {
            String key = key(profile, true);
            PacketDistributor.sendToPlayer(player, new Payload(key, profile));
            return Component.literal(PLACEHOLDER).withStyle(s -> s.withFont(ResourceLocation.fromNamespaceAndPath("vbparity", FONT_PREFIX + key)));
        }
        return Component.literal(fallbackText(profile));
    }

    /** Native's encoded object component ({player:<profile>}, hat true is the default and not written). */
    public static String encodedObjectComponent(Tag encodedProfile) {
        CompoundTag tag = new CompoundTag();
        tag.put("player", encodedProfile);
        return tag.toString();
    }

    /** Client-side holder; kept here so the common payload registration has no client class references. */
    public static final class ClientHeads {
        private ClientHeads() {
        }

        static java.util.function.Consumer<Payload> handler = payload -> {
        };

        static void accept(Payload payload) {
            handler.accept(payload);
        }

        public static void setHandler(java.util.function.Consumer<Payload> h) {
            handler = h;
        }
    }
}
