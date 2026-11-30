package com.coolfreeze23.vbparity.sweep.mobs.mixin;

import com.coolfreeze23.vbparity.animals.ground.ShearingLoot;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Native {@code SnowGolem.shear}: the pumpkin comes from {@code shearing/snow_golem} (a carved pumpkin, its own random
 * sequence), each rolled stack spawned at eye height.
 */
@Mixin(SnowGolem.class)
public abstract class SnowGolemShearLootMixin {
    @WrapOperation(method = "shear", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/animal/SnowGolem;spawnAtLocation(Lnet/minecraft/world/item/ItemStack;F)Lnet/minecraft/world/entity/item/ItemEntity;"))
    private ItemEntity vbp$shearingTable(SnowGolem self, ItemStack stack, float offset, Operation<ItemEntity> original) {
        if (!ParityConfig.on(ParityConfig.NATIVE_SHEARING_LOOT) || !(self.level() instanceof ServerLevel level)) {
            return original.call(self, stack, offset);
        }
        ItemEntity last = null;
        for (ItemStack drop : ShearingLoot.shearing(level, self, ShearingLoot.key("minecraft", "shearing/snow_golem"))) {
            last = original.call(self, drop, offset);
        }
        return last;
    }
}
