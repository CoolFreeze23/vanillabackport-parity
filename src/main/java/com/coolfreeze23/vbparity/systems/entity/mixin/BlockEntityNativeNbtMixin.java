package com.coolfreeze23.vbparity.systems.entity.mixin;

import com.coolfreeze23.vbparity.systems.entity.NativeNbtKeys;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** SYS-32: native block-entity NBT keys on load and save (see {@link NativeNbtKeys}). */
@Mixin(BlockEntity.class)
public abstract class BlockEntityNativeNbtMixin implements NativeNbtKeys.NativeNbtHolder {
    @Unique
    @Nullable
    private CompoundTag vbp$nativeSnapshot;

    @Override
    public @Nullable CompoundTag vbp$nativeSnapshot() {
        return this.vbp$nativeSnapshot;
    }

    @Override
    public void vbp$setNativeSnapshot(@Nullable CompoundTag snapshot) {
        this.vbp$nativeSnapshot = snapshot;
    }

    @ModifyVariable(method = {"loadWithComponents", "loadCustomOnly"}, at = @At("HEAD"), argsOnly = true)
    private CompoundTag vbp$nativeKeys(CompoundTag tag) {
        return NativeNbtKeys.fixBlockEntity((BlockEntity) (Object) this, tag);
    }

    @Inject(method = {"loadWithComponents", "loadCustomOnly"}, at = @At("TAIL"))
    private void vbp$afterLoad(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        NativeNbtKeys.afterBlockEntityLoad((BlockEntity) (Object) this, tag);
    }

    @ModifyReturnValue(method = {"saveWithoutMetadata", "saveCustomOnly"}, at = @At("RETURN"))
    private CompoundTag vbp$mirror(CompoundTag tag) {
        NativeNbtKeys.mirrorBlockEntity((BlockEntity) (Object) this, tag);
        return tag;
    }
}
