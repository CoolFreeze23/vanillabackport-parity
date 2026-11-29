package com.coolfreeze23.vbparity.rng.mixin;

import com.coolfreeze23.vbparity.rng.TerraBlenderSulfur;
import net.minecraft.world.level.levelgen.SurfaceRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** SULFUR-44/45 with TerraBlender (see TerraBlenderSulfur): native sulfur placement in TerraBlender's overworld rule. */
@Pseudo
@Mixin(targets = "terrablender.worldgen.TBSurfaceRuleData", remap = false)
public abstract class TerraBlenderOverworldRuleMixin {
    @Inject(method = "overworld()Lnet/minecraft/world/level/levelgen/SurfaceRules$RuleSource;", at = @At("RETURN"), cancellable = true)
    private static void vbp$nativeSulfur(CallbackInfoReturnable<SurfaceRules.RuleSource> cir) {
        cir.setReturnValue(TerraBlenderSulfur.rebuild(cir.getReturnValue()));
    }
}
