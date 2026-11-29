package com.coolfreeze23.vbparity.systems.core.mixin;

import com.coolfreeze23.vbparity.systems.core.NativeRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** SYS-10: native {@code TrialSpawner.canSpawnInLevel} checks {@code spawner_blocks_work} first, before the ominous override. */
@Mixin(TrialSpawner.class)
public abstract class TrialSpawnerRuleMixin {
    @Inject(method = "canSpawnInLevel", at = @At("HEAD"), cancellable = true)
    private void vbp$spawnerBlocksWork(Level level, CallbackInfoReturnable<Boolean> cir) {
        if (!NativeRules.spawnerBlocksWork(level)) {
            cir.setReturnValue(false);
        }
    }
}
