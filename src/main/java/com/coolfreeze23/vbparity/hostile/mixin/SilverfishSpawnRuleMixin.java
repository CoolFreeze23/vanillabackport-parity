package com.coolfreeze23.vbparity.hostile.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** HOS-C01: native spawners (and trial spawners) skip the 5-block "player too close" check for silverfish. */
@Mixin(Silverfish.class)
public abstract class SilverfishSpawnRuleMixin {
    @Inject(method = "checkSilverfishSpawnRules", at = @At("HEAD"), cancellable = true)
    private static void vbp$spawnerSkipsPlayerCheck(EntityType<Silverfish> type, LevelAccessor level, MobSpawnType reason, BlockPos pos,
                                                    RandomSource random, CallbackInfoReturnable<Boolean> cir) {
        if (MobSpawnType.isSpawner(reason) && ParityConfig.NATIVE_INFESTATION_SPAWNER_RULE.get()) {
            cir.setReturnValue(Monster.checkAnyLightMonsterSpawnRules(type, level, reason, pos, random));
        }
    }
}
