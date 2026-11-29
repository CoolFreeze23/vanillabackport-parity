package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AmethystBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Trace A-NEW-1: native AmethystBlock.onProjectileHit plays only AMETHYST_BLOCK_CHIME (one nextFloat draw);
 * 1.21.1 plays AMETHYST_BLOCK_HIT first (one more draw).
 */
@Mixin(AmethystBlock.class)
public abstract class AmethystHitMixin {
    @Inject(method = "onProjectileHit", at = @At("HEAD"), cancellable = true)
    private void vbp$chimeOnly(Level level, BlockState state, BlockHitResult hit, Projectile projectile, CallbackInfo ci) {
        if (!ParityConfig.NATIVE_BLOCK_SOUNDS.get()) {
            return;
        }
        ci.cancel();
        if (!level.isClientSide) {
            level.playSound(null, hit.getBlockPos(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 0.5F + level.random.nextFloat() * 1.2F);
        }
    }
}
