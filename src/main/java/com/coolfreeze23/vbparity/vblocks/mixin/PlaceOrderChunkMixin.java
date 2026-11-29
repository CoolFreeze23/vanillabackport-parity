package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Trace S-NEW-3 (native_place_order): native runs onPlace inside setBlockState. NeoForge holds it back while block
 * snapshots are captured (any item use on a block) and replays it after useOn. With the switch on, onPlace runs at
 * once; Level.setBlock notifies at once ({@link PlaceOrderLevelMixin}) and the NeoForge replay skips both
 * ({@link PlaceOrderHooksMixin}). The snapshots and the place events are kept.
 */
@Mixin(LevelChunk.class)
public abstract class PlaceOrderChunkMixin {
    @ModifyExpressionValue(method = "setBlockState", at = @At(value = "FIELD",
        target = "Lnet/minecraft/world/level/Level;captureBlockSnapshots:Z"))
    private boolean vbp$placeNow(boolean capturing) {
        return capturing && !ParityConfig.NATIVE_PLACE_ORDER.get();
    }
}
