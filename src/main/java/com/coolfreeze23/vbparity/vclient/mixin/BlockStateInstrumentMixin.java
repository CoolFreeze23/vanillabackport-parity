package com.coolfreeze23.vbparity.vclient.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vclient.NativeBlockSounds;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** CL-15: native copper trumpets as the instrument of copper blocks under a note block. */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateInstrumentMixin {
    @Shadow
    public abstract Block getBlock();

    @Inject(method = "instrument", at = @At("HEAD"), cancellable = true)
    private void vbp$copperTrumpet(CallbackInfoReturnable<NoteBlockInstrument> cir) {
        if (com.coolfreeze23.vbparity.vclient.Switch.on(ParityConfig.NATIVE_BLOCK_SOUNDS)) {
            NoteBlockInstrument instrument = NativeBlockSounds.instrument(this.getBlock());
            if (instrument != null) {
                cir.setReturnValue(instrument);
            }
        }
    }
}
