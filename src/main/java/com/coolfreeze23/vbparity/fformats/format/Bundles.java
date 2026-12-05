package com.coolfreeze23.vbparity.fformats.format;

import com.blackgear.vanillabackport.common.api.modules.bundle_ui.BundleFeatures;
import net.minecraft.world.item.ItemStack;

/** The selected bundle item, from VanillaBackport's bundle selection (the 1.21.1 bundle has none of its own). */
public final class Bundles {
    private Bundles() {
    }

    public static ItemStack selected(ItemStack bundle) {
        try {
            ItemStack selected = BundleFeatures.getSelectedItemStack(bundle);
            return selected == null ? ItemStack.EMPTY : selected;
        } catch (RuntimeException | LinkageError noSelection) {
            return ItemStack.EMPTY;
        }
    }
}
