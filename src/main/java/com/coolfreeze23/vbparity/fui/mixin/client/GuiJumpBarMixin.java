package com.coolfreeze23.vbparity.fui.mixin.client;

import com.coolfreeze23.vbparity.fui.FuiSwitches;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.Gui;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * FIN-CLIENTUI-05 (a): native JumpableVehicleBar fills {@code Mth.lerpDiscrete(scale, 0, 182)} = floor(scale * 181) + 1
 * pixels (0 at rest); 1.21.1 fills (int) (scale * 183). The scale is only used for that width, so it is replaced by a
 * value that 1.21.1's formula turns into the native width.
 */
@Mixin(Gui.class)
public abstract class GuiJumpBarMixin {
    @ModifyExpressionValue(method = "renderJumpMeter",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getJumpRidingScale()F"))
    private float vbp$nativeJumpFill(float scale) {
        if (!FuiSwitches.screens()) {
            return scale;
        }
        int progress = Mth.floor(scale * 181.0F) + (scale > 0.0F ? 1 : 0);
        return progress <= 0 ? 0.0F : (progress + 0.5F) / 183.0F;
    }
}
