package com.coolfreeze23.vbparity.rng.mixin;

import com.coolfreeze23.vbparity.rng.NativeSoilTags;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelSimulatedReader;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The #dirt split (see NativeSoilTags): native trees use {@code below_trunk_provider = rule(not
 * #cannot_replace_below_tree_trunk -> dirt)}; 1.21.1's setDirtAt keeps the block when it is #dirt but not grass or
 * mycelium. With the split, that test reads #cannot_replace_below_tree_trunk (dirt, coarse and rooted dirt, mud, moss,
 * podzol), which is native's rule. force_dirt trees (azalea, native's plain rooted-dirt provider) are unchanged.
 */
@Mixin(TrunkPlacer.class)
public abstract class TrunkPlacerSoilMixin {
    @Inject(method = "isDirt", at = @At("HEAD"), cancellable = true)
    private static void vbp$nativeBelowTrunk(LevelSimulatedReader level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (NativeSoilTags.on()) {
            cir.setReturnValue(level.isStateAtPosition(pos, state -> state.is(NativeSoilTags.CANNOT_REPLACE_BELOW_TREE_TRUNK)));
        }
    }
}
