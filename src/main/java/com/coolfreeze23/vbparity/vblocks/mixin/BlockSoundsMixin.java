package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vblocks.VBlocks;
import com.coolfreeze23.vbparity.vblocks.VBlockSounds;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** VBLK-P04: native Blocks.SPAWNER uses SoundType.SPAWNER (1.21.1: METAL). */
@Mixin(BlockBehaviour.class)
public abstract class BlockSoundsMixin {
    @Inject(method = "getSoundType(Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/world/level/block/SoundType;",
        at = @At("HEAD"), cancellable = true)
    private void vbp$spawnerSounds(BlockState state, CallbackInfoReturnable<SoundType> cir) {
        if ((Object) this == Blocks.SPAWNER && VBlocks.on(ParityConfig.NATIVE_BLOCK_SOUNDS)) {
            cir.setReturnValue(VBlockSounds.spawner());
        }
    }
}
