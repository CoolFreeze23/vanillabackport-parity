package com.coolfreeze23.vbparity.systems.entity.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.entity.NativeEntityTypes;
import com.coolfreeze23.vbparity.systems.entity.NativeNbtKeys;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Marker;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * SYS-32: native entity NBT keys on load and save (see {@link NativeNbtKeys}), and the native per-entity {@code data}
 * compound (26.2 {@code Entity.customData}, kept and saved for every entity; 1.21.1 only had it on markers).
 * SYS-30: an old-type boat or potion loaded from NBT takes its native type.
 */
@Mixin(Entity.class)
public abstract class EntityNativeNbtMixin implements NativeNbtKeys.NativeNbtHolder, com.coolfreeze23.vbparity.sweep.sys.EntityCustomData {
    @Unique
    @Nullable
    private CompoundTag vbp$nativeSnapshot;
    @Unique
    private CompoundTag vbp$customData = new CompoundTag();

    @Override
    public CompoundTag vbp$customData() {
        return this.vbp$customData;
    }

    @Override
    public void vbp$setCustomData(CompoundTag data) {
        this.vbp$customData = data.copy();
    }

    @Override
    public @Nullable CompoundTag vbp$nativeSnapshot() {
        return this.vbp$nativeSnapshot;
    }

    @Override
    public void vbp$setNativeSnapshot(@Nullable CompoundTag snapshot) {
        this.vbp$nativeSnapshot = snapshot;
    }

    @ModifyVariable(method = "load", at = @At("HEAD"), argsOnly = true)
    private CompoundTag vbp$nativeKeys(CompoundTag tag) {
        return NativeNbtKeys.fixEntity((Entity) (Object) this, tag);
    }

    @Inject(method = "load", at = @At("TAIL"))
    private void vbp$afterLoad(CompoundTag tag, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (ParityConfig.NATIVE_NBT_KEYS.get() && !(self instanceof Marker)) {
            this.vbp$customData = tag.contains("data", Tag.TAG_COMPOUND) ? tag.getCompound("data").copy() : new CompoundTag();
        }
        NativeNbtKeys.afterEntityLoad(self, tag);
        NativeEntityTypes.remap(self);
    }

    @Inject(method = "saveWithoutId", at = @At("RETURN"))
    private void vbp$afterSave(CompoundTag tag, CallbackInfoReturnable<CompoundTag> cir) {
        Entity self = (Entity) (Object) this;
        if (ParityConfig.NATIVE_NBT_KEYS.get() && !(self instanceof Marker) && !this.vbp$customData.isEmpty()) {
            tag.put("data", this.vbp$customData.copy());
        }
        NativeNbtKeys.mirrorEntity(self, tag);
    }
}
