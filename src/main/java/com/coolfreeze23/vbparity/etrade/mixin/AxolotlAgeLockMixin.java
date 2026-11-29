package com.coolfreeze23.vbparity.etrade.mixin;

import com.coolfreeze23.vbparity.etrade.golden.AgeLock;
import com.coolfreeze23.vbparity.etrade.golden.AgeLockable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Native Axolotl bucket data keeps {@code AgeLocked}. */
@Mixin(Axolotl.class)
public abstract class AxolotlAgeLockMixin {
    @Inject(method = "saveToBucketTag", at = @At("TAIL"))
    private void vbp$bucketAgeLocked(ItemStack stack, CallbackInfo ci) {
        boolean locked = AgeLock.isAgeLocked((Axolotl) (Object) this);
        CustomData.update(DataComponents.BUCKET_ENTITY_DATA, stack, tag -> tag.putBoolean("AgeLocked", locked));
    }

    @Inject(method = "loadFromBucketTag", at = @At("TAIL"))
    private void vbp$unbucketAgeLocked(CompoundTag tag, CallbackInfo ci) {
        ((AgeLockable) this).vbp$setAgeLocked(tag.getBoolean("AgeLocked"));
    }
}
