package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.LightBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Trace D-NEW-9 (native_block_details): native LightBlock.setLightOnStack always sets block_state {level}, also for 15. */
@Mixin(LightBlock.class)
public abstract class LightBlockItemMixin {
    @Inject(method = "setLightOnStack", at = @At("HEAD"), cancellable = true)
    private static void vbp$alwaysLevel(ItemStack stack, int light, CallbackInfoReturnable<ItemStack> cir) {
        if (ParityConfig.NATIVE_BLOCK_DETAILS.get()) {
            stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(LightBlock.LEVEL, light));
            cir.setReturnValue(stack);
        }
    }
}
