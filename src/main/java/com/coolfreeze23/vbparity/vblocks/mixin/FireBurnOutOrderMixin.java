package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Trace D-NEW-6: native FireBlock.checkBurnOut replaces (or removes) the burnt block first and primes TNT after it
 * (TntBlock.prime), so the replacement rolls come before the primed TNT's angle draw. NeoForge calls onCaughtFire
 * first. The call is held back to the end of the method.
 */
@Mixin(FireBlock.class)
public abstract class FireBurnOutOrderMixin {
    @WrapOperation(method = "checkBurnOut", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/state/BlockState;onCaughtFire(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/world/entity/LivingEntity;)V"))
    private void vbp$holdCaughtFire(BlockState state, Level level, BlockPos pos, Direction face, LivingEntity igniter, Operation<Void> original,
                                    @Share("caught") LocalRef<BlockState> caught) {
        if (ParityConfig.NATIVE_RNG_ORDER.get()) {
            caught.set(state);
        } else {
            original.call(state, level, pos, face, igniter);
        }
    }

    @Inject(method = "checkBurnOut", at = @At("RETURN"))
    private void vbp$caughtFireAfter(Level level, BlockPos pos, int chance, RandomSource random, int age, Direction face, CallbackInfo ci,
                                     @Share("caught") LocalRef<BlockState> caught) {
        BlockState state = caught.get();
        if (state != null) {
            caught.set(null);
            state.onCaughtFire(level, pos, face, null);
        }
    }
}
