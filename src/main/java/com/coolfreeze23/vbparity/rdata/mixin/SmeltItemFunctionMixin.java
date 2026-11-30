package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.rdata.NativeLootFields;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.functions.SmeltItemFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * DATA-L02 + DATA-L01 ({@code use_input_count}): native {@code furnace_smelt} result count is
 * {@code (use_input_count ? input count : 1) * result count}, capped at the result's max stack size.
 */
@Mixin(SmeltItemFunction.class)
public abstract class SmeltItemFunctionMixin {
    @WrapOperation(method = "run", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;copyWithCount(I)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack vbp$nativeCount(ItemStack result, int count, Operation<ItemStack> original, @Local(argsOnly = true) ItemStack input) {
        if (!NativeLootFields.useInputCount((SmeltItemFunction) (Object) this)) {
            count = result.getCount();
        }
        if (ParityConfig.on(ParityConfig.NATIVE_SMELT_STACK_CAP)) {
            count = Math.min(count, result.getMaxStackSize());
        }
        return original.call(result, count);
    }
}
