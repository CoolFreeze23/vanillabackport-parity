package com.coolfreeze23.vbparity.vclient.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vclient.NativeBlockSounds;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** CL-15: native SoundType.IRON for iron blocks and bars, SoundType.SPAWNER for spawners. */
@Mixin(BlockBehaviour.class)
public abstract class BlockBehaviourSoundMixin {
    @Inject(method = "getSoundType", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeSoundType(BlockState state, CallbackInfoReturnable<SoundType> cir) {
        if ((Object) this instanceof Block block && com.coolfreeze23.vbparity.vclient.Switch.on(ParityConfig.NATIVE_BLOCK_SOUNDS)) {
            SoundType type = NativeBlockSounds.soundType(block);
            if (type != null) {
                cir.setReturnValue(type);
            }
        }
    }
}
