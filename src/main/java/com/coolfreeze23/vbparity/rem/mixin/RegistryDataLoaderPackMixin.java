package com.coolfreeze23.vbparity.rem.mixin;

import com.coolfreeze23.vbparity.rem.worldgen.PackDensityFunctions;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.serialization.Decoder;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.WritableRegistry;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.Resource;
import org.spongepowered.asm.mixin.Mixin;

/** FIN-WORLDGEN-03: marks registry elements read from a datapack (a pack that is not a known pack) while they decode. */
@Mixin(RegistryDataLoader.class)
public abstract class RegistryDataLoaderPackMixin {
    @WrapMethod(method = "loadElementFromResource")
    private static void vbp$markDatapack(WritableRegistry<?> registry, Decoder<?> codec, RegistryOps<?> ops, ResourceKey<?> key, Resource resource,
                                         RegistrationInfo info, Operation<Void> original) {
        boolean previous = PackDensityFunctions.enter(resource.knownPackInfo().isEmpty());
        try {
            original.call(registry, codec, ops, key, resource, info);
        } finally {
            PackDensityFunctions.exit(previous);
        }
    }
}
