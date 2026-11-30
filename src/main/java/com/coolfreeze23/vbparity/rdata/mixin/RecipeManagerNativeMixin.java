package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.rdata.NativeRecipeFormat;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.google.gson.JsonElement;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * DATA-R02: recipes are loaded in id order (path, then namespace: {@code ResourceLocation.compareTo} = native
 * {@code Identifier.compareTo}), so when several match, the smallest id wins, as native's {@code TreeMap}. 1.21.1 kept
 * the {@code HashMap} bucket order of the files. DATA-R01 (a, b): native recipe JSON is rewritten to the 1.21.1 syntax
 * before parsing, and {@code _}-prefixed files load. Runs after {@code RecipeManagerModernRecipesMixin}'s {@code @Inject}
 * on the same call, which mutates the map first.
 */
@Mixin(RecipeManager.class)
public abstract class RecipeManagerNativeMixin {
    @WrapOperation(method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
        at = @At(value = "INVOKE", target = "Ljava/util/Map;entrySet()Ljava/util/Set;", ordinal = 0))
    private Set<Map.Entry<ResourceLocation, JsonElement>> vbp$nativeOrderAndFormat(Map<ResourceLocation, JsonElement> recipes,
                                                                                   Operation<Set<Map.Entry<ResourceLocation, JsonElement>>> original) {
        Map<ResourceLocation, JsonElement> map = recipes;
        if (ParityConfig.on(ParityConfig.NATIVE_RECIPE_FORMAT)) {
            map = new LinkedHashMap<>();
            for (Map.Entry<ResourceLocation, JsonElement> entry : recipes.entrySet()) {
                map.put(entry.getKey(), NativeRecipeFormat.rewrite(entry.getValue()));
            }
        }
        if (ParityConfig.on(ParityConfig.NATIVE_RECIPE_ORDER)) {
            map = new TreeMap<>(map);
        }
        return map == recipes ? original.call(recipes) : map.entrySet();
    }

    @WrapOperation(method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
        at = @At(value = "INVOKE", target = "Ljava/lang/String;startsWith(Ljava/lang/String;)Z"))
    private boolean vbp$underscoreFilesLoad(String path, String prefix, Operation<Boolean> original) {
        return !ParityConfig.on(ParityConfig.NATIVE_RECIPE_FORMAT) && original.call(path, prefix);
    }
}
