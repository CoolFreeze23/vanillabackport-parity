package com.coolfreeze23.vbparity.village.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.GoToWantedItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * PAS-VB-08: native {@code GoToWantedItem} only walks to an item when the mob may pick up loot (villagers, piglins and
 * allays alike; piglins and allays report their own flag as natively).
 */
@Mixin(GoToWantedItem.class)
public abstract class GoToWantedItemMixin {
    @ModifyExpressionValue(method = "lambda$create$1", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/border/WorldBorder;isWithinBounds(Lnet/minecraft/core/BlockPos;)Z"))
    private static boolean vbp$canPickUpLoot(boolean original, @Local(argsOnly = true) LivingEntity body) {
        return original && (!ParityConfig.NATIVE_VILLAGER_LOOT_FLAG.get() || !(body instanceof Mob mob) || mob.canPickUpLoot());
    }
}
