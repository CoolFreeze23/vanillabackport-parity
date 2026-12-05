package com.coolfreeze23.vbparity.fnet.client;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.fnet.DialogMenus;
import com.coolfreeze23.vbparity.fnet.EntityMotionSync;
import com.coolfreeze23.vbparity.fnet.TabHats;
import com.coolfreeze23.vbparity.systems.command.client.ClientDialogs;
import com.coolfreeze23.vbparity.systems.command.dialog.Dialog;
import com.coolfreeze23.vbparity.systems.command.dialog.DialogNetwork;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.Optional;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.Tag;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.jetbrains.annotations.Nullable;

/** Client side of the final network round's payloads. */
@EventBusSubscriber(modid = VBParity.MOD_ID, value = Dist.CLIENT)
public final class FnetClient {
    /** FIN-SERVER-23: native {@code Options.keyQuickActions} ({@code key.quickActions}, G, Miscellaneous). */
    public static final KeyMapping QUICK_ACTIONS = new KeyMapping("key.quickActions", InputConstants.Type.KEYSYM, 71, "key.categories.misc");

    private FnetClient() {
    }

    @EventBusSubscriber(modid = VBParity.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class ModEvents {
        private ModEvents() {
        }

        @SubscribeEvent
        public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
            event.register(QUICK_ACTIONS);
        }
    }

    /** Native {@code Minecraft.handleKeybinds}: the Quick Actions key opens the server's quick-actions dialog. */
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        while (QUICK_ACTIONS.consumeClick()) {
            if (minecraft.player == null || minecraft.getConnection() == null) {
                continue;
            }
            DialogMenus.Payload menus = DialogMenus.clientMenus();
            if (menus != null) {
                Dialog dialog = decode(menus.quickActions());
                if (dialog != null) {
                    ClientDialogs.show(dialog, minecraft.screen);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        TabHats.clearClient();
        DialogMenus.clearClient();
    }

    @Nullable
    public static Dialog decode(Optional<Tag> encoded) {
        Minecraft minecraft = Minecraft.getInstance();
        if (encoded.isEmpty() || minecraft.getConnection() == null) {
            return null;
        }
        return DialogNetwork.decode(encoded.get(), minecraft.getConnection().registryAccess())
            .resultOrPartial(error -> VBParity.LOG.warn("Failed to read menu dialog: {}", error)).orElse(null);
    }

    /**
     * Native {@code PauseScreen.getCustomAdditions}: the pause-menu dialog, or null when the server sent no menus (the
     * caller keeps the 1.21.1 server-links button) . {@code hasServerLinks}: whether the connection has links.
     */
    @Nullable
    public static Optional<Dialog> pauseDialog(boolean hasServerLinks) {
        DialogMenus.Payload menus = DialogMenus.clientMenus();
        if (menus == null) {
            return null;
        }
        if (menus.pauseAddition().isPresent()) {
            return Optional.ofNullable(decode(menus.pauseAddition()));
        }
        return hasServerLinks ? Optional.ofNullable(decode(menus.serverLinks())) : Optional.empty();
    }

    public static void showDialog(Dialog dialog, Screen from) {
        ClientDialogs.show(dialog, from);
    }

    /** FIN-SERVER-35: the full velocity after the clamped vanilla packet. */
    public static void applyMotion(EntityMotionSync.Payload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null) {
            EntityMotionSync.apply(minecraft.level.getEntity(payload.entityId()), payload);
        }
    }
}
