package com.coolfreeze23.vbparity.vui.mixin.client;

import com.coolfreeze23.vbparity.vui.NativeOptions;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native keyAttack / keyUse are ToggleKeyMappings driven by the "Attack" and "Use Item" Toggle/Hold options: in toggle
 * mode a press flips the held state, a release does nothing, and opening a screen (release) lets go.
 */
@Mixin(KeyMapping.class)
public abstract class KeyMappingToggleMixin {
    @Shadow
    boolean isDown;

    private boolean vbp$toggled() {
        if (!NativeOptions.on()) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.options == null) {
            return false;
        }
        Object self = this;
        return self == mc.options.keyAttack && NativeOptions.TOGGLE_ATTACK.get()
            || self == mc.options.keyUse && NativeOptions.TOGGLE_USE.get();
    }

    @Inject(method = "setDown", at = @At("HEAD"), cancellable = true)
    private void vbp$toggle(boolean value, CallbackInfo ci) {
        if (this.vbp$toggled()) {
            if (value) {
                this.isDown = !this.isDown;
            }
            ci.cancel();
        }
    }

    @Inject(method = "release", at = @At("TAIL"))
    private void vbp$releaseToggled(CallbackInfo ci) {
        if (this.vbp$toggled()) {
            this.isDown = false;
        }
    }
}
