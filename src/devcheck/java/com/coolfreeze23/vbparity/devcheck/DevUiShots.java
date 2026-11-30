package com.coolfreeze23.vbparity.devcheck;

import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.client.gui.screens.options.controls.ControlsScreen;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * UI part of the hidden client check (client-ui branch): after DevCheck's world shots, opens the native option
 * screens, the configurable F3 overlay and its options screen, an inventory with effects and a hovered slot, the
 * /fetchprofile result with the player head, and takes one screenshot of each. Off with -Dvbparity.devcheck.ui=false.
 */
final class DevUiShots {
    private DevUiShots() {
    }

    static final boolean ENABLED = !"false".equals(System.getProperty("vbparity.devcheck.ui"));
    static final int START = 300;
    static final int END = 470;

    /** Called every world tick from DevCheck; returns true when the check may stop. */
    static boolean tick(Minecraft mc, int t) {
        if (!ENABLED) {
            return true;
        }
        int s = t - START;
        switch (s) {
            case 0 -> mc.getSingleplayerServer().execute(() -> {
                ServerPlayer p = mc.getSingleplayerServer().getPlayerList().getPlayers().get(0);
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 6000, 0));
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 6000, 1));
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 6000, 0, true, true));
                p.getInventory().setItem(9, new ItemStack(Items.DIAMOND_SWORD));
            });
            case 5 -> {
                mc.setScreen(new InventoryScreen(mc.player));
            }
            case 8 -> hover(mc, mc.getWindow().getGuiScaledWidth() / 2 - 88 + 8 + 8, mc.getWindow().getGuiScaledHeight() / 2 - 83 + 84 + 8);
            case 14 -> DevCheck.shot(mc);
            case 18 -> mc.setScreen(new VideoSettingsScreen(null, mc, mc.options));
            case 26 -> DevCheck.shot(mc);
            case 27 -> {
                if (mc.screen != null) {
                    for (var child : mc.screen.children()) {
                        if (child instanceof net.minecraft.client.gui.components.OptionsList list) {
                            list.setScrollAmount(285.0);
                        }
                    }
                }
            }
            case 29 -> DevCheck.shot(mc);
            case 30 -> mc.setScreen(new AccessibilityOptionsScreen(null, mc.options));
            case 38 -> DevCheck.shot(mc);
            case 42 -> mc.setScreen(new ControlsScreen(null, mc.options));
            case 50 -> DevCheck.shot(mc);
            case 54 -> {
                mc.setScreen(null);
                mc.getDebugOverlay().toggleOverlay();
                net.minecraft.client.gui.components.toasts.SystemToast.add(mc.getToasts(),
                    net.minecraft.client.gui.components.toasts.SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
                    net.minecraft.network.chat.Component.literal("System toast"),
                    net.minecraft.network.chat.Component.literal("A message long enough to wrap past two hundred pixels, as native wraps it"));
            }
            case 64 -> DevCheck.shot(mc);
            case 68 -> mc.setScreen(new com.coolfreeze23.vbparity.vui.debug.DebugOptionsScreen());
            case 78 -> DevCheck.shot(mc);
            case 82 -> {
                mc.setScreen(null);
                mc.getDebugOverlay().toggleOverlay();
                mc.player.connection.sendCommand("fetchprofile entity @s");
            }
            case 90 -> mc.setScreen(new ChatScreen(""));
            case 100 -> DevCheck.shot(mc);
            case 104 -> {
                mc.setScreen(null);
                mc.player.connection.sendCommand("setblock ~1 ~ ~ minecraft:loom");
            }
            case 110 -> mc.getSingleplayerServer().execute(() -> {
                ServerPlayer p = mc.getSingleplayerServer().getPlayerList().getPlayers().get(0);
                p.getInventory().setItem(10, new ItemStack(Items.WHITE_BANNER));
                p.getInventory().setItem(11, new ItemStack(Items.RED_DYE, 8));
            });
            case 120 -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(mc.player,
                mc.player.connection.enabledFeatures(), true));
            case 130 -> DevCheck.shot(mc);
            case 134 -> {
                Screen screen = mc.screen;
                if (screen != null) {
                    screen.onClose();
                }
            }
            default -> {
            }
        }
        if (s == 1) {
            var level = mc.level;
            DevCheck.LOG.info("ENV PROBE factor={} skyColor={} ambient={} tint={} fogStart={} fogEnd={} dayTime={} legacyFactor={}",
                com.coolfreeze23.vbparity.sweep.env.client.EnvClient.probe(level, com.coolfreeze23.vbparity.sweep.env.EnvAttributes.SKY_LIGHT_FACTOR, 1.0F),
                Integer.toHexString(java.util.Objects.requireNonNullElse(com.coolfreeze23.vbparity.sweep.env.client.EnvClient.probe(level, com.coolfreeze23.vbparity.sweep.env.EnvAttributes.SKY_LIGHT_COLOR, 1.0F), 0)),
                Integer.toHexString(java.util.Objects.requireNonNullElse(com.coolfreeze23.vbparity.sweep.env.client.EnvClient.probe(level, com.coolfreeze23.vbparity.sweep.env.EnvAttributes.AMBIENT_LIGHT_COLOR, 1.0F), 0)),
                Integer.toHexString(java.util.Objects.requireNonNullElse(com.coolfreeze23.vbparity.sweep.env.client.EnvClient.probe(level, com.coolfreeze23.vbparity.sweep.env.EnvAttributes.BLOCK_LIGHT_TINT, 1.0F), 0)),
                com.coolfreeze23.vbparity.sweep.env.client.EnvClient.probe(level, com.coolfreeze23.vbparity.sweep.env.EnvAttributes.FOG_START_DISTANCE, 1.0F),
                com.coolfreeze23.vbparity.sweep.env.client.EnvClient.probe(level, com.coolfreeze23.vbparity.sweep.env.EnvAttributes.FOG_END_DISTANCE, 1.0F),
                level.getDayTime(), com.coolfreeze23.vbparity.vclient.NativeEnvironment.skyLightFactor(level));
            DevCheck.LOG.info("ENV PROBE2 skyLightLevel={} sunAngle={} skyDarken={} fogColor={} rawBrightness={} gamma={}",
                com.coolfreeze23.vbparity.sweep.env.client.EnvClient.probe(level, com.coolfreeze23.vbparity.sweep.env.EnvAttributes.SKY_LIGHT_LEVEL, 1.0F),
                com.coolfreeze23.vbparity.sweep.env.client.EnvClient.probe(level, com.coolfreeze23.vbparity.sweep.env.EnvAttributes.SUN_ANGLE, 1.0F),
                level.getSkyDarken(), Integer.toHexString(java.util.Objects.requireNonNullElse(com.coolfreeze23.vbparity.sweep.env.client.EnvClient.probe(level, com.coolfreeze23.vbparity.sweep.env.EnvAttributes.FOG_COLOR, 1.0F), 0)),
                level.getMaxLocalRawBrightness(mc.player.blockPosition()), mc.options.gamma().get());
        }
        if (s >= 0 && s < 160 && s % 20 == 0) {
            DevCheck.LOG.info("UI SHOTS at {} screen={}", s, mc.screen == null ? "none" : mc.screen.getClass().getName());
        }
        return t >= END;
    }

    /** Puts the (hidden) mouse over a GUI position so a slot shows its hover highlight. */
    private static void hover(Minecraft mc, int guiX, int guiY) {
        try {
            double scale = mc.getWindow().getGuiScale();
            Field x = MouseHandler.class.getDeclaredField("xpos");
            Field y = MouseHandler.class.getDeclaredField("ypos");
            x.setAccessible(true);
            y.setAccessible(true);
            x.setDouble(mc.mouseHandler, guiX * scale);
            y.setDouble(mc.mouseHandler, guiY * scale);
        } catch (ReflectiveOperationException e) {
            DevCheck.LOG.warn("could not place the mouse", e);
        }
    }
}
