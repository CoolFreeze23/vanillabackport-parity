package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Trace A-NEW-8 (native_vanilla_quirks): native ChestBlock.mirror only rotates FACING and keeps TYPE (vanilla
 * MC-134110, which NeoForge fixes by swapping LEFT and RIGHT), so mirrored structures split double chests.
 */
@Mixin(ChestBlock.class)
public abstract class ChestMirrorMixin {
    @Inject(method = "mirror", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeMirror(BlockState state, Mirror mirror, CallbackInfoReturnable<BlockState> cir) {
        if (ParityConfig.NATIVE_VANILLA_QUIRKS.get()) {
            cir.setReturnValue(state.rotate(mirror.getRotation(state.getValue(ChestBlock.FACING))));
        }
    }
}
