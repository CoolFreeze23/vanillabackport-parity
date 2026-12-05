package com.coolfreeze23.vbparity.fdata.mixin;

import com.coolfreeze23.vbparity.fdata.format.NativePackMetadata;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.repository.Pack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** FIN-SERVER-22. pack.mcmeta in the current game's format (see NativePackMetadata); 1.21.1-only metadata is read as before. */
@Mixin(Pack.class)
public abstract class PackNativeMetadataMixin {
    @Inject(method = "readPackMetadata", at = @At("HEAD"), cancellable = true)
    private static void vbp$nativeMetadata(PackLocationInfo location, Pack.ResourcesSupplier resources, int version,
                                           CallbackInfoReturnable<Pack.Metadata> cir) {
        NativePackMetadata.Result result = NativePackMetadata.read(location, resources, version);
        if (result.handled()) {
            cir.setReturnValue(result.metadata());
        }
    }
}
