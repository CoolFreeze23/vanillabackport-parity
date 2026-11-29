package com.coolfreeze23.vbparity.systems.component.mixin;

import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Native loom pattern slot: any item with {@code provides_banner_patterns} fits. */
@Mixin(targets = "net.minecraft.world.inventory.LoomMenu$5")
public abstract class LoomPatternSlotMixin {
    @ModifyReturnValue(method = "mayPlace", at = @At("RETURN"))
    private boolean vbp$providesPatterns(boolean original, ItemStack stack) {
        return original || NativeComponents.get(stack, NativeComponents.PROVIDES_BANNER_PATTERNS) != null;
    }
}
