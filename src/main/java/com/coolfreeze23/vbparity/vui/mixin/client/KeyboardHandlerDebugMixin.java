package com.coolfreeze23.vbparity.vui.mixin.client;

import com.coolfreeze23.vbparity.systems.command.NativeCommands;
import com.coolfreeze23.vbparity.vui.debug.DebugEntryList;
import com.coolfreeze23.vbparity.vui.debug.DebugKeys;
import com.coolfreeze23.vbparity.vui.debug.DebugOptionsScreen;
import com.coolfreeze23.vbparity.vui.debug.NativeDebugEntries;
import com.coolfreeze23.vbparity.vui.debug.NativeDebugOverlay;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native 26.2 debug keys on 1.21.1's KeyboardHandler: F3, F1, F4 and every F3 combination follow their key bindings
 * (Controls > Key Binds > Debug), F3+F6 opens Debug Options, F3+V dumps the version, F3+4 shows the lightmap, F3+B and
 * F3+G toggle the persisted "entity_hitboxes" / "chunk_borders" entries, and F3+Q (help) is gone like in native.
 */
@Mixin(KeyboardHandler.class)
public abstract class KeyboardHandlerDebugMixin {
    @Shadow @Final private Minecraft minecraft;

    @Shadow
    private boolean handleDebugKeys(int key) {
        throw new AssertionError();
    }

    @Shadow
    private void debugFeedbackTranslated(String message, Object... args) {
        throw new AssertionError();
    }

    @Unique
    private boolean vbp$inLegacyHandler;

    @Inject(method = "handleDebugKeys", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeDebugKeys(int key, CallbackInfoReturnable<Boolean> cir) {
        if (this.vbp$inLegacyHandler || !DebugEntryList.on()) {
            return;
        }
        for (DebugKeys.Combo combo : DebugKeys.COMBOS) {
            if (!DebugKeys.matches(combo.mapping(), key)) {
                continue;
            }
            cir.setReturnValue(this.vbp$run(combo));
            return;
        }
        // No combination is bound to this key (native has no F3+Q help any more).
        cir.setReturnValue(false);
    }

    @Unique
    private boolean vbp$run(DebugKeys.Combo combo) {
        DebugEntryList entries = DebugEntryList.get();
        if (combo.mapping() == DebugKeys.DEBUG_OPTIONS) {
            if (this.minecraft.screen instanceof DebugOptionsScreen) {
                this.minecraft.screen.onClose();
            } else if (this.minecraft.screen == null || this.minecraft.screen.isPauseScreen()) {
                this.minecraft.setScreen(new DebugOptionsScreen());
            }
            return true;
        }
        if (combo.mapping() == DebugKeys.DUMP_VERSION) {
            this.debugFeedbackTranslated("debug.version.header");
            NativeCommands.dumpVersion(c -> this.minecraft.gui.getChat().addMessage(c));
            return true;
        }
        if (combo.mapping() == DebugKeys.LIGHTMAP_TEXTURE) {
            DebugScreenOverlayAccessor overlay = (DebugScreenOverlayAccessor) this.minecraft.getDebugOverlay();
            NativeDebugOverlay.renderLightmapTexture = !overlay.vbp$renderDebug() || !NativeDebugOverlay.renderLightmapTexture;
            if (NativeDebugOverlay.renderLightmapTexture) {
                overlay.vbp$setRenderDebug(true);
                overlay.vbp$setRenderFpsCharts(false);
                overlay.vbp$setRenderNetworkCharts(false);
            }
            return true;
        }
        if (combo.mapping() == DebugKeys.SHOW_HITBOXES) {
            if (this.minecraft.player == null || this.minecraft.player.isReducedDebugInfo()) {
                return false;
            }
            boolean on = entries.toggleStatus(NativeDebugEntries.ENTITY_HITBOXES);
            this.debugFeedbackTranslated(on ? "debug.show_hitboxes.on" : "debug.show_hitboxes.off");
            return true;
        }
        if (combo.mapping() == DebugKeys.SHOW_CHUNK_BORDERS) {
            if (this.minecraft.player == null || this.minecraft.player.isReducedDebugInfo()) {
                return false;
            }
            boolean on = entries.toggleStatus(NativeDebugEntries.CHUNK_BORDERS);
            this.debugFeedbackTranslated(on ? "debug.chunk_boundaries.on" : "debug.chunk_boundaries.off");
            return true;
        }
        this.vbp$inLegacyHandler = true;
        try {
            boolean handled = this.handleDebugKeys(combo.legacyKey());
            if (handled && (combo.mapping() == DebugKeys.FPS_CHARTS || combo.mapping() == DebugKeys.NETWORK_CHARTS)) {
                // Native: the lightmap view, the FPS charts and the network charts exclude each other.
                DebugScreenOverlayAccessor overlay = (DebugScreenOverlayAccessor) this.minecraft.getDebugOverlay();
                if (overlay.vbp$renderFpsCharts() || overlay.vbp$renderNetworkCharts()) {
                    NativeDebugOverlay.renderLightmapTexture = false;
                }
            }
            return handled;
        } finally {
            this.vbp$inLegacyHandler = false;
        }
    }

    @ModifyConstant(method = "keyPress", constant = @Constant(intValue = 292, ordinal = 0))
    private int vbp$modifierKey(int key) {
        return DebugEntryList.on() ? DebugKeys.keyCode(DebugKeys.MODIFIER) : key;
    }

    @ModifyConstant(method = "keyPress", constant = @Constant(intValue = 292, ordinal = 1))
    private int vbp$overlayKey(int key) {
        return DebugEntryList.on() ? DebugKeys.keyCode(DebugKeys.OVERLAY) : key;
    }

    @ModifyConstant(method = "keyPress", constant = @Constant(intValue = 67))
    private int vbp$crashKey(int key) {
        return DebugEntryList.on() ? DebugKeys.keyCode(DebugKeys.CRASH) : key;
    }

    @ModifyConstant(method = "keyPress", constant = @Constant(intValue = 293))
    private int vbp$spectatorShaderKey(int key) {
        if (!DebugEntryList.on()) {
            return key;
        }
        // Native: a key used in a debug combination (F3+F4) does not also toggle the spectator shader.
        int modifier = DebugKeys.keyCode(DebugKeys.MODIFIER);
        if (modifier != -1 && com.mojang.blaze3d.platform.InputConstants.isKeyDown(this.minecraft.getWindow().getWindow(), modifier)) {
            return -1;
        }
        return DebugKeys.keyCode(DebugKeys.TOGGLE_SPECTATOR_SHADER_EFFECTS);
    }

    @ModifyConstant(method = "keyPress", constant = @Constant(intValue = 290))
    private int vbp$toggleGuiKey(int key) {
        return DebugEntryList.on() ? DebugKeys.keyCode(DebugKeys.TOGGLE_GUI) : key;
    }
}
