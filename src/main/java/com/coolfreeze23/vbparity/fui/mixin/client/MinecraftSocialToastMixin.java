package com.coolfreeze23.vbparity.fui.mixin.client;

import com.coolfreeze23.vbparity.fui.FuiSwitches;
import com.coolfreeze23.vbparity.fui.client.TimedTutorialToast;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.TutorialToast;
import net.minecraft.client.tutorial.Tutorial;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * FIN-CLIENTUI-05 (c): native Gui.addSocialInteractionsToast shows the toast with timeToDisplayMs 8000 (progress and
 * hiding by the toast's own visible time); 1.21.1 runs it as a 160-tick tutorial timed toast.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftSocialToastMixin {
    @WrapOperation(method = "tick",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/tutorial/Tutorial;addTimedToast(Lnet/minecraft/client/gui/components/toasts/TutorialToast;I)V"))
    private void vbp$timedSocialToast(Tutorial tutorial, TutorialToast toast, int durationTicks, Operation<Void> original) {
        if (!FuiSwitches.screens()) {
            original.call(tutorial, toast, durationTicks);
            return;
        }
        ((TimedTutorialToast) toast).vbp$setTimeToDisplayMs(8000);
        ((Minecraft) (Object) this).getToasts().addToast(toast);
    }
}
