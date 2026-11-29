package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Trace E-NEW-10 (native_block_details): native SkullBlockEntity resets note_block_sound to null when the key is missing. */
@Mixin(SkullBlockEntity.class)
public abstract class SkullNbtMixin {
    @Shadow
    @Nullable
    private ResourceLocation noteBlockSound;

    @Inject(method = "loadAdditional", at = @At("HEAD"))
    private void vbp$clearMissing(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        if (!tag.contains("note_block_sound") && ParityConfig.NATIVE_BLOCK_DETAILS.get()) {
            this.noteBlockSound = null;
        }
    }
}
