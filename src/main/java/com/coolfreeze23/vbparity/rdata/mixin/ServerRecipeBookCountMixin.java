package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.misc.TransmuteRecipe;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import net.minecraft.stats.ServerRecipeBook;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * DATA-R04: {@code addRecipes} / {@code removeRecipes} return the number of recipe-book displays added or removed, as
 * native (the {@code /recipe} result): one per recipe, except a transmute recipe, which has one display per material
 * count ({@code map_cloning}: 8).
 */
@Mixin(ServerRecipeBook.class)
public abstract class ServerRecipeBookCountMixin {
    @Unique
    private static int vbp$extraDisplays(RecipeHolder<?> holder) {
        return holder.value() instanceof TransmuteRecipe transmute
            ? Math.max(0, transmute.maxMaterialCount() - transmute.minMaterialCount()) : 0;
    }

    @Inject(method = "addRecipes", at = @At(value = "INVOKE", target = "Lnet/minecraft/stats/ServerRecipeBook;add(Lnet/minecraft/resources/ResourceLocation;)V"))
    private void vbp$countAdded(CallbackInfoReturnable<Integer> cir, @Local RecipeHolder<?> holder, @Share("extra") LocalIntRef extra) {
        extra.set(extra.get() + vbp$extraDisplays(holder));
    }

    @ModifyReturnValue(method = "addRecipes", at = @At("RETURN"))
    private int vbp$addedDisplays(int count, @Share("extra") LocalIntRef extra) {
        return ParityConfig.on(ParityConfig.NATIVE_RECIPE_COMMAND_COUNT) ? count + extra.get() : count;
    }

    @Inject(method = "removeRecipes", at = @At(value = "INVOKE", target = "Lnet/minecraft/stats/ServerRecipeBook;remove(Lnet/minecraft/resources/ResourceLocation;)V"))
    private void vbp$countRemoved(CallbackInfoReturnable<Integer> cir, @Local RecipeHolder<?> holder, @Share("extra") LocalIntRef extra) {
        extra.set(extra.get() + vbp$extraDisplays(holder));
    }

    @ModifyReturnValue(method = "removeRecipes", at = @At("RETURN"))
    private int vbp$removedDisplays(int count, @Share("extra") LocalIntRef extra) {
        return ParityConfig.on(ParityConfig.NATIVE_RECIPE_COMMAND_COUNT) ? count + extra.get() : count;
    }
}
