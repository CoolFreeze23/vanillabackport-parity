package com.coolfreeze23.vbparity.vui.mixin.client;

import com.coolfreeze23.vbparity.vui.NativeOptions;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Options;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Saves and loads the native-only options under their native options.txt keys, and migrates a 1.21.1 options file
 * the way native's OptionsGraphicsModeSplitFix (v4651) does: cutoutLeaves / weatherRadius / vignette /
 * improvedTransparency from graphicsMode, preset "custom". Always active (the file round-trips with the switch off).
 */
@Mixin(Options.class)
public abstract class OptionsNativeMixin {
    @Inject(method = "processOptions", at = @At("TAIL"))
    private void vbp$processNativeOptions(Options.FieldAccess access, CallbackInfo ci) {
        access.process("graphicsPreset", NativeOptions.GRAPHICS_PRESET);
        access.process("inactivityFpsLimit", NativeOptions.INACTIVITY_FPS_LIMIT);
        access.process("chunkSectionFadeInTime", NativeOptions.CHUNK_SECTION_FADE_IN_TIME);
        access.process("cutoutLeaves", NativeOptions.CUTOUT_LEAVES);
        access.process("vignette", NativeOptions.VIGNETTE);
        access.process("improvedTransparency", NativeOptions.IMPROVED_TRANSPARENCY);
        access.process("weatherRadius", NativeOptions.WEATHER_RADIUS);
        access.process("textureFiltering", NativeOptions.TEXTURE_FILTERING);
        access.process("maxAnisotropyBit", NativeOptions.MAX_ANISOTROPY_BIT);
        access.process("preferredGraphicsBackend", NativeOptions.PREFERRED_GRAPHICS_BACKEND);
        access.process("exclusiveFullscreen", NativeOptions.EXCLUSIVE_FULLSCREEN);
        access.process("allowCursorChanges", NativeOptions.ALLOW_CURSOR_CHANGES);
        access.process("invertXMouse", NativeOptions.INVERT_X_MOUSE);
        access.process("toggleAttack", NativeOptions.TOGGLE_ATTACK);
        access.process("toggleUse", NativeOptions.TOGGLE_USE);
        access.process("sprintWindow", NativeOptions.SPRINT_WINDOW);
        access.process("highContrastBlockOutline", NativeOptions.HIGH_CONTRAST_BLOCK_OUTLINE);
        access.process("rotateWithMinecart", NativeOptions.ROTATE_WITH_MINECART);
        access.process("saveChatDrafts", NativeOptions.SAVE_CHAT_DRAFTS);
        access.process("inGameNotification", NativeOptions.IN_GAME_NOTIFICATION);
        access.process("sharePresence", NativeOptions.SHARE_PRESENCE);
    }

    @ModifyReturnValue(method = "dataFix", at = @At("RETURN"))
    private CompoundTag vbp$splitGraphicsMode(CompoundTag tag) {
        if (!tag.contains("graphicsPreset")) {
            String mode = tag.contains("graphicsMode") ? tag.getString("graphicsMode") : "1";
            boolean fast = "0".equals(mode);
            boolean fabulous = "2".equals(mode);
            putIfAbsent(tag, "cutoutLeaves", fast ? "false" : "true");
            putIfAbsent(tag, "weatherRadius", fast ? "5" : "10");
            putIfAbsent(tag, "vignette", fast ? "false" : "true");
            putIfAbsent(tag, "improvedTransparency", fabulous ? "true" : "false");
            tag.putString("graphicsPreset", "\"custom\"");
        }
        return tag;
    }

    private static void putIfAbsent(CompoundTag tag, String key, String value) {
        if (!tag.contains(key)) {
            tag.putString(key, value);
        }
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void vbp$startupValues(CallbackInfo ci) {
        NativeOptions.exclusiveFullscreenFromStartup = NativeOptions.EXCLUSIVE_FULLSCREEN.get();
        NativeOptions.preferredGraphicsBackendFromStartup = NativeOptions.PREFERRED_GRAPHICS_BACKEND.get();
        NativeOptions.bindVanillaOptions((Options) (Object) this);
    }
}
