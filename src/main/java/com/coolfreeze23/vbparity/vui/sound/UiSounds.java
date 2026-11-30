package com.coolfreeze23.vbparity.vui.sound;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vclient.Switch;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Native 26.2 SoundSource.UI. The constant itself is appended to the 1.21.1 enum by the add-on's coremod
 * ({@code coremods/vbparity_ui_sound_source.js}; NeoForge 21.1's SoundSource isn't an extensible enum), so it exists
 * on both sides, has the next ordinal and the name "ui": options.txt key {@code soundCategory_ui}, a slider in Music &
 * Sounds, {@code /playsound ... ui}. Switch native_ui_sounds: interface sounds (SimpleSoundInstance.forUI) use it,
 * they keep playing while paused, and the sliders play native's previews while no world is loaded.
 * <p>
 * A vanilla client has no constant for that ordinal, so a server sends UI sounds to clients without the
 * {@code vbparity:ui_sounds} channel as MASTER (ServerSoundPacketUiMixin).
 */
@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.MOD)
public final class UiSounds {
    private UiSounds() {
    }

    /** SoundSource.UI, or null if the coremod did not run. */
    public static final SoundSource UI = lookup();

    private static SoundSource lookup() {
        for (SoundSource source : SoundSource.values()) {
            if (source.name().equals("UI")) {
                return source;
            }
        }
        return null;
    }

    public static boolean on() {
        return UI != null && Switch.on(ParityConfig.NATIVE_UI_SOUNDS);
    }

    /** Never sent; its presence tells the server that the client knows SoundSource.UI. */
    public record Marker() implements CustomPacketPayload {
        public static final Type<Marker> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("vbparity", "ui_sounds"));
        public static final StreamCodec<FriendlyByteBuf, Marker> STREAM_CODEC = StreamCodec.unit(new Marker());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /**
     * The packet as a receiver gets it: UI-category sound and stop-sound packets go to a client that doesn't know the
     * category as MASTER.
     */
    public static net.minecraft.network.protocol.Packet<?> forReceiver(net.minecraft.network.protocol.Packet<?> packet,
                                                                       java.util.function.BooleanSupplier knowsUi) {
        if (UI == null) {
            return packet;
        }
        if (packet instanceof net.minecraft.network.protocol.game.ClientboundSoundPacket sound && sound.getSource() == UI && !knowsUi.getAsBoolean()) {
            return new net.minecraft.network.protocol.game.ClientboundSoundPacket(sound.getSound(), SoundSource.MASTER, sound.getX(), sound.getY(),
                sound.getZ(), sound.getVolume(), sound.getPitch(), sound.getSeed());
        }
        if (packet instanceof net.minecraft.network.protocol.game.ClientboundStopSoundPacket stop && stop.getSource() == UI && !knowsUi.getAsBoolean()) {
            return new net.minecraft.network.protocol.game.ClientboundStopSoundPacket(stop.getName(), SoundSource.MASTER);
        }
        return packet;
    }

    @SubscribeEvent
    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        if (UI != null) {
            event.registrar("1").optional().playToClient(Marker.TYPE, Marker.STREAM_CODEC, (payload, context) -> {
            });
        }
    }
}
