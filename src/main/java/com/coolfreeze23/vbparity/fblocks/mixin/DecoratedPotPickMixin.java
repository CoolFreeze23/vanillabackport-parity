package com.coolfreeze23.vbparity.fblocks.mixin;

import com.coolfreeze23.vbparity.fblocks.FBlocks;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.DecoratedPotBlock;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * FIN-BLOCKS-03: native pick-block on a decorated pot gives a pot with its sherds only; the stored item, custom name
 * and other block-entity components come only with Ctrl+pick (1.21.1's addCustomNbtData still adds them then).
 */
@Mixin(DecoratedPotBlock.class)
public abstract class DecoratedPotPickMixin {
    @Inject(method = "getCloneItemStack(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/world/item/ItemStack;",
        at = @At("HEAD"), cancellable = true)
    private void vbp$decorationsOnly(LevelReader level, BlockPos pos, BlockState state, CallbackInfoReturnable<ItemStack> cir) {
        if (FBlocks.on(ParityConfig.NATIVE_BLOCK_DETAILS) && level.getBlockEntity(pos) instanceof DecoratedPotBlockEntity pot) {
            cir.setReturnValue(DecoratedPotBlockEntity.createDecoratedPotItem(pot.getDecorations()));
        }
    }
}
