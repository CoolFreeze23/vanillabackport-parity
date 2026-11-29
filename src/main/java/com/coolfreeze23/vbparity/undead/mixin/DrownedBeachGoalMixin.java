package com.coolfreeze23.vbparity.undead.mixin;

import com.coolfreeze23.vbparity.undead.AmphibiousDrowned;
import net.minecraft.world.entity.monster.Drowned;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * HOS-Z06: native DrownedGoToBeachGoal.start does not switch to ground navigation (there is only the amphibious one).
 * 1.21.1 switches just before MoveToBlockGoal.start paths to the beach; the amphibious navigation is put back first,
 * so the path is made with it.
 */
@Mixin(targets = "net.minecraft.world.entity.monster.Drowned$DrownedGoToBeachGoal")
public abstract class DrownedBeachGoalMixin {
    @Shadow
    @Final
    private Drowned drowned;

    @Inject(method = "start", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/goal/MoveToBlockGoal;start()V"))
    private void vbp$keepAmphibious(CallbackInfo ci) {
        ((AmphibiousDrowned) this.drowned).vbp$useAmphibiousNavigation();
    }
}
