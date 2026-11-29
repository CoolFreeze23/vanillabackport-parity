package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.vblocks.InsidePathEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** VBLK-X01: native ItemEntity.tick calls applyEffectsFromBlocks right after its move. */
@Mixin(net.minecraft.world.entity.item.ItemEntity.class)
public abstract class ItemEntityInsidePathMixin {
    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V",
        ordinal = 0, shift = At.Shift.AFTER))
    private void vbp$applyAfterMove(CallbackInfo ci, @com.llamalad7.mixinextras.sugar.Share("moved") com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef moved) {
        moved.set(true);
        if (InsidePathEntity.on()) {
            ((InsidePathEntity) this).vbp$applyEffectsFromBlocks();
        }
    }

    /** native: a resting item that does not move this tick re-applies its last movements */
    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;floor(D)I", ordinal = 0))
    private void vbp$restingItem(CallbackInfo ci, @com.llamalad7.mixinextras.sugar.Share("moved") com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef moved) {
        // VP-HX08 too: native_inside_block_path AND native_item_resting_block_effects (one hook for resting items).
        if (!moved.get() && InsidePathEntity.on() && com.coolfreeze23.vbparity.shared.ParityConfig.on(com.coolfreeze23.vbparity.shared.ParityConfig.NATIVE_ITEM_RESTING_BLOCK_EFFECTS)) {
            ((InsidePathEntity) this).vbp$applyEffectsFromBlocksForLastMovements();
        }
    }
}
