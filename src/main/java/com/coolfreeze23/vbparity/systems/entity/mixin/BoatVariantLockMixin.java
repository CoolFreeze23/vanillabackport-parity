package com.coolfreeze23.vbparity.systems.entity.mixin;

import com.coolfreeze23.vbparity.systems.entity.NativeEntityTypes;
import net.minecraft.world.entity.vehicle.Boat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** SYS-30: a native per-wood boat type has no variant; its wood is fixed by the type (a saved {@code Type} is ignored). */
@Mixin(Boat.class)
public abstract class BoatVariantLockMixin {
    @ModifyVariable(method = "setVariant(Lnet/minecraft/world/entity/vehicle/Boat$Type;)V", at = @At("HEAD"), argsOnly = true)
    private Boat.Type vbp$fixedWood(Boat.Type variant) {
        Boat.Type fixed = NativeEntityTypes.fixedWood(((Boat) (Object) this).getType());
        return fixed != null ? fixed : variant;
    }
}
