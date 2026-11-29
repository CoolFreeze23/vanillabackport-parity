package com.coolfreeze23.vbparity.village.mixin;

import com.coolfreeze23.vbparity.village.VillageData;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * PAS-VB-12: native {@code SpawnEggItem.spawnOffspringFromSpawnEgg} applies the egg's components to the baby before
 * adding it ({@code applyComponentsFromItemStack}); for villagers and zombie villagers that is {@code villager/variant}.
 */
@Mixin(SpawnEggItem.class)
public abstract class SpawnEggOffspringVariantMixin {
    @WrapOperation(method = "spawnOffspringFromSpawnEgg", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntityWithPassengers(Lnet/minecraft/world/entity/Entity;)V"))
    private void vbp$variantOnBaby(ServerLevel level, Entity baby, Operation<Void> original, @Local(argsOnly = true) ItemStack stack) {
        VillageData.appendVariantConfig(e -> {
        }, stack).accept(baby);
        original.call(level, baby);
    }
}
