package com.coolfreeze23.vbparity.ldata.mixin;

import com.coolfreeze23.vbparity.ldata.RecipeNotifications;
import com.google.gson.JsonElement;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** DATA-R01 show_notification: the ids of recipes loaded with {@code show_notification: false} (see RecipeNotifications). */
@Mixin(RecipeManager.class)
public abstract class RecipeManagerNotificationsMixin implements RecipeNotifications.Holder {
    @Unique
    private Set<ResourceLocation> vbp$quietRecipes = Set.of();

    @Inject(method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V", at = @At("HEAD"))
    private void vbp$collectQuietRecipes(Map<ResourceLocation, JsonElement> recipes, ResourceManager resourceManager, ProfilerFiller profiler, CallbackInfo ci) {
        this.vbp$quietRecipes = RecipeNotifications.collect(recipes);
    }

    @Override
    public Set<ResourceLocation> vbp$quietRecipes() {
        return this.vbp$quietRecipes;
    }

    @Override
    public void vbp$setQuietRecipes(Set<ResourceLocation> ids) {
        this.vbp$quietRecipes = ids;
    }
}
