package com.coolfreeze23.vbparity.fui.mixin;

import com.coolfreeze23.vbparity.fui.NativeItemTooltips;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * FIN-ITEMS-03: native ChargedProjectiles.addToTooltip instead of 1.21.1's "Projectile: [first item]": every group of equal
 * projectiles ("Projectile: 3 x [Arrow]"), each with its own details indented in gray; hidden by tooltip_display.
 */
@Mixin(CrossbowItem.class)
public abstract class CrossbowItemTooltipMixin {
    @Inject(method = "appendHoverText", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeChargedProjectiles(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag, CallbackInfo ci) {
        if (NativeItemTooltips.on()) {
            ci.cancel();
            NativeItemTooltips.addChargedProjectiles(stack, context, lines);
        }
    }
}
