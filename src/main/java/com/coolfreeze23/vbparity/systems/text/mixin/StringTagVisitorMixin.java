package com.coolfreeze23.vbparity.systems.text.mixin;

import com.coolfreeze23.vbparity.systems.text.NativeSnbt;
import com.coolfreeze23.vbparity.systems.text.TextSwitches;
import net.minecraft.nbt.StringTagVisitor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * SYS-29. Compound keys print unquoted only when the current game's grammar reads them back as the same key: not
 * starting with a digit, + or -, and not true/false.
 */
@Mixin(StringTagVisitor.class)
public abstract class StringTagVisitorMixin {
    @Inject(method = "handleEscape", at = @At("HEAD"), cancellable = true)
    private static void vbp$nativeKey(String text, CallbackInfoReturnable<String> cir) {
        if (TextSwitches.snbt()) {
            cir.setReturnValue(NativeSnbt.escapeKey(text));
        }
    }
}
