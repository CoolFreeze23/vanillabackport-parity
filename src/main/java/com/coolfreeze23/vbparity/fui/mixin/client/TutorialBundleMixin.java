package com.coolfreeze23.vbparity.fui.mixin.client;

import com.coolfreeze23.vbparity.fui.FuiSwitches;
import net.minecraft.client.tutorial.Tutorial;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** FIN-CLIENTUI-04: native Tutorial.onInventoryAction is empty (no bundle tutorial, no "Use a Bundle" toast). */
@Mixin(Tutorial.class)
public abstract class TutorialBundleMixin {
    @Inject(method = "onInventoryAction", at = @At("HEAD"), cancellable = true)
    private void vbp$noBundleTutorial(ItemStack carried, ItemStack slotted, ClickAction action, CallbackInfo ci) {
        if (FuiSwitches.screens()) {
            ci.cancel();
        }
    }
}
