package com.coolfreeze23.vbparity.fui.mixin;

import com.coolfreeze23.vbparity.fui.NativeItemTooltips;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.HangingEntityItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * FIN-ITEMS-05: native PaintingVariants registers wither, earth, wind, water and fire without an author, so their
 * painting item has no gray author line (1.21.1 shows "Mojang").
 */
@Mixin(HangingEntityItem.class)
public abstract class HangingEntityItemAuthorMixin {
    @Inject(method = "appendHoverText", at = @At("TAIL"))
    private void vbp$noAuthor(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag, CallbackInfo ci) {
        if (NativeItemTooltips.on()) {
            lines.removeIf(NativeItemTooltips::isRemovedAuthor);
        }
    }
}
