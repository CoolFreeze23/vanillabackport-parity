package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.vblocks.BlockInteractLoot;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BeehiveBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * VP-TW17: native BeehiveBlock.useItemOn passes the shears as the harvest/beehive tool. The drop itself is
 * vblocks' BeehiveHoneycombLootMixin (the one hook, on dropHoneycomb); this only hands it the tool.
 */
@Mixin(BeehiveBlock.class)
public abstract class BeehiveBlockLootMixin {
    @WrapOperation(method = "useItemOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/BeehiveBlock;dropHoneycomb(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V"))
    private void vbp$harvestTool(Level level, BlockPos pos, Operation<Void> original, @Local(argsOnly = true) ItemStack tool) {
        ItemStack previous = BlockInteractLoot.HIVE_TOOL.get();
        BlockInteractLoot.HIVE_TOOL.set(tool);
        try {
            original.call(level, pos);
        } finally {
            BlockInteractLoot.HIVE_TOOL.set(previous);
        }
    }
}
