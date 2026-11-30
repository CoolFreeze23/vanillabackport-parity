package com.coolfreeze23.vbparity.vadult.mixin.client;

import com.coolfreeze23.vbparity.vadult.AdultModels;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Native EnderDragonModel: the body (with the wings and legs as its children) rolls about the body's own pivot, 3 px
 * below the model origin, where 1.21.1 rolls them about a point one block down; the banking dragon's body, wings and
 * legs no longer swing sideways by up to 13 px times the sine of the roll.
 */
@Mixin(targets = "net.minecraft.client.renderer.entity.EnderDragonRenderer$DragonModel")
public abstract class DragonModelMixin {
    @ModifyArg(method = "renderToBuffer", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V", ordinal = 1), index = 1)
    private float vbp$pivotDown(float y) {
        return AdultModels.on() ? 0.1875F : y;
    }

    @ModifyArg(method = "renderToBuffer", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V", ordinal = 2), index = 1)
    private float vbp$pivotUp(float y) {
        return AdultModels.on() ? -0.1875F : y;
    }
}
