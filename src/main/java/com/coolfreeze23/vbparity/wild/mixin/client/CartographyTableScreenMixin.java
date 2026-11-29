package com.coolfreeze23.vbparity.wild.mixin.client;

import com.coolfreeze23.vbparity.wild.map.NativeMaps;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CartographyTableScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * WILD-12 / WILD-13: native CartographyTableScreen shows the error icon (and no zoomed preview) for paper on a map that is
 * not in #extendable_maps. renderBg reads the map scale only for that paper test ({@code scale >= 4}), so a
 * non-extendable native map reads as fully zoomed out there.
 */
@Mixin(CartographyTableScreen.class)
public abstract class CartographyTableScreenMixin {
    @ModifyExpressionValue(
        method = "renderBg",
        at = @At(value = "FIELD", target = "Lnet/minecraft/world/level/saveddata/maps/MapItemSavedData;scale:B")
    )
    private byte vbp$notExtendable(byte scale) {
        return NativeMaps.notExtendable(((AbstractContainerScreen<?>) (Object) this).getMenu().getSlot(0).getItem()) ? 4 : scale;
    }
}
