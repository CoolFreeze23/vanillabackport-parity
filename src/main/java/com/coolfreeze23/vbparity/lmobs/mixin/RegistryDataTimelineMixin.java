package com.coolfreeze23.vbparity.lmobs.mixin;

import com.coolfreeze23.vbparity.lmobs.TimeMarkerValidation;
import com.mojang.serialization.Lifecycle;
import java.util.Map;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** SYS-22: remembers the timeline registry of a registry load, so its time markers can be checked once it is filled. */
@Mixin(targets = "net.minecraft.resources.RegistryDataLoader$RegistryData")
public abstract class RegistryDataTimelineMixin {
    @Inject(method = "create", at = @At("RETURN"))
    private void vbp$trackTimelines(Lifecycle lifecycle, Map<ResourceKey<?>, Exception> loadingErrors, CallbackInfoReturnable<?> cir) {
        TimeMarkerValidation.track(((RegistryLoaderAccessor) cir.getReturnValue()).vbp$registry(), loadingErrors);
    }
}
