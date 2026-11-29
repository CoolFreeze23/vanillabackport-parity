package com.coolfreeze23.vbparity.animals.ground.mixin;

import com.coolfreeze23.vbparity.animals.ground.ShearingLoot;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * PAS-DS-09: the mushrooms come from shearing/mooshroom; the whole roll is spawned on the first pass of the 5-pass loop
 * at the same height (getY(1.0)) with no pickup delay, and the later passes spawn nothing.
 */
@Mixin(MushroomCow.class)
public abstract class MooshroomShearLootMixin {
    @WrapOperation(method = "shear", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/MushroomCow;spawnAtLocation(Lnet/minecraft/world/item/ItemStack;F)Lnet/minecraft/world/entity/item/ItemEntity;"))
    private ItemEntity vbp$shearingTable(MushroomCow self, ItemStack stack, float offset, Operation<ItemEntity> original, @Local(ordinal = 0) int pass) {
        if (!ParityConfig.NATIVE_SHEARING_LOOT.get() || !(self.level() instanceof ServerLevel level)) {
            return original.call(self, stack, offset);
        }
        if (pass == 0) {
            for (ItemStack drop : ShearingLoot.shearing(level, self, ShearingLoot.SHEAR_MOOSHROOM)) {
                for (int i = 0; i < drop.getCount(); i++) {
                    ItemEntity item = original.call(self, drop.copyWithCount(1), offset);
                    if (item != null) {
                        item.setNoPickUpDelay();
                    }
                }
            }
        }
        return null;
    }
}
