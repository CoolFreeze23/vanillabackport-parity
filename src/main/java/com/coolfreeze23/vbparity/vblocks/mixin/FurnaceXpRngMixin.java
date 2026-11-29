package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** VBLK-E01: native AbstractFurnaceBlockEntity.createExperience rolls the XP fraction with level.getRandom().nextFloat(). */
@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class FurnaceXpRngMixin {
    @WrapOperation(method = "createExperience", at = @At(value = "INVOKE", target = "Ljava/lang/Math;random()D"))
    private static double vbp$levelRandom(Operation<Double> original, @Local(argsOnly = true) ServerLevel level) {
        return ParityConfig.NATIVE_RNG_ORDER.get() ? (double) level.getRandom().nextFloat() : original.call();
    }
}
