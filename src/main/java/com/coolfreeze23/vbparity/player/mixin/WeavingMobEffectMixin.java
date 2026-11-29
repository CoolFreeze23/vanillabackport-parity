package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** VP-ME05: Weaving's cobwebs centre on the mob's own block (blockPosition), not the block under it (getOnPos). */
@Mixin(targets = "net.minecraft.world.effect.WeavingMobEffect")
public abstract class WeavingMobEffectMixin {
    @WrapOperation(method = "onMobRemoved", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getOnPos()Lnet/minecraft/core/BlockPos;"))
    private BlockPos vbp$feetBlock(LivingEntity mob, Operation<BlockPos> original) {
        return ParityConfig.NATIVE_WEAVING_CENTRE.get() ? mob.blockPosition() : original.call(mob);
    }
}
