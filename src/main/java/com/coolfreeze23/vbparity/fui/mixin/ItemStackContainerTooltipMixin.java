package com.coolfreeze23.vbparity.fui.mixin;

import com.coolfreeze23.vbparity.fui.NativeItemTooltips;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * FIN-ITEMS-04: native ItemStack.addDetailsToTooltip runs the container_loot ("???????") and container (up to five
 * "%s x%s" lines and "and %s more...") providers for every stack, right after the item's own hover text. 1.21.1 only
 * draws them from ShulkerBoxBlock.appendHoverText. Placed at the first provider call after appendHoverText (jukebox).
 */
@Mixin(ItemStack.class)
public abstract class ItemStackContainerTooltipMixin {
    @WrapOperation(method = "getTooltipLines",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;addToTooltip(Lnet/minecraft/core/component/DataComponentType;Lnet/minecraft/world/item/Item$TooltipContext;Ljava/util/function/Consumer;Lnet/minecraft/world/item/TooltipFlag;)V",
            ordinal = 0))
    private void vbp$containerLines(ItemStack self, DataComponentType<?> type, Item.TooltipContext context, Consumer<Component> consumer,
                                    TooltipFlag flag, Operation<Void> original) {
        if (NativeItemTooltips.on() && !self.has(DataComponents.HIDE_ADDITIONAL_TOOLTIP)) {
            NativeItemTooltips.addContainerLines(self, consumer);
        }
        original.call(self, type, context, consumer, flag);
    }
}
