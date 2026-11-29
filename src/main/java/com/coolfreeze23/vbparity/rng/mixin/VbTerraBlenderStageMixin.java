package com.coolfreeze23.vbparity.rng.mixin;

import com.coolfreeze23.vbparity.rng.TerraBlenderSulfur;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.levelgen.SurfaceRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** SULFUR-44/45 with TerraBlender (see TerraBlenderSulfur): VB's stage addition becomes a no-op rule. Loaded only with TerraBlender. */
@Pseudo
@Mixin(targets = "com.blackgear.vanillabackport.core.neoforge.VanillaBackportTerrablender", remap = false)
public abstract class VbTerraBlenderStageMixin {
    @WrapOperation(method = "onTerraBlenderInitialized", at = @At(value = "INVOKE",
        target = "Lcom/blackgear/vanillabackport/common/worldgen/surface/ModSurfaceRuleData;makeRules()Lnet/minecraft/world/level/levelgen/SurfaceRules$RuleSource;"))
    private static SurfaceRules.RuleSource vbp$keepForNativeMerge(Operation<SurfaceRules.RuleSource> original) {
        return TerraBlenderSulfur.takeVbRule(original.call());
    }
}
