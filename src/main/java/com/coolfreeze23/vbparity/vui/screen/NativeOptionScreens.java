package com.coolfreeze23.vbparity.vui.screen;

import com.coolfreeze23.vbparity.misc.client.CloudRangeAccess;
import com.coolfreeze23.vbparity.vui.NativeOptions;
import com.coolfreeze23.vbparity.vui.options.NativeOptionEnums.TextureFilteringMethod;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.Lists;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Monitor;
import com.mojang.blaze3d.platform.VideoMode;
import com.mojang.blaze3d.platform.Window;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.ChatOptionsScreen;
import net.minecraft.client.gui.screens.options.MouseSettingsScreen;
import net.minecraft.client.gui.screens.options.OnlineOptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.gui.screens.options.UnsupportedGraphicsWarningScreen;
import net.minecraft.client.gui.screens.options.controls.ControlsScreen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.client.renderer.GpuWarnlistManager;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * The native 26.2 option screens (row lists, section headers, new rows), opened in place of the 1.21.1 screens by
 * {@link NativeScreenSwaps} while native_graphics_options is on.
 */
public final class NativeOptionScreens {
    private NativeOptionScreens() {
    }

    /** Native VideoSettingsScreen: Display / Quality / Preferences sections, graphics preset slider. */
    public static class Video extends OptionsSubScreen {
        private static final Component TITLE = Component.translatable("options.videoTitle");
        private static final Component IMPROVED_TRANSPARENCY = Component.translatable("options.improvedTransparency").withStyle(ChatFormatting.ITALIC);
        private static final Component WARNING_MESSAGE = Component.translatable("options.graphics.warning.message", IMPROVED_TRANSPARENCY, IMPROVED_TRANSPARENCY);
        private static final Component WARNING_TITLE = Component.translatable("options.graphics.warning.title").withStyle(ChatFormatting.RED);
        private static final Component BUTTON_ACCEPT = Component.translatable("options.graphics.warning.accept");
        private static final Component BUTTON_CANCEL = Component.translatable("options.graphics.warning.cancel");
        private static final Component DISPLAY_HEADER = Component.translatable("options.video.display.header");
        private static final Component QUALITY_HEADER = Component.translatable("options.video.quality.header");
        private static final Component PREFERENCES_HEADER = Component.translatable("options.video.preferences.header");
        private static final Component RESTART_REQUIRED = Component.translatable("options.restartRequired").withColor(-2142128);
        private final GpuWarnlistManager gpuWarnlistManager;
        private final int oldMipmaps;
        private final int oldAnisotropyBit;
        private final TextureFilteringMethod oldTextureFiltering;
        private final LinearLayout header = LinearLayout.vertical().spacing(2);
        private StringWidget restartWarning;

        public Video(Screen lastScreen, Minecraft minecraft, Options options) {
            super(lastScreen, options, TITLE);
            this.gpuWarnlistManager = minecraft.getGpuWarnlistManager();
            this.gpuWarnlistManager.resetWarnings();
            if (NativeOptions.IMPROVED_TRANSPARENCY.get()) {
                this.gpuWarnlistManager.dismissWarning();
            }
            this.oldMipmaps = options.mipmapLevels().get();
            this.oldAnisotropyBit = NativeOptions.MAX_ANISOTROPY_BIT.get();
            this.oldTextureFiltering = NativeOptions.TEXTURE_FILTERING.get();
        }

        private static OptionInstance<?>[] qualityOptions(Options options) {
            List<OptionInstance<?>> list = new ArrayList<>(List.of(
                options.biomeBlendRadius(),
                options.renderDistance(),
                options.prioritizeChunkUpdates(),
                options.simulationDistance(),
                options.ambientOcclusion(),
                options.cloudStatus(),
                options.particles(),
                options.mipmapLevels(),
                options.entityShadows(),
                options.entityDistanceScaling(),
                options.menuBackgroundBlurriness()));
            if (CloudRangeAccess.nativeClouds()) {
                list.add(((CloudRangeAccess) options).vbp$cloudRange());
            }
            list.addAll(List.of(
                NativeOptions.CUTOUT_LEAVES,
                NativeOptions.IMPROVED_TRANSPARENCY,
                NativeOptions.TEXTURE_FILTERING,
                NativeOptions.MAX_ANISOTROPY_BIT,
                NativeOptions.WEATHER_RADIUS));
            return list.toArray(OptionInstance[]::new);
        }

        private static OptionInstance<?>[] displayOptions(Options options) {
            return new OptionInstance[] {
                options.framerateLimit(),
                options.enableVsync(),
                NativeOptions.INACTIVITY_FPS_LIMIT,
                options.guiScale(),
                options.fullscreen(),
                NativeOptions.EXCLUSIVE_FULLSCREEN,
                options.gamma(),
                NativeOptions.PREFERRED_GRAPHICS_BACKEND
            };
        }

        private static OptionInstance<?>[] preferenceOptions(Options options) {
            return new OptionInstance[] {options.showAutosaveIndicator(), NativeOptions.VIGNETTE, options.attackIndicator(),
                NativeOptions.CHUNK_SECTION_FADE_IN_TIME};
        }

        @Override
        protected void addTitle() {
            this.header.defaultCellSetting().alignHorizontallyCenter().alignVerticallyMiddle();
            this.header.addChild(new StringWidget(this.title, this.font));
            if (NativeOptions.isRestartRequiredToApplyVideoSettings()) {
                this.restartWarning = new StringWidget(RESTART_REQUIRED, this.font);
                this.header.addChild(this.restartWarning);
            } else {
                this.restartWarning = null;
            }
            this.layout.addToHeader(this.header);
        }

        @Override
        protected void addOptions() {
            Window window = this.minecraft.getWindow();
            Monitor monitor = window.findBestMonitor();
            int initialValue;
            if (monitor == null) {
                initialValue = -1;
            } else {
                Optional<VideoMode> preferred = window.getPreferredFullscreenVideoMode();
                initialValue = preferred.map(monitor::getVideoModeIndex).orElse(-1);
            }
            OptionInstance<Integer> fullscreenOption = new OptionInstance<>(
                "options.fullscreen.resolution",
                OptionInstance.noTooltip(),
                (caption, value) -> {
                    if (monitor == null) {
                        return Component.translatable("options.fullscreen.unavailable");
                    } else if (value == -1) {
                        return Options.genericValueLabel(caption, Component.translatable("options.fullscreen.current"));
                    }
                    VideoMode mode = monitor.getMode(value);
                    return Options.genericValueLabel(caption, Component.translatable("options.fullscreen.entry", mode.getWidth(), mode.getHeight(),
                        mode.getRefreshRate(), mode.getRedBits() + mode.getGreenBits() + mode.getBlueBits()));
                },
                new OptionInstance.IntRange(-1, monitor != null ? monitor.getModeCount() - 1 : -1),
                initialValue,
                value -> {
                    if (monitor != null) {
                        window.setPreferredFullscreenVideoMode(value == -1 ? Optional.empty() : Optional.of(monitor.getMode(value)));
                    }
                });
            NativeOptionsLists.addHeader(this.list, this, DISPLAY_HEADER);
            this.list.addBig(fullscreenOption);
            this.list.addSmall(displayOptions(this.options));
            NativeOptionsLists.addHeader(this.list, this, QUALITY_HEADER);
            this.list.addBig(NativeOptions.GRAPHICS_PRESET);
            this.list.addSmall(qualityOptions(this.options));
            NativeOptionsLists.addHeader(this.list, this, PREFERENCES_HEADER);
            this.list.addSmall(preferenceOptions(this.options));
        }

        @Override
        public void tick() {
            if (this.list != null && this.list.findOption(NativeOptions.MAX_ANISOTROPY_BIT) instanceof AbstractSliderButton maxAnisotropy) {
                maxAnisotropy.active = NativeOptions.TEXTURE_FILTERING.get() == TextureFilteringMethod.ANISOTROPIC;
            }
            boolean restartRequired = NativeOptions.isRestartRequiredToApplyVideoSettings();
            if (restartRequired && (this.restartWarning == null || !this.restartWarning.visible)) {
                if (this.restartWarning == null) {
                    this.restartWarning = new StringWidget(RESTART_REQUIRED, this.font);
                    this.header.addChild(this.restartWarning);
                    this.addRenderableWidget(this.restartWarning);
                }
                this.restartWarning.visible = true;
                this.repositionElements();
            } else if (!restartRequired && this.restartWarning != null && this.restartWarning.visible) {
                this.restartWarning.visible = false;
                this.repositionElements();
            }
            super.tick();
        }

        @Override
        public void onClose() {
            this.minecraft.getWindow().changeFullscreenVideoMode();
            super.onClose();
        }

        @Override
        public void removed() {
            if (this.options.mipmapLevels().get() != this.oldMipmaps
                || NativeOptions.MAX_ANISOTROPY_BIT.get() != this.oldAnisotropyBit
                || NativeOptions.TEXTURE_FILTERING.get() != this.oldTextureFiltering) {
                this.minecraft.updateMaxMipLevel(this.options.mipmapLevels().get());
                this.minecraft.delayTextureReload();
            }
            super.removed();
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (!super.mouseClicked(mouseX, mouseY, button)) {
                return false;
            }
            if (this.gpuWarnlistManager.isShowingWarning()) {
                List<Component> message = Lists.newArrayList(WARNING_MESSAGE, CommonComponents.NEW_LINE);
                String renderer = this.gpuWarnlistManager.getRendererWarnings();
                if (renderer != null) {
                    message.add(CommonComponents.NEW_LINE);
                    message.add(Component.translatable("options.graphics.warning.renderer", renderer).withStyle(ChatFormatting.GRAY));
                }
                String vendor = this.gpuWarnlistManager.getVendorWarnings();
                if (vendor != null) {
                    message.add(CommonComponents.NEW_LINE);
                    message.add(Component.translatable("options.graphics.warning.vendor", vendor).withStyle(ChatFormatting.GRAY));
                }
                String version = this.gpuWarnlistManager.getVersionWarnings();
                if (version != null) {
                    message.add(CommonComponents.NEW_LINE);
                    message.add(Component.translatable("options.graphics.warning.version", version).withStyle(ChatFormatting.GRAY));
                }
                this.minecraft.setScreen(new UnsupportedGraphicsWarningScreen(WARNING_TITLE, message, ImmutableList.of(
                    new UnsupportedGraphicsWarningScreen.ButtonOption(BUTTON_ACCEPT, b -> {
                        NativeOptions.IMPROVED_TRANSPARENCY.set(true);
                        NativeOptions.syncGraphicsMode();
                        Minecraft.getInstance().levelRenderer.allChanged();
                        this.gpuWarnlistManager.dismissWarning();
                        this.minecraft.setScreen(this);
                    }),
                    new UnsupportedGraphicsWarningScreen.ButtonOption(BUTTON_CANCEL, b -> {
                        this.gpuWarnlistManager.dismissWarning();
                        NativeOptions.IMPROVED_TRANSPARENCY.set(false);
                        NativeOptions.syncGraphicsMode();
                        NativeOptionsLists.resetOption(this, NativeOptions.IMPROVED_TRANSPARENCY);
                        this.minecraft.setScreen(this);
                    }))));
            }
            return true;
        }

        @Override
        public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
            if (Screen.hasControlDown()) {
                OptionInstance<Integer> guiScale = this.options.guiScale();
                if (guiScale.values() instanceof OptionInstance.ClampingLazyMaxIntRange range) {
                    int old = guiScale.get();
                    int adjusted = old == 0 ? range.maxInclusive() + 1 : old;
                    int next = adjusted + (int) Math.signum(scrollY);
                    if (next != 0 && next <= range.maxInclusive() && next >= range.minInclusive()) {
                        CycleButton<Integer> cycle = (CycleButton<Integer>) this.list.findOption(guiScale);
                        if (cycle != null) {
                            guiScale.set(next);
                            cycle.setValue(next);
                            this.list.setScrollAmount(0.0);
                            return true;
                        }
                    }
                }
                return false;
            }
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }
    }

    /** Native AccessibilityOptionsScreen: narrator + "Controls..." first, toggles moved to Controls, two new rows. */
    public static class Accessibility extends AccessibilityOptionsScreen {
        public Accessibility(Screen lastScreen, Options options) {
            super(lastScreen, options);
        }

        private static OptionInstance<?>[] nativeOptions(Options options) {
            return new OptionInstance[] {
                options.showSubtitles(),
                options.highContrast(),
                options.menuBackgroundBlurriness(),
                options.textBackgroundOpacity(),
                options.backgroundForChatOnly(),
                options.chatOpacity(),
                options.chatLineSpacing(),
                options.chatDelay(),
                options.notificationDisplayTime(),
                options.bobView(),
                options.screenEffectScale(),
                options.fovEffectScale(),
                options.darknessEffectScale(),
                options.damageTiltStrength(),
                options.glintSpeed(),
                options.glintStrength(),
                options.hideLightningFlash(),
                options.darkMojangStudiosBackground(),
                options.panoramaSpeed(),
                options.hideSplashTexts(),
                options.narratorHotkey(),
                NativeOptions.ROTATE_WITH_MINECART,
                NativeOptions.HIGH_CONTRAST_BLOCK_OUTLINE
            };
        }

        @Override
        protected void init() {
            super.init();
            // Native enables "Rotate with Minecarts" only with the minecart-improvements experiment, which 1.21.1 lacks.
            AbstractWidget rotate = this.list.findOption(NativeOptions.ROTATE_WITH_MINECART);
            if (rotate != null) {
                rotate.active = false;
            }
        }

        @Override
        protected void addOptions() {
            AbstractWidget narrator = this.options.narrator().createButton(this.options);
            if (narrator instanceof CycleButton<?> cycle) {
                cycle.active = this.minecraft.getNarrator().isActive();
            }
            Button controls = Button.builder(Component.translatable("options.controls"),
                b -> this.minecraft.setScreen(new ControlsScreen(this, this.options))).build();
            this.list.addSmall(narrator, controls);
            this.list.addSmall(nativeOptions(this.options));
        }
    }

    /** Native ChatOptionsScreen: the 1.21.1 rows plus "Save Chat Drafts". */
    public static class Chat extends ChatOptionsScreen {
        public Chat(Screen lastScreen, Options options) {
            super(lastScreen, options);
        }

        @Override
        protected void addOptions() {
            this.list.addSmall(
                this.options.chatVisibility(),
                this.options.chatColors(),
                this.options.chatLinks(),
                this.options.chatLinksPrompt(),
                this.options.chatOpacity(),
                this.options.textBackgroundOpacity(),
                this.options.chatScale(),
                this.options.chatLineSpacing(),
                this.options.chatDelay(),
                this.options.chatWidth(),
                this.options.chatHeightFocused(),
                this.options.chatHeightUnfocused(),
                this.options.narrator(),
                this.options.autoSuggestions(),
                this.options.hideMatchedNames(),
                this.options.reducedDebugInfo(),
                this.options.onlyShowSecureChat(),
                NativeOptions.SAVE_CHAT_DRAFTS);
        }
    }

    /** Native MouseSettingsScreen: invert X and Y, cursor changes; touchscreen mode is gone. */
    public static class Mouse extends MouseSettingsScreen {
        public Mouse(Screen lastScreen, Options options) {
            super(lastScreen, options);
        }

        @Override
        protected void addOptions() {
            List<OptionInstance<?>> list = new ArrayList<>(Arrays.asList(
                this.options.sensitivity(),
                this.options.mouseWheelSensitivity(),
                this.options.discreteMouseScroll(),
                NativeOptions.INVERT_X_MOUSE,
                this.options.invertYMouse(),
                NativeOptions.ALLOW_CURSOR_CHANGES));
            if (InputConstants.isRawMouseInputSupported()) {
                list.add(this.options.rawMouseInput());
            }
            this.list.addSmall(list.toArray(OptionInstance[]::new));
        }
    }

    /** Native ControlsScreen: toggle attack / use and the sprint window next to the 1.21.1 rows. */
    public static class Controls extends ControlsScreen {
        public Controls(Screen lastScreen, Options options) {
            super(lastScreen, options);
        }

        @Override
        protected void addOptions() {
            this.list.addSmall(
                Button.builder(Component.translatable("options.mouse_settings"), b -> this.minecraft.setScreen(new MouseSettingsScreen(this, this.options))).build(),
                Button.builder(Component.translatable("controls.keybinds"), b -> this.minecraft.setScreen(new KeyBindsScreen(this, this.options))).build());
            this.list.addSmall(
                this.options.toggleCrouch(),
                this.options.toggleSprint(),
                NativeOptions.TOGGLE_ATTACK,
                NativeOptions.TOGGLE_USE,
                this.options.autoJump(),
                NativeOptions.SPRINT_WINDOW,
                this.options.operatorItemsTab());
        }
    }

    /**
     * Native OnlineOptionsScreen sections "Servers" and "Realms". The "Friends" section (friends list, friend requests,
     * in-game notifications, presence, Xbox settings) talks to the Xbox social service through 26.x's
     * PlayerSocialManager, which 1.21.1 has no client for, so it is left out; the difficulty line that native moved to
     * the World Options screen stays at the end while that screen is not ported.
     */
    public static class Online extends OnlineOptionsScreen {
        private static final Component SERVERS_HEADER = Component.translatable("options.online.servers.header");
        private static final Component REALMS_HEADER = Component.translatable("options.online.realms.header");

        public Online(Screen lastScreen, Options options) {
            super(lastScreen, options);
        }

        @Override
        protected void addOptions() {
            NativeOptionsLists.addHeader(this.list, this, SERVERS_HEADER);
            this.list.addBig(this.options.allowServerListing());
            NativeOptionsLists.addHeader(this.list, this, REALMS_HEADER);
            this.list.addBig(this.options.realmsNotifications());
            if (this.minecraft.level != null) {
                Component difficulty = this.minecraft.level.getDifficulty().getDisplayName();
                Button display = Button.builder(Options.genericValueLabel(Component.translatable("options.difficulty.online"), difficulty), b -> {
                }).width(310).build();
                display.active = false;
                this.list.addSmall(display, null);
            }
        }
    }
}
