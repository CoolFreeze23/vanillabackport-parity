package com.coolfreeze23.vbparity.systems.core.mixin;

import com.coolfreeze23.vbparity.systems.core.MobDimensions;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** SYS-06: bee and rabbit type dimensions (entity boxes, spawn boxes, summon checks) are the current game's. */
@Mixin(EntityType.class)
public abstract class EntityTypeDimensionsMixin {
    @ModifyReturnValue(method = "getDimensions", at = @At("RETURN"))
    private EntityDimensions vbp$nativeDimensions(EntityDimensions original) {
        EntityDimensions dims = MobDimensions.forType((EntityType<?>) (Object) this);
        return dims != null ? dims : original;
    }

    @ModifyReturnValue(method = "getWidth", at = @At("RETURN"))
    private float vbp$nativeWidth(float original) {
        EntityDimensions dims = MobDimensions.forType((EntityType<?>) (Object) this);
        return dims != null ? dims.width() : original;
    }

    @ModifyReturnValue(method = "getHeight", at = @At("RETURN"))
    private float vbp$nativeHeight(float original) {
        EntityDimensions dims = MobDimensions.forType((EntityType<?>) (Object) this);
        return dims != null ? dims.height() : original;
    }
}
