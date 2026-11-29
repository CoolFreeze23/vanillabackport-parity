package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.TheEndGatewayBlockEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Trace E-NEW-10 (native_block_details): native TheEndGatewayBlockEntity reads exit_portal as optional, null when missing. */
@Mixin(TheEndGatewayBlockEntity.class)
public abstract class GatewayNbtMixin {
    @Shadow
    @Nullable
    private BlockPos exitPortal;

    @Inject(method = "loadAdditional", at = @At("HEAD"))
    private void vbp$clearMissing(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        if (ParityConfig.NATIVE_BLOCK_DETAILS.get()) {
            this.exitPortal = null;
        }
    }
}
