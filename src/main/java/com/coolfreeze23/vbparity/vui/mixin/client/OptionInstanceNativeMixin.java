package com.coolfreeze23.vbparity.vui.mixin.client;

import com.coolfreeze23.vbparity.vui.NativeOptions;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native setGraphicsPresetToCustom: changing one of the options a preset sets (render distance, clouds, particles...)
 * by hand turns the preset to "Custom". Also follows 1.21.1 changing graphicsMode itself (Fabulous warning accepted,
 * Fabulous fallback) into the split native options.
 */
@Mixin(OptionInstance.class)
public abstract class OptionInstanceNativeMixin<T> {
    @Shadow
    T value;

    @Inject(method = "set", at = @At(value = "INVOKE", target = "Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V"))
    private void vbp$nativeCallbacks(T newValue, CallbackInfo ci) {
        OptionInstance<?> self = (OptionInstance<?>) (Object) this;
        if (!NativeOptions.on()) {
            return;
        }
        if (NativeOptions.isPresetMember(self)) {
            NativeOptions.setGraphicsPresetToCustom();
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.options != null && self == mc.options.graphicsMode() && this.value instanceof GraphicsStatus mode) {
            NativeOptions.onGraphicsModeChanged(mode);
        }
    }
}
