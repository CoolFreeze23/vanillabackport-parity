package com.coolfreeze23.vbparity.systems.component.mixin;

import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import com.coolfreeze23.vbparity.systems.component.type.VariantComponents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.TropicalFish;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native {@code saveToBucketTag}: axolotl buckets get {@code axolotl/variant}, tropical fish buckets get the three
 * {@code tropical_fish/*} components (the 1.21.1 bucket data stays too, so the bucket still loads without this mod).
 */
@Mixin({Axolotl.class, TropicalFish.class})
public abstract class BucketComponentsMixin {
    @Inject(method = "saveToBucketTag", at = @At("TAIL"))
    private void vbp$bucketComponents(ItemStack bucket, CallbackInfo ci) {
        if (!NativeComponents.on()) {
            return;
        }
        Entity self = (Entity) (Object) this;
        if (self instanceof Axolotl) {
            VariantComponents.copyTo(bucket, self, VariantComponents.AXOLOTL_VARIANT);
        } else {
            VariantComponents.copyTo(bucket, self, VariantComponents.TROPICAL_FISH_PATTERN);
            VariantComponents.copyTo(bucket, self, VariantComponents.TROPICAL_FISH_BASE_COLOR);
            VariantComponents.copyTo(bucket, self, VariantComponents.TROPICAL_FISH_PATTERN_COLOR);
        }
    }
}
