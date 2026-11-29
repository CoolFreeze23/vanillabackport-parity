package com.coolfreeze23.vbparity.undead.mixin;

import com.coolfreeze23.vbparity.animals.ground.NativeBabyDimensions;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** HOS-Z09: the native baby zombified piglin box (0.49 x 0.98, eye 0.78, seat 0.1875). */
@Mixin(ZombifiedPiglin.class)
public abstract class ZombifiedPiglinBabyMixin {
    @Inject(method = "getDefaultDimensions", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeBaby(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
        EntityDimensions dimensions = NativeBabyDimensions.of((ZombifiedPiglin) (Object) this);
        if (dimensions != null) {
            cir.setReturnValue(dimensions);
        }
    }
}
