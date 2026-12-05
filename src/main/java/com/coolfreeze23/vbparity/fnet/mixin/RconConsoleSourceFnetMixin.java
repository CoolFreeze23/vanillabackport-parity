package com.coolfreeze23.vbparity.fnet.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.rcon.RconConsoleSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** FIN-SERVER-27: native RCON output has no newline after each message (NeoForge's MC-7569 change adds one). */
@Mixin(RconConsoleSource.class)
public abstract class RconConsoleSourceFnetMixin {
    @WrapOperation(method = "sendSystemMessage", at = @At(value = "INVOKE",
        target = "Ljava/lang/StringBuffer;append(Ljava/lang/String;)Ljava/lang/StringBuffer;", ordinal = 1))
    private StringBuffer vbp$noNewline(StringBuffer buffer, String text, Operation<StringBuffer> original) {
        if (ParityConfig.on(ParityConfig.NATIVE_RCON_OUTPUT)) {
            return buffer;
        }
        return original.call(buffer, text);
    }
}
