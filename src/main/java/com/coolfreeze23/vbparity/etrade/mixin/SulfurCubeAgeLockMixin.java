package com.coolfreeze23.vbparity.etrade.mixin;

import com.blackgear.vanillabackport.common.level.entities.mob.monster.sulfur_cube.SulfurCube;
import com.coolfreeze23.vbparity.etrade.golden.AgeLock;
import com.coolfreeze23.vbparity.etrade.golden.AgeLockable;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * AI-SLF-D3: native SulfurCube.mobInteract feeds a baby only {@code if (this.isFood(heldItem) && this.canAgeUp())},
 * and the bucket keeps {@code age_locked}.
 */
@Mixin(SulfurCube.class)
public abstract class SulfurCubeAgeLockMixin {
    @ModifyExpressionValue(method = "mobInteract", require = 1, at = @At(value = "INVOKE",
        target = "Lcom/blackgear/vanillabackport/common/level/entities/mob/monster/sulfur_cube/SulfurCube;isFood(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean vbp$feedOnlyWhenCanAgeUp(boolean isFood) {
        return isFood && (!AgeLock.on() || AgeLock.canAgeUp((SulfurCube) (Object) this));
    }

    @Inject(method = "saveToBucketTag", at = @At("TAIL"))
    private void vbp$bucketAgeLocked(ItemStack stack, CallbackInfo ci) {
        boolean locked = AgeLock.isAgeLocked((SulfurCube) (Object) this);
        CustomData.update(DataComponents.BUCKET_ENTITY_DATA, stack, tag -> tag.putBoolean("age_locked", locked));
    }

    @Inject(method = "loadFromBucketTag", at = @At("TAIL"))
    private void vbp$unbucketAgeLocked(CompoundTag tag, CallbackInfo ci) {
        ((AgeLockable) this).vbp$setAgeLocked(tag.getBoolean("age_locked"));
    }
}
