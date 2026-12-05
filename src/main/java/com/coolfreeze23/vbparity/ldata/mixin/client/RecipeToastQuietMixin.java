package com.coolfreeze23.vbparity.ldata.mixin.client;

import com.coolfreeze23.vbparity.ldata.RecipeNotifications;
import net.minecraft.client.gui.components.toasts.RecipeToast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** DATA-R01 show_notification: no unlock toast for a recipe whose JSON says show_notification false (see RecipeNotifications). */
@Mixin(RecipeToast.class)
public abstract class RecipeToastQuietMixin {
    @Inject(method = "addOrUpdate(Lnet/minecraft/client/gui/components/toasts/ToastComponent;Lnet/minecraft/world/item/crafting/RecipeHolder;)V",
        at = @At("HEAD"), cancellable = true)
    private static void vbp$quietRecipe(ToastComponent toasts, RecipeHolder<?> recipe, CallbackInfo ci) {
        if (RecipeNotifications.suppressed(recipe.id())) {
            ci.cancel();
        }
    }
}
