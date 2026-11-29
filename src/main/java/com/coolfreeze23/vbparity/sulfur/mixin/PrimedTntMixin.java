package com.coolfreeze23.vbparity.sulfur.mixin;

import com.coolfreeze23.vbparity.sulfur.TntExplodes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.PrimedTnt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** SULFUR-15: native PrimedTnt.explode does nothing while tnt_explodes is off (the entity is still discarded). */
@Mixin(PrimedTnt.class)
public abstract class PrimedTntMixin {
    @Inject(method = "explode", at = @At("HEAD"), cancellable = true)
    private void vbp$tntExplodes(CallbackInfo ci) {
        if (TntExplodes.disabled(((Entity) (Object) this).level())) {
            ci.cancel();
        }
    }
}
