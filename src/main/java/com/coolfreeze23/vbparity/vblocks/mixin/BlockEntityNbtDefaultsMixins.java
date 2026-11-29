package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Trace E-NEW-10 (native_block_details): native reads a missing last_interacted_slot as -1 (getIntOr), not 0. */
@Mixin(ChiseledBookShelfBlockEntity.class)
public abstract class BlockEntityNbtDefaultsMixins {
    @WrapOperation(method = "loadAdditional", at = @At(value = "INVOKE", target = "Lnet/minecraft/nbt/CompoundTag;getInt(Ljava/lang/String;)I"))
    private int vbp$missingSlot(CompoundTag tag, String key, Operation<Integer> original) {
        if ("last_interacted_slot".equals(key) && !tag.contains(key) && ParityConfig.NATIVE_BLOCK_DETAILS.get()) {
            return -1;
        }
        return original.call(tag, key);
    }
}
