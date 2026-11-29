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
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;

/** VBLK-G02: native MushroomBlock: false on the client; for a huge-mushroom feature, pos.above(4 + foliage radius) inside the build height, otherwise false. */
@Mixin(MushroomBlock.class)
public abstract class MushroomBonemealMixin {
    @Shadow
    @Final
    private net.minecraft.resources.ResourceKey<net.minecraft.world.level.levelgen.feature.ConfiguredFeature<?, ?>> feature;

    @ModifyReturnValue(method = "isValidBonemealTarget", at = @At("RETURN"))
    private boolean vbp$nativeTarget(boolean valid, @Local(argsOnly = true) LevelReader level, @Local(argsOnly = true) BlockPos pos,
                                     @Local(argsOnly = true) BlockState state) {
        if (!ParityConfig.NATIVE_BONEMEAL_TARGETS.get()) {
            return valid;
        }
        if (!(level instanceof ServerLevel server)) {
            return false;
        }
        var holder = server.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.CONFIGURED_FEATURE).getHolder(this.feature);
        if (holder.isPresent()) {
            var configured = holder.get().value();
            if (configured.feature() instanceof net.minecraft.world.level.levelgen.feature.AbstractHugeMushroomFeature
                && configured.config() instanceof net.minecraft.world.level.levelgen.feature.configurations.HugeMushroomFeatureConfiguration config) {
                return !level.isOutsideBuildHeight(pos.above(4 + config.foliageRadius));
            }
        }
        return false;
    }
}
