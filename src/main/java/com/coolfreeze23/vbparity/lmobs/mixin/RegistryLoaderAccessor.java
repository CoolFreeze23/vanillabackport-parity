package com.coolfreeze23.vbparity.lmobs.mixin;

import net.minecraft.core.WritableRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The registry a {@code RegistryDataLoader.Loader} fills. */
@Mixin(targets = "net.minecraft.resources.RegistryDataLoader$Loader")
public interface RegistryLoaderAccessor {
    @Accessor("registry")
    WritableRegistry<?> vbp$registry();
}
