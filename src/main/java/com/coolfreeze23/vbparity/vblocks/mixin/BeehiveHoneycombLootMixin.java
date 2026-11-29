package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vblocks.BlockInteractLoot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * VBLK-D01: native BeehiveBlock.dropHoneycomb drops harvest/beehive (3 honeycomb, its own random sequence) with the
 * hive's block state and block entity. Used by shears and by the shears dispenser.
 */
@Mixin(BeehiveBlock.class)
public abstract class BeehiveHoneycombLootMixin {
    @Inject(method = "dropHoneycomb", at = @At("HEAD"), cancellable = true)
    private static void vbp$harvestTable(Level level, BlockPos pos, CallbackInfo ci) {
        if (ParityConfig.nativeHoneycombLoot() && level instanceof ServerLevel server) {
            ci.cancel();
            BlockInteractLoot.drop(server, BlockInteractLoot.HARVEST_BEEHIVE, level.getBlockState(pos), level.getBlockEntity(pos), BlockInteractLoot.HIVE_TOOL.get(),
                (l, stack) -> Block.popResource(l, pos, stack));
        }
    }
}
