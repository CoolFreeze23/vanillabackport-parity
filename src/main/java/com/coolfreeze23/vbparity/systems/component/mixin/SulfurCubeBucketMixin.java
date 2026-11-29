package com.coolfreeze23.vbparity.systems.component.mixin;

import com.blackgear.vanillabackport.common.level.entities.mob.monster.sulfur_cube.SulfurCube;
import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import com.coolfreeze23.vbparity.systems.component.type.SulfurCubeContent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Native {@code SulfurCube.saveToBucketTag}: the bucket gets {@code sulfur_cube_content} with the held block. */
@Mixin(SulfurCube.class)
public abstract class SulfurCubeBucketMixin {
    @Inject(method = "saveToBucketTag", at = @At("TAIL"))
    private void vbp$sulfurCubeContent(ItemStack bucket, CallbackInfo ci) {
        if (!NativeComponents.on() || NativeComponents.active(NativeComponents.SULFUR_CUBE_CONTENT) == null) {
            return;
        }
        ItemStack held = ((SulfurCube) (Object) this).getContainedBlock();
        if (!held.isEmpty()) {
            bucket.set(NativeComponents.SULFUR_CUBE_CONTENT, SulfurCubeContent.ofNonEmpty(held));
        }
    }
}
