package com.coolfreeze23.vbparity.sweep.sys.mixin;

import com.coolfreeze23.vbparity.sweep.sys.BoatTypeCompat;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.advancements.critereon.EntityTypePredicate;
import net.minecraft.core.HolderSet;
import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link BoatTypeCompat}: an entity-type predicate (advancements, loot conditions, datapacks) naming an old shared type
 * also matches the per-wood types split from it. Native has no such ids, so a native pack is unaffected.
 */
@Mixin(EntityTypePredicate.class)
public abstract class EntityTypePredicateCompatMixin {
    @Shadow
    @Final
    private HolderSet<EntityType<?>> types;

    @ModifyReturnValue(method = "matches", at = @At("RETURN"))
    private boolean vbp$legacyFamily(boolean matched, EntityType<?> type) {
        if (matched || !BoatTypeCompat.on()) {
            return matched;
        }
        EntityType<?> legacy = BoatTypeCompat.legacyOf(type);
        return legacy != null && this.types.contains(legacy.builtInRegistryHolder());
    }
}
