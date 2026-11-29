package com.coolfreeze23.vbparity.systems.entity.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.entity.NativeLocks;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.LockCode;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * SYS-32: the native {@code lock} item predicate on containers and beacons. A name-only predicate is the 1.21.1
 * {@code Lock} string (translated by NativeNbtKeys); any other predicate is kept on the lock code and tested as native
 * {@code LockCode.unlocksWith} does ({@code predicate.test(stack)}), and saved back as {@code lock}.
 */
@Mixin(LockCode.class)
public abstract class LockCodeNativeMixin implements NativeLocks.PredicateLock {
    @Unique
    @Nullable
    private ItemPredicate vbp$predicate;
    @Unique
    @Nullable
    private Tag vbp$predicateTag;

    @Override
    public @Nullable ItemPredicate vbp$predicate() {
        return this.vbp$predicate;
    }

    @Override
    public void vbp$setPredicate(ItemPredicate predicate, Tag tag) {
        this.vbp$predicate = predicate;
        this.vbp$predicateTag = tag;
    }

    @Inject(method = "unlocksWith", at = @At("HEAD"), cancellable = true)
    private void vbp$testPredicate(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (this.vbp$predicate != null) {
            cir.setReturnValue(this.vbp$predicate.test(stack));
        }
    }

    @Inject(method = "addToTag", at = @At("HEAD"), cancellable = true)
    private void vbp$savePredicate(CompoundTag tag, CallbackInfo ci) {
        if (this.vbp$predicateTag != null) {
            tag.put("lock", this.vbp$predicateTag.copy());
            ci.cancel();
        }
    }

    @ModifyReturnValue(method = "fromTag", at = @At("RETURN"))
    private static LockCode vbp$readPredicate(LockCode original, CompoundTag tag) {
        if (original.key().isEmpty() && ParityConfig.NATIVE_NBT_KEYS.get() && tag.contains("lock", Tag.TAG_COMPOUND)) {
            return NativeLocks.predicateLock(tag.getCompound("lock"), original);
        }
        return original;
    }
}
