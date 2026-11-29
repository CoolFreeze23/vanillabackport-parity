package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Trace A-NEW-12: native ComposterBlock.extractProduce uses Vec3.offsetRandomXZ (two draws, y fixed at 1.01).
 */
@Mixin(ComposterBlock.class)
public abstract class ComposterDropOffsetMixin {
    @WrapOperation(method = "extractProduce", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/phys/Vec3;offsetRandom(Lnet/minecraft/util/RandomSource;F)Lnet/minecraft/world/phys/Vec3;"))
    private static Vec3 vbp$offsetRandomXZ(Vec3 vec, RandomSource random, float factor, Operation<Vec3> original) {
        if (!ParityConfig.NATIVE_RNG_ORDER.get()) {
            return original.call(vec, random, factor);
        }
        return vec.add((random.nextFloat() - 0.5F) * factor, 0.0, (random.nextFloat() - 0.5F) * factor);
    }
}
