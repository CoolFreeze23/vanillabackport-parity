package com.coolfreeze23.vbparity.vui.options;

import com.mojang.serialization.Codec;
import java.util.function.IntFunction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

/** The native 26.2 option value types that 1.21.1 lacks (same serialized names, ids and translation keys). */
public final class NativeOptionEnums {
    private NativeOptionEnums() {
    }

    /** Native net.minecraft.client.GraphicsPreset. */
    public enum GraphicsPreset implements StringRepresentable {
        FAST("fast", "options.graphics.fast"),
        FANCY("fancy", "options.graphics.fancy"),
        FABULOUS("fabulous", "options.graphics.fabulous"),
        CUSTOM("custom", "options.graphics.custom");

        public static final Codec<GraphicsPreset> CODEC = StringRepresentable.fromEnum(GraphicsPreset::values);
        private final String serializedName;
        private final String key;

        GraphicsPreset(String serializedName, String key) {
            this.serializedName = serializedName;
            this.key = key;
        }

        @Override
        public String getSerializedName() {
            return this.serializedName;
        }

        public String getKey() {
            return this.key;
        }
    }

    /** Native net.minecraft.client.TextureFilteringMethod (saved as its id, LEGACY_CODEC). */
    public enum TextureFilteringMethod {
        NONE(0, "options.textureFiltering.none"),
        RGSS(1, "options.textureFiltering.rgss"),
        ANISOTROPIC(2, "options.textureFiltering.anisotropic");

        private static final IntFunction<TextureFilteringMethod> BY_ID = ByIdMap.continuous(p -> p.id, values(), ByIdMap.OutOfBoundsStrategy.WRAP);
        public static final Codec<TextureFilteringMethod> LEGACY_CODEC = Codec.INT.xmap(BY_ID::apply, p -> p.id);
        private final int id;
        private final Component caption;

        TextureFilteringMethod(int id, String key) {
            this.id = id;
            this.caption = Component.translatable(key);
        }

        public Component caption() {
            return this.caption;
        }
    }

    /** Native net.minecraft.client.InactivityFpsLimit. */
    public enum InactivityFpsLimit implements StringRepresentable {
        MINIMIZED("minimized", "options.inactivityFpsLimit.minimized"),
        AFK("afk", "options.inactivityFpsLimit.afk");

        public static final Codec<InactivityFpsLimit> CODEC = StringRepresentable.fromEnum(InactivityFpsLimit::values);
        private final String serializedName;
        private final Component caption;

        InactivityFpsLimit(String serializedName, String key) {
            this.serializedName = serializedName;
            this.caption = Component.translatable(key);
        }

        public Component caption() {
            return this.caption;
        }

        @Override
        public String getSerializedName() {
            return this.serializedName;
        }
    }

    /**
     * Native net.minecraft.client.PreferredGraphicsApi. DEFAULT tries OpenGL first (native getBackendsToTry), so the
     * native default renders with OpenGL exactly like 1.21.1. VULKAN falls back to OpenGL here, which is what native
     * does on a machine where the Vulkan backend can not start; 1.21.1 has no Vulkan backend at all.
     */
    public enum PreferredGraphicsApi implements StringRepresentable {
        DEFAULT("default", "options.graphicsApi.default"),
        OPENGL("opengl", "options.graphicsApi.opengl"),
        VULKAN("vulkan", "options.graphicsApi.vulkan");

        public static final Codec<PreferredGraphicsApi> CODEC = StringRepresentable.fromEnum(PreferredGraphicsApi::values);
        private final String serializedName;
        private final Component caption;

        PreferredGraphicsApi(String serializedName, String key) {
            this.serializedName = serializedName;
            this.caption = Component.translatable(key);
        }

        public Component caption() {
            return this.caption;
        }

        @Override
        public String getSerializedName() {
            return this.serializedName;
        }
    }

    /** Native net.minecraft.client.PresenceSharing (friends presence; the friends service is not reachable from 1.21.1). */
    public enum PresenceSharing implements StringRepresentable {
        NONE("none"),
        LIMITED("limited"),
        ALL("all");

        public static final Codec<PresenceSharing> CODEC = StringRepresentable.fromEnum(PresenceSharing::values);
        private final String name;
        private final Component translatable;
        private final Component tooltip;

        PresenceSharing(String name) {
            this.name = name;
            this.translatable = Component.translatable("options.sharePresence." + name);
            this.tooltip = Component.translatable("options.sharePresence." + name + ".tooltip");
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }

        public Component getTranslation() {
            return this.translatable;
        }

        public Component getTooltip() {
            return this.tooltip;
        }
    }
}
