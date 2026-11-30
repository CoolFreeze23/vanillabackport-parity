package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.rdata.NativeWorldgenFormat;
import com.google.gson.JsonElement;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** DATA-F05: native configured-feature JSON is rewritten to the 1.21.1 fields before decoding ({@link NativeWorldgenFormat}). */
@Mixin(RegistryDataLoader.class)
public abstract class RegistryDataLoaderFormatMixin {
    @ModifyExpressionValue(method = "loadElementFromResource", at = @At(value = "INVOKE",
        target = "Lcom/google/gson/JsonParser;parseReader(Ljava/io/Reader;)Lcom/google/gson/JsonElement;"))
    private static JsonElement vbp$nativeFormat(JsonElement json, @Local(argsOnly = true) ResourceKey<?> key) {
        return key.isFor(Registries.CONFIGURED_FEATURE) ? NativeWorldgenFormat.rewriteConfiguredFeature(json) : json;
    }
}
