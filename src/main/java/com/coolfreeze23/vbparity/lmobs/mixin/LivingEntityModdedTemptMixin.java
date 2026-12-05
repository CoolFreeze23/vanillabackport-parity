package com.coolfreeze23.vbparity.lmobs.mixin;

import com.coolfreeze23.vbparity.lmobs.ModdedTemptRange;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** SYS-19: an animal from another mod gets the native {@code tempt_range} (see {@link ModdedTemptRange}). */
@Mixin(LivingEntity.class)
public abstract class LivingEntityModdedTemptMixin {
    @WrapOperation(method = "<init>", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/ai/attributes/DefaultAttributes;getSupplier(Lnet/minecraft/world/entity/EntityType;)Lnet/minecraft/world/entity/ai/attributes/AttributeSupplier;"))
    private AttributeSupplier vbp$moddedTemptRange(EntityType<? extends LivingEntity> type, Operation<AttributeSupplier> original) {
        return ModdedTemptRange.supplierFor((LivingEntity) (Object) this, type, original.call(type));
    }
}
