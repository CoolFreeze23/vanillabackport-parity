package com.coolfreeze23.vbparity.ldata.client;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.ldata.NativeInput;
import com.coolfreeze23.vbparity.ldata.QuietAdvancements;
import com.coolfreeze23.vbparity.ldata.RecipeNotifications;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Client side of the leftover data-code payloads. */
@EventBusSubscriber(modid = VBParity.MOD_ID, value = Dist.CLIENT)
public final class LdataClient {
    private static LocalPlayer lastPlayer;
    private static NativeInput.Keys lastSentInput = NativeInput.Keys.EMPTY;

    private LdataClient() {
    }

    /**
     * DATA-A07: native {@code LocalPlayer.tick} sends {@code ServerboundPlayerInputPacket} whenever the key presses
     * ({@code KeyboardInput}: up, down, left, right, jump, shift and sprint keys) differ from the last packet. A new
     * local player starts from an empty last input (native does so after death; after a dimension change it carries the
     * old one, which the server still has, so a repeated packet changes nothing).
     */
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        ClientPacketListener connection = minecraft.getConnection();
        if (player == null || connection == null || minecraft.level == null || minecraft.isPaused()) {
            return;
        }
        if (player != lastPlayer) {
            lastPlayer = player;
            lastSentInput = NativeInput.Keys.EMPTY;
        }
        if (!connection.hasChannel(NativeInput.Payload.TYPE)) {
            return;
        }
        Options options = minecraft.options;
        NativeInput.Keys keys = new NativeInput.Keys(player.input.up, player.input.down, player.input.left, player.input.right,
            player.input.jumping, player.input.shiftKeyDown, options.keySprint.isDown());
        if (!keys.equals(lastSentInput)) {
            connection.send(new NativeInput.Payload(keys));
            lastSentInput = keys;
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        lastPlayer = null;
        lastSentInput = NativeInput.Keys.EMPTY;
        RecipeNotifications.clearClient();
    }

    /** DATA-A02: applies a quiet update as the normal update packet, with toasts off. */
    public static void applyQuietly(QuietAdvancements.Payload payload) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null) {
            return;
        }
        QuietAdvancements.applyingQuietly = true;
        try {
            connection.handleUpdateAdvancementsPacket(payload.packet());
        } finally {
            QuietAdvancements.applyingQuietly = false;
        }
    }
}
