package com.coolfreeze23.vbparity.fblocks.mixin;

import com.coolfreeze23.vbparity.fblocks.FBlocks;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChiseledBookShelfBlock;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * FIN-BLOCKS-02 (random half): a removed chiseled bookshelf natively drops every slot through Containers.dropItemStack,
 * which draws three level-random doubles per slot, empty or not. 1.21.1 only drops occupied slots, and nothing for an
 * empty shelf. The comparator half of the finding needs no fix: NeoForge's Level.removeBlockEntity already updates
 * comparators when any shelf is removed.
 */
@Mixin(ChiseledBookShelfBlock.class)
public abstract class ChiseledBookShelfRemoveMixin {
    @Inject(method = "onRemove", at = @At("HEAD"))
    private void vbp$emptyShelfDraws(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston, CallbackInfo ci) {
        if (!state.is(newState.getBlock()) && FBlocks.on(ParityConfig.NATIVE_RNG_ORDER)
            && level.getBlockEntity(pos) instanceof ChiseledBookShelfBlockEntity shelf && shelf.isEmpty()) {
            for (int slot = 0; slot < shelf.getContainerSize(); slot++) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), ItemStack.EMPTY);
            }
        }
    }

    @WrapOperation(method = "onRemove", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;isEmpty()Z"))
    private boolean vbp$dropEmptySlots(ItemStack stack, Operation<Boolean> original) {
        return original.call(stack) && !FBlocks.on(ParityConfig.NATIVE_RNG_ORDER);
    }
}
