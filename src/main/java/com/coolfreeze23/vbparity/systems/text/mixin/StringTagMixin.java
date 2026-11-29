package com.coolfreeze23.vbparity.systems.text.mixin;

import com.coolfreeze23.vbparity.systems.text.NativeSnbt;
import com.coolfreeze23.vbparity.systems.text.TextSwitches;
import net.minecraft.nbt.StringTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** SYS-29. SNBT strings print with the current game's escapes (control characters as \n, \t, \xHH, ...). */
@Mixin(StringTag.class)
public abstract class StringTagMixin {
    @Inject(method = "quoteAndEscape", at = @At("HEAD"), cancellable = true)
    private static void vbp$nativeEscape(String text, CallbackInfoReturnable<String> cir) {
        if (TextSwitches.snbt()) {
            cir.setReturnValue(NativeSnbt.quoteAndEscape(text));
        }
    }
}
