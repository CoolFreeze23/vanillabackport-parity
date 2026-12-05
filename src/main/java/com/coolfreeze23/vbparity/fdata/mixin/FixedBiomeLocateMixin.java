package com.coolfreeze23.vbparity.fdata.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.FixedBiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** FIN-WORLDGEN-01. A single-biome source clamps the found height to the build range (native minY + 1 .. maxY + 1). */
@Mixin(FixedBiomeSource.class)
public abstract class FixedBiomeLocateMixin {
    @ModifyReturnValue(method = "findClosestBiome3d", at = @At("RETURN"))
    private Pair<BlockPos, Holder<Biome>> vbp$clampY(Pair<BlockPos, Holder<Biome>> found, @Local(argsOnly = true) LevelReader level) {
        if (found == null || !ParityConfig.on(ParityConfig.NATIVE_FIXED_BIOME_LOCATE_Y)) {
            return found;
        }
        BlockPos at = found.getFirst();
        return Pair.of(at.atY(Mth.clamp(at.getY(), level.getMinBuildHeight() + 1, level.getMaxBuildHeight())), found.getSecond());
    }
}
