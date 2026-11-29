package com.coolfreeze23.vbparity.animals.bee.mixin;

import com.blackgear.vanillabackport.common.registries.entities.ModAttributes;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.animal.Parrot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * PAS-FA-18: native bees and parrots are omnidirectional air movers: on the ground their vertical drag is the air drag
 * 0.91, not the 1.21.1 FlyingAnimal {@code friction * 0.91}. Only touched while VB's friction and air-drag modifiers
 * are 1.0; {@code frictionAndDrag} is travel's f3, taken before the move (VB's own wrap on the same call already uses the air drag otherwise).
 */
@Mixin(LivingEntity.class)
public abstract class FlyingDragMixin {
    @WrapOperation(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;setDeltaMovement(DDD)V", ordinal = 3))
    private void vbp$omnidirectionalDrag(LivingEntity self, double x, double y, double z, Operation<Void> original,
                                         @Local(ordinal = 1) float frictionAndDrag) {
        if (ParityConfig.NATIVE_FLYING_DRAG.get() && (self instanceof Bee || self instanceof Parrot) && frictionAndDrag != 0.0F
            && vbp$value(self, ModAttributes.FRICTION_MODIFIER) == 1.0 && vbp$value(self, ModAttributes.AIR_DRAG_MODIFIER) == 1.0) {
            y = y / frictionAndDrag * 0.91F;
        }
        original.call(self, x, y, z);
    }

    @Unique
    private static double vbp$value(LivingEntity entity, Holder<Attribute> attribute) {
        AttributeInstance instance = entity.getAttribute(attribute);
        return instance != null ? instance.getValue() : 1.0;
    }
}
