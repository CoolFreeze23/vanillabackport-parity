package com.coolfreeze23.vbparity.wild.mixin;

import com.coolfreeze23.vbparity.wild.map.NativeMaps;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** WILD-12 / WILD-13: the cartography table's map slot (1.21.1 CartographyTableMenu$3) takes the native map items too. */
@Mixin(targets = "net.minecraft.world.inventory.CartographyTableMenu$3")
public abstract class CartographyMapSlotMixin {
    @ModifyReturnValue(method = "mayPlace", at = @At("RETURN"))
    private boolean vbp$nativeMapItems(boolean mayPlace, ItemStack stack) {
        return mayPlace || NativeMaps.isNativeMap(stack);
    }
}
