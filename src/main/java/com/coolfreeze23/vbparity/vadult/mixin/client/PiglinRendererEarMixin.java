package com.coolfreeze23.vbparity.vadult.mixin.client;

import com.coolfreeze23.vbparity.vadult.AdultModels;
import net.minecraft.client.renderer.entity.PiglinRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Native zombified piglins keep their right ear (1.21.1 hides it). */
@Mixin(PiglinRenderer.class)
public abstract class PiglinRendererEarMixin {
    @ModifyVariable(method = "createModel", at = @At("HEAD"), argsOnly = true)
    private static boolean vbp$keepRightEar(boolean noRightEar) {
        return noRightEar && !AdultModels.on();
    }
}
