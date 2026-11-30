package com.coolfreeze23.vbparity.vui;

import com.coolfreeze23.vbparity.misc.client.CloudRangeAccess;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vclient.Switch;
import com.coolfreeze23.vbparity.vui.options.NativeOptionEnums.GraphicsPreset;
import com.coolfreeze23.vbparity.vui.options.NativeOptionEnums.InactivityFpsLimit;
import com.coolfreeze23.vbparity.vui.options.NativeOptionEnums.PreferredGraphicsApi;
import com.coolfreeze23.vbparity.vui.options.NativeOptionEnums.PresenceSharing;
import com.coolfreeze23.vbparity.vui.options.NativeOptionEnums.TextureFilteringMethod;
import com.coolfreeze23.vbparity.vui.options.SliderableEnum;
import com.coolfreeze23.vbparity.vui.screen.NativeOptionsLists;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.Util;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.PrioritizeChunkUpdates;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * CL-13/CL-18: the options native 26.2 has and 1.21.1 lacks, with native captions, tooltips, ranges, defaults and
 * options.txt keys ({@link com.coolfreeze23.vbparity.vui.mixin.client.OptionsNativeMixin} saves and loads them). One
 * Options instance exists per client, so the instances are static like the rest of the client singletons.
 *
 * <p>1.21.1's {@code graphicsMode} stays the engine state other mods read: it is kept in step with the native options
 * (improved transparency = Fabulous, no cutout leaves = Fast, otherwise Fancy), while the vanilla call sites that used
 * it read the native option they were split into.
 */
public final class NativeOptions {
    private NativeOptions() {
    }

    private static boolean applyingPreset;
    private static boolean syncing;

    public static boolean on() {
        return Switch.on(ParityConfig.NATIVE_GRAPHICS_OPTIONS);
    }

    // ---- Video: quality ----
    public static final OptionInstance<GraphicsPreset> GRAPHICS_PRESET = new OptionInstance<>(
        "options.graphics.preset",
        OptionInstance.cachedConstantTooltip(Component.translatable("options.graphics.preset.tooltip")),
        (caption, value) -> Options.genericValueLabel(caption, Component.translatable(value.getKey())),
        new SliderableEnum<>(List.of(GraphicsPreset.values()), GraphicsPreset.CODEC),
        GraphicsPreset.CODEC,
        GraphicsPreset.FANCY,
        NativeOptions::applyGraphicsPreset);

    public static final OptionInstance<Integer> WEATHER_RADIUS = new OptionInstance<>(
        "options.weatherRadius",
        OptionInstance.cachedConstantTooltip(Component.translatable("options.weatherRadius.tooltip")),
        (caption, value) -> Options.genericValueLabel(caption, Component.translatable("options.blocks", value)),
        new OptionInstance.IntRange(3, 10, true),
        10,
        value -> setGraphicsPresetToCustom());

    public static final OptionInstance<Boolean> CUTOUT_LEAVES = OptionInstance.createBoolean(
        "options.cutoutLeaves", OptionInstance.cachedConstantTooltip(Component.translatable("options.cutoutLeaves.tooltip")), true, value -> {
            allChanged();
            syncGraphicsMode();
            setGraphicsPresetToCustom();
        });

    public static final OptionInstance<Boolean> VIGNETTE = OptionInstance.createBoolean(
        "options.vignette", OptionInstance.cachedConstantTooltip(Component.translatable("options.vignette.tooltip")), true);

    public static final OptionInstance<Boolean> IMPROVED_TRANSPARENCY = OptionInstance.createBoolean(
        "options.improvedTransparency", OptionInstance.cachedConstantTooltip(Component.translatable("options.improvedTransparency.tooltip")), false,
        value -> {
            Minecraft mc = Minecraft.getInstance();
            if (!applyingPreset && value && mc.getGpuWarnlistManager().willShowWarning()) {
                mc.getGpuWarnlistManager().showWarning();
            } else {
                syncGraphicsMode();
                allChanged();
                setGraphicsPresetToCustom();
            }
        });

    public static final OptionInstance<Double> CHUNK_SECTION_FADE_IN_TIME = new OptionInstance<>(
        "options.chunkFade",
        OptionInstance.cachedConstantTooltip(Component.translatable("options.chunkFade.tooltip")),
        (caption, value) -> value <= 0.0
            ? Component.translatable("options.chunkFade.none")
            : Component.translatable("options.chunkFade.seconds", String.format(Locale.ROOT, "%.2f", value)),
        new OptionInstance.IntRange(0, 40).xmap(value -> value / 20.0, value -> (int) (value * 20.0)),
        Codec.doubleRange(0.0, 2.0),
        0.75,
        value -> {
        });

    public static final OptionInstance<TextureFilteringMethod> TEXTURE_FILTERING = new OptionInstance<>(
        "options.textureFiltering",
        value -> switch (value) {
            case NONE -> Tooltip.create(Component.translatable("options.textureFiltering.none.tooltip"));
            case RGSS -> Tooltip.create(Component.translatable("options.textureFiltering.rgss.tooltip"));
            case ANISOTROPIC -> Tooltip.create(Component.translatable("options.textureFiltering.anisotropic.tooltip"));
        },
        (caption, value) -> value.caption(),
        new OptionInstance.Enum<>(Arrays.asList(TextureFilteringMethod.values()), TextureFilteringMethod.LEGACY_CODEC),
        TextureFilteringMethod.NONE,
        value -> {
            setGraphicsPresetToCustom();
            NativeTextureFiltering.resetSampler();
        });

    public static final OptionInstance<Integer> MAX_ANISOTROPY_BIT = new OptionInstance<>(
        "options.maxAnisotropy",
        OptionInstance.cachedConstantTooltip(Component.translatable("options.maxAnisotropy.tooltip")),
        (caption, value) -> value == 0
            ? CommonComponents.optionStatus(caption, false)
            : Options.genericValueLabel(caption, Component.translatable("options.multiplier", Integer.toString(1 << value))),
        new OptionInstance.IntRange(1, 3),
        2,
        value -> {
            setGraphicsPresetToCustom();
            NativeTextureFiltering.resetSampler();
        });

    // ---- Video: display ----
    public static final OptionInstance<InactivityFpsLimit> INACTIVITY_FPS_LIMIT = new OptionInstance<>(
        "options.inactivityFpsLimit",
        value -> switch (value) {
            case MINIMIZED -> Tooltip.create(Component.translatable("options.inactivityFpsLimit.minimized.tooltip"));
            case AFK -> Tooltip.create(Component.translatable("options.inactivityFpsLimit.afk.tooltip"));
        },
        (caption, value) -> value.caption(),
        new OptionInstance.Enum<>(Arrays.asList(InactivityFpsLimit.values()), InactivityFpsLimit.CODEC),
        InactivityFpsLimit.AFK,
        value -> {
        });

    private static final Component TOOLTIP_NEEDS_RESTART = Component.translatable("options.needsRestart");
    /** Read once at startup like native (exclusiveFullscreenFromStartup / preferredGraphicsBackendFromStartup). */
    public static boolean exclusiveFullscreenFromStartup;
    public static PreferredGraphicsApi preferredGraphicsBackendFromStartup = PreferredGraphicsApi.DEFAULT;

    public static final OptionInstance<Boolean> EXCLUSIVE_FULLSCREEN = OptionInstance.createBoolean("options.exclusiveFullscreen", value -> {
        List<Component> lines = new ArrayList<>();
        if (value != exclusiveFullscreenFromStartup) {
            lines.add(TOOLTIP_NEEDS_RESTART);
            lines.add(CommonComponents.EMPTY);
        }
        lines.add(Component.translatable(value ? "options.exclusiveFullscreen.on.tooltip" : "options.exclusiveFullscreen.off.tooltip"));
        return Tooltip.create(CommonComponents.joinLines(lines));
    }, false);

    public static final OptionInstance<PreferredGraphicsApi> PREFERRED_GRAPHICS_BACKEND = new OptionInstance<>(
        "options.graphicsApi",
        value -> {
            List<Component> lines = new ArrayList<>();
            if (value != preferredGraphicsBackendFromStartup) {
                lines.add(TOOLTIP_NEEDS_RESTART);
                lines.add(CommonComponents.EMPTY);
            }
            lines.add(Component.translatable("options.graphicsApi.tooltip"));
            if (value == PreferredGraphicsApi.VULKAN) {
                lines.add(CommonComponents.EMPTY);
                lines.add(Component.translatable("options.graphicsApi.tooltip.vulkan"));
            }
            return Tooltip.create(CommonComponents.joinLines(lines));
        },
        (caption, value) -> value.caption(),
        new OptionInstance.Enum<>(List.of(PreferredGraphicsApi.values()), PreferredGraphicsApi.CODEC),
        PreferredGraphicsApi.CODEC,
        PreferredGraphicsApi.DEFAULT,
        value -> {
        });

    // ---- Mouse / controls / accessibility / chat / online ----
    public static final OptionInstance<Boolean> ALLOW_CURSOR_CHANGES = OptionInstance.createBoolean(
        "options.allowCursorChanges", OptionInstance.cachedConstantTooltip(Component.translatable("options.allowCursorChanges.tooltip")), true);

    public static final OptionInstance<Boolean> INVERT_X_MOUSE = OptionInstance.createBoolean("options.invertMouseX", false);

    private static final Component KEY_TOGGLE = Component.translatable("options.key.toggle");
    private static final Component KEY_HOLD = Component.translatable("options.key.hold");

    public static final OptionInstance<Boolean> TOGGLE_ATTACK = new OptionInstance<>(
        "key.attack", OptionInstance.noTooltip(), (caption, value) -> value ? KEY_TOGGLE : KEY_HOLD, OptionInstance.BOOLEAN_VALUES, false, value -> {
        });

    public static final OptionInstance<Boolean> TOGGLE_USE = new OptionInstance<>(
        "key.use", OptionInstance.noTooltip(), (caption, value) -> value ? KEY_TOGGLE : KEY_HOLD, OptionInstance.BOOLEAN_VALUES, false, value -> {
        });

    public static final OptionInstance<Integer> SPRINT_WINDOW = new OptionInstance<>(
        "options.sprintWindow",
        OptionInstance.cachedConstantTooltip(Component.translatable("options.sprintWindow.tooltip")),
        (caption, value) -> value == 0
            ? Options.genericValueLabel(caption, Component.translatable("options.off"))
            : Options.genericValueLabel(caption, Component.translatable("options.value", value)),
        new OptionInstance.IntRange(0, 10),
        7,
        value -> {
        });

    public static final OptionInstance<Boolean> HIGH_CONTRAST_BLOCK_OUTLINE = OptionInstance.createBoolean(
        "options.accessibility.high_contrast_block_outline",
        OptionInstance.cachedConstantTooltip(Component.translatable("options.accessibility.high_contrast_block_outline.tooltip")), false);

    public static final OptionInstance<Boolean> ROTATE_WITH_MINECART = OptionInstance.createBoolean(
        "options.rotateWithMinecart", OptionInstance.cachedConstantTooltip(Component.translatable("options.rotateWithMinecart.tooltip")), false);

    public static final OptionInstance<Boolean> SAVE_CHAT_DRAFTS = OptionInstance.createBoolean(
        "options.chat.drafts", OptionInstance.cachedConstantTooltip(Component.translatable("options.chat.drafts.tooltip")), false);

    public static final OptionInstance<Boolean> IN_GAME_NOTIFICATION = OptionInstance.createBoolean(
        "options.inGameNotification", OptionInstance.cachedConstantTooltip(Component.translatable("options.inGameNotification.tooltip")), false);

    public static final OptionInstance<PresenceSharing> SHARE_PRESENCE = new OptionInstance<>(
        "options.sharePresence",
        value -> Tooltip.create(value.getTooltip()),
        (caption, value) -> value.getTranslation(),
        new OptionInstance.Enum<>(List.of(PresenceSharing.values()), PresenceSharing.CODEC),
        PresenceSharing.CODEC,
        PresenceSharing.ALL,
        value -> {
        });

    /** The 1.21.1 options whose change switches the preset to "Custom" (native calls setGraphicsPresetToCustom in them). */
    private static Set<OptionInstance<?>> presetMembers = Collections.emptySet();

    public static void bindVanillaOptions(Options options) {
        Set<OptionInstance<?>> set = Collections.newSetFromMap(new IdentityHashMap<>());
        set.add(options.biomeBlendRadius());
        set.add(options.renderDistance());
        set.add(options.prioritizeChunkUpdates());
        set.add(options.simulationDistance());
        set.add(options.ambientOcclusion());
        set.add(options.cloudStatus());
        set.add(options.particles());
        set.add(options.mipmapLevels());
        set.add(options.entityShadows());
        set.add(options.entityDistanceScaling());
        set.add(options.menuBackgroundBlurriness());
        set.add(((CloudRangeAccess) options).vbp$cloudRange());
        presetMembers = set;
    }

    public static boolean isPresetMember(OptionInstance<?> option) {
        return presetMembers.contains(option);
    }

    public static void applyGraphicsPreset(GraphicsPreset preset) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options == null) {
            return;
        }
        applyingPreset = true;
        try {
            Options o = mc.options;
            OptionsSubScreen screen = mc.screen instanceof OptionsSubScreen sub ? sub : null;
            switch (preset) {
                case FAST -> {
                    set(screen, o.biomeBlendRadius(), 1);
                    set(screen, o.renderDistance(), 8);
                    set(screen, o.prioritizeChunkUpdates(), PrioritizeChunkUpdates.NONE);
                    set(screen, o.simulationDistance(), 6);
                    set(screen, o.ambientOcclusion(), false);
                    set(screen, o.cloudStatus(), CloudStatus.FAST);
                    set(screen, o.particles(), ParticleStatus.DECREASED);
                    set(screen, o.mipmapLevels(), 2);
                    set(screen, o.entityShadows(), false);
                    set(screen, o.entityDistanceScaling(), 0.75);
                    set(screen, o.menuBackgroundBlurriness(), 2);
                    set(screen, ((CloudRangeAccess) o).vbp$cloudRange(), 32);
                    set(screen, CUTOUT_LEAVES, false);
                    set(screen, IMPROVED_TRANSPARENCY, false);
                    set(screen, WEATHER_RADIUS, 5);
                    set(screen, MAX_ANISOTROPY_BIT, 1);
                    set(screen, TEXTURE_FILTERING, TextureFilteringMethod.NONE);
                }
                case FANCY -> {
                    set(screen, o.biomeBlendRadius(), 2);
                    set(screen, o.renderDistance(), 16);
                    set(screen, o.prioritizeChunkUpdates(), PrioritizeChunkUpdates.PLAYER_AFFECTED);
                    set(screen, o.simulationDistance(), 12);
                    set(screen, o.ambientOcclusion(), true);
                    set(screen, o.cloudStatus(), CloudStatus.FANCY);
                    set(screen, o.particles(), ParticleStatus.ALL);
                    set(screen, o.mipmapLevels(), 4);
                    set(screen, o.entityShadows(), true);
                    set(screen, o.entityDistanceScaling(), 1.0);
                    set(screen, o.menuBackgroundBlurriness(), 5);
                    set(screen, ((CloudRangeAccess) o).vbp$cloudRange(), 64);
                    set(screen, CUTOUT_LEAVES, true);
                    set(screen, IMPROVED_TRANSPARENCY, false);
                    set(screen, WEATHER_RADIUS, 10);
                    set(screen, MAX_ANISOTROPY_BIT, 1);
                    set(screen, TEXTURE_FILTERING, TextureFilteringMethod.RGSS);
                }
                case FABULOUS -> {
                    set(screen, o.biomeBlendRadius(), 2);
                    set(screen, o.renderDistance(), 32);
                    set(screen, o.prioritizeChunkUpdates(), PrioritizeChunkUpdates.PLAYER_AFFECTED);
                    set(screen, o.simulationDistance(), 12);
                    set(screen, o.ambientOcclusion(), true);
                    set(screen, o.cloudStatus(), CloudStatus.FANCY);
                    set(screen, o.particles(), ParticleStatus.ALL);
                    set(screen, o.mipmapLevels(), 4);
                    set(screen, o.entityShadows(), true);
                    set(screen, o.entityDistanceScaling(), 1.25);
                    set(screen, o.menuBackgroundBlurriness(), 5);
                    set(screen, ((CloudRangeAccess) o).vbp$cloudRange(), 128);
                    set(screen, CUTOUT_LEAVES, true);
                    set(screen, IMPROVED_TRANSPARENCY, Util.getPlatform() != Util.OS.OSX);
                    set(screen, WEATHER_RADIUS, 10);
                    set(screen, MAX_ANISOTROPY_BIT, 2);
                    // Native: RGSS when the driver hints that anisotropy has known issues; 1.21.1 has no such hint list.
                    set(screen, TEXTURE_FILTERING, TextureFilteringMethod.ANISOTROPIC);
                }
                case CUSTOM -> {
                }
            }
        } finally {
            applyingPreset = false;
        }
    }

    private static <T> void set(OptionsSubScreen screen, OptionInstance<T> option, T value) {
        if (option.get() != value && !option.get().equals(value)) {
            option.set(value);
            if (screen != null) {
                NativeOptionsLists.resetOption(screen, option);
            }
        }
    }

    public static void setGraphicsPresetToCustom() {
        if (!applyingPreset && !syncing) {
            GRAPHICS_PRESET.set(GraphicsPreset.CUSTOM);
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof OptionsSubScreen screen) {
                NativeOptionsLists.resetOption(screen, GRAPHICS_PRESET);
            }
        }
    }

    /** Keeps 1.21.1's graphicsMode (read by other mods and the engine's transparency setup) in step. */
    public static void syncGraphicsMode() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options == null || syncing) {
            return;
        }
        GraphicsStatus mode = IMPROVED_TRANSPARENCY.get() ? GraphicsStatus.FABULOUS : CUTOUT_LEAVES.get() ? GraphicsStatus.FANCY : GraphicsStatus.FAST;
        if (mc.options.graphicsMode().get() != mode) {
            syncing = true;
            try {
                mc.options.graphicsMode().set(mode);
            } finally {
                syncing = false;
            }
        }
    }

    /** 1.21.1 changed graphicsMode on its own (Fabulous warning accepted, Fabulous failed and fell back): follow it. */
    public static void onGraphicsModeChanged(GraphicsStatus mode) {
        if (syncing) {
            return;
        }
        syncing = true;
        try {
            IMPROVED_TRANSPARENCY.set(mode == GraphicsStatus.FABULOUS);
            if (mode == GraphicsStatus.FAST) {
                CUTOUT_LEAVES.set(false);
            } else if (mode == GraphicsStatus.FABULOUS) {
                CUTOUT_LEAVES.set(true);
            }
        } finally {
            syncing = false;
        }
    }

    private static void allChanged() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.levelRenderer != null && mc.isRunning()) {
            mc.levelRenderer.allChanged();
        }
    }

    public static boolean isApplyingPreset() {
        return applyingPreset;
    }

    public static boolean isRestartRequiredToApplyVideoSettings() {
        return PREFERRED_GRAPHICS_BACKEND.get() != preferredGraphicsBackendFromStartup
            || EXCLUSIVE_FULLSCREEN.get() != exclusiveFullscreenFromStartup;
    }

    /** Native Options.maxAnisotropyValue: 1 << bit, limited by the driver's maximum. */
    public static int maxAnisotropyValue() {
        return Math.min(1 << MAX_ANISOTROPY_BIT.get(), NativeTextureFiltering.maxSupportedAnisotropy());
    }

    /** Whether the native option applies (switch on) or 1.21.1's behaviour: */
    public static boolean vignette() {
        return on() ? VIGNETTE.get() : Minecraft.useFancyGraphics();
    }

    public static int weatherRadius() {
        return on() ? WEATHER_RADIUS.get() : Minecraft.useFancyGraphics() ? 10 : 5;
    }

    public static boolean cutoutLeaves() {
        return on() ? CUTOUT_LEAVES.get() : Minecraft.useFancyGraphics();
    }

    public static boolean afkLimit() {
        return !on() || INACTIVITY_FPS_LIMIT.get() == InactivityFpsLimit.AFK;
    }

    public static boolean allowCursorChanges() {
        return !on() || ALLOW_CURSOR_CHANGES.get();
    }
}
