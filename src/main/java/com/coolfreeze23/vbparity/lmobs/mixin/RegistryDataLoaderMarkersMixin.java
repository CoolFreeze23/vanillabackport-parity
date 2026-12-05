package com.coolfreeze23.vbparity.lmobs.mixin;

import com.coolfreeze23.vbparity.lmobs.TimeMarkerValidation;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Map;
import net.minecraft.resources.RegistryDataLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * SYS-22: native {@code Timeline.validateRegistry} runs after the registries are loaded and frozen; a time marker defined
 * twice for one clock is a loading error, so the datapack (or the world) does not load.
 */
@Mixin(RegistryDataLoader.class)
public abstract class RegistryDataLoaderMarkersMixin {
    @WrapOperation(method = "load(Lnet/minecraft/resources/RegistryDataLoader$LoadingFunction;Lnet/minecraft/core/RegistryAccess;Ljava/util/List;)Lnet/minecraft/core/RegistryAccess$Frozen;",
            at = @At(value = "INVOKE", target = "Ljava/util/Map;isEmpty()Z"))
    private static boolean vbp$validateTimeMarkers(Map<Object, Exception> loadingErrors, Operation<Boolean> original) {
        TimeMarkerValidation.validateTracked(loadingErrors);
        return original.call(loadingErrors);
    }
}
