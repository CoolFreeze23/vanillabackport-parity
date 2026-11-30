package com.coolfreeze23.vbparity.sweep.sys.mixin;

import com.coolfreeze23.vbparity.sweep.sys.BoatTypeCompat;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link BoatTypeCompat}: an old shared type ({@code EntityType.BOAT}, {@code CHEST_BOAT}, {@code POTION}, VB's custom
 * boats) used as an entity-type test still finds the per-wood entities split from it, so
 * {@code level.getEntities(EntityType.BOAT, box, filter)} keeps finding boats.
 */
@Mixin(EntityType.class)
public abstract class EntityTypeTryCastMixin {
    @ModifyReturnValue(method = "tryCast", at = @At("RETURN"))
    private Entity vbp$legacyFamily(Entity result, Entity entity) {
        if (result == null && entity != null && BoatTypeCompat.on() && BoatTypeCompat.legacyOf(entity.getType()) == (Object) this) {
            return entity;
        }
        return result;
    }
}
