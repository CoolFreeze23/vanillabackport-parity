package com.coolfreeze23.vbparity.sweep.env.mixin.client;

import com.coolfreeze23.vbparity.sweep.env.EnvAttributes;
import com.coolfreeze23.vbparity.sweep.env.NArgb;
import com.coolfreeze23.vbparity.sweep.env.client.EnvClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native cloud layer height {@code visual/cloud_height} (1.21.1 draws at the effects height + 0.33, so this returns the
 * attribute minus 0.33), and no clouds when {@code visual/cloud_color} is fully transparent (native skips them; 1.21.1's
 * "no clouds" value is NaN). Only for the effects of the level being rendered. Client only, not tested in a client.
 */
@Mixin(DimensionSpecialEffects.class)
public abstract class DimensionSpecialEffectsEnvMixin {
    @Inject(method = "getCloudHeight", at = @At("HEAD"), cancellable = true)
    private void vbparity$cloudHeight(CallbackInfoReturnable<Float> cir) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || level.effects() != (Object) this) {
            return;
        }
        float pt = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        Integer color = EnvClient.probe(level, EnvAttributes.CLOUD_COLOR, pt);
        Float height = EnvClient.probe(level, EnvAttributes.CLOUD_HEIGHT, pt);
        if (color == null || height == null) {
            return;
        }
        cir.setReturnValue(NArgb.alpha(color) == 0 ? Float.NaN : height - 0.33F);
    }
}
