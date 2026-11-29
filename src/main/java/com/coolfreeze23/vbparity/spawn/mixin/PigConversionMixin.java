package com.coolfreeze23.vbparity.spawn.mixin;

import com.coolfreeze23.vbparity.spawn.NativeConversion;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Native lightning on a pig converts with {@code ConversionParams.single(this, false, true)}, then runs
 * {@code zp.populateDefaultEquipmentSlots(pig.getRandom(), difficulty at the pig)}: the zombified piglin equipment
 * roll (with VB's 1 in 20 golden spear), not a fixed golden sword.
 */
@Mixin(Pig.class)
public abstract class PigConversionMixin {
    @WrapOperation(method = "thunderHit", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/monster/ZombifiedPiglin;setItemSlot(Lnet/minecraft/world/entity/EquipmentSlot;Lnet/minecraft/world/item/ItemStack;)V"))
    private void vbp$nativeEquipment(ZombifiedPiglin zombified, EquipmentSlot slot, ItemStack stack, Operation<Void> original) {
        if (NativeConversion.enabled()) {
            Pig pig = (Pig) (Object) this;
            ((ConversionMobAccessor) zombified).vbp$populateDefaultEquipmentSlots(pig.getRandom(), pig.level().getCurrentDifficultyAt(pig.blockPosition()));
        } else {
            original.call(zombified, slot, stack);
        }
    }

    @WrapOperation(method = "thunderHit", at = @At(value = "INVOKE",
        target = "Lnet/neoforged/neoforge/event/EventHooks;onLivingConvert(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/LivingEntity;)V"))
    private void vbp$nativeConversion(LivingEntity from, LivingEntity to, Operation<Void> original) {
        if (NativeConversion.enabled() && from instanceof Mob mob && to instanceof Mob converted) {
            NativeConversion.single(mob, converted, false, true);
        }
        original.call(from, to);
    }
}
