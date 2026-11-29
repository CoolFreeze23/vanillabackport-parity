package com.coolfreeze23.vbparity.vengine.mixin.client;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.google.gson.JsonObject;
import net.minecraft.util.GsonHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * CL-18: native block models accept any element rotation angle (CuboidRotation); 1.21.1 rejects everything but
 * 0/22.5/45. The native hanging-sign models rotate by 67.5, 90 and 112.5 degrees. FaceBakery already handles any angle.
 */
@Mixin(targets = "net.minecraft.client.renderer.block.model.BlockElement$Deserializer")
public abstract class BlockElementAngleMixin {
    @Inject(method = "getAngle", at = @At("HEAD"), cancellable = true)
    private void vbp$anyAngle(JsonObject json, CallbackInfoReturnable<Float> cir) {
        if (ParityConfig.NATIVE_BAKED_BEDS_SIGNS.get()) {
            cir.setReturnValue(GsonHelper.getAsFloat(json, "angle"));
        }
    }
}
