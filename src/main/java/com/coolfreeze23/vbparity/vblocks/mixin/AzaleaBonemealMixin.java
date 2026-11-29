package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** VBLK-G02: native AzaleaBlock: false on the client; pos.above(azalea tree base height + 2) inside the build height. */
@Mixin(AzaleaBlock.class)
public abstract class AzaleaBonemealMixin {
    @ModifyReturnValue(method = "isValidBonemealTarget", at = @At("RETURN"))
    private boolean vbp$nativeTarget(boolean valid, @Local(argsOnly = true) LevelReader level, @Local(argsOnly = true) BlockPos pos,
                                     @Local(argsOnly = true) BlockState state) {
        if (!ParityConfig.NATIVE_BONEMEAL_TARGETS.get()) {
            return valid;
        }
        if (!(level instanceof ServerLevel server)) {
            return false;
        }
        int minHeight = 0;
        var key = ((com.coolfreeze23.vbparity.flora.mixin.TreeGrowerAccessor) (Object) net.minecraft.world.level.block.grower.TreeGrower.AZALEA).vbp$tree().orElse(null);
        if (key != null) {
            var feature = server.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.CONFIGURED_FEATURE).get(key);
            if (feature != null && feature.config() instanceof net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration tree) {
                minHeight = ((com.coolfreeze23.vbparity.wild.mixin.TrunkPlacerAccessor) tree.trunkPlacer).vbparity$baseHeight();
            }
        }
        return !level.isOutsideBuildHeight(pos.above(minHeight + 2)) && level.getFluidState(pos.above()).isEmpty();
    }
}
