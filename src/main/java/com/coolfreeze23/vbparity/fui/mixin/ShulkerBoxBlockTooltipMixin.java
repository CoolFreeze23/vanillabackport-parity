package com.coolfreeze23.vbparity.fui.mixin;

import com.coolfreeze23.vbparity.fui.NativeItemTooltips;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * FIN-ITEMS-04: native shulker boxes have no hover text of their own; their contents come from the container and
 * container_loot tooltip providers like any other item (ItemStackContainerTooltipMixin).
 */
@Mixin(ShulkerBoxBlock.class)
public abstract class ShulkerBoxBlockTooltipMixin {
    @Inject(method = "appendHoverText", at = @At("HEAD"), cancellable = true)
    private void vbp$noOwnContentLines(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag, CallbackInfo ci) {
        if (NativeItemTooltips.on()) {
            ci.cancel();
        }
    }
}
