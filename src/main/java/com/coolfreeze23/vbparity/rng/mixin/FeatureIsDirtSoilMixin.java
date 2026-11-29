package com.coolfreeze23.vbparity.rng.mixin;

import com.coolfreeze23.vbparity.rng.NativeSoilTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The #dirt split (see NativeSoilTags): 26.2 has no Feature.isDirt. Vanilla's own callers are redirected to their native
 * tags; for every other caller (other mods' features) it keeps meaning "overworld soil", #substrate_overworld, the
 * set #dirt held before the split.
 */
@Mixin(Feature.class)
public abstract class FeatureIsDirtSoilMixin {
    @Inject(method = "isDirt", at = @At("HEAD"), cancellable = true)
    private static void vbp$soil(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (NativeSoilTags.on()) {
            cir.setReturnValue(state.is(NativeSoilTags.SUBSTRATE_OVERWORLD));
        }
    }
}
