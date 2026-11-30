package com.coolfreeze23.vbparity.vui.mixin.client;

import com.coolfreeze23.vbparity.vui.NativeOptions;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Native MouseHandler.turnPlayer: "Invert Mouse X" flips the horizontal turn. */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerInvertXMixin {
    @ModifyArg(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"), index = 0)
    private double vbp$invertX(double xo) {
        return NativeOptions.on() && NativeOptions.INVERT_X_MOUSE.get() ? -xo : xo;
    }
}
