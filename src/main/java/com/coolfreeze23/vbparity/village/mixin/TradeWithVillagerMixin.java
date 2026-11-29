package com.coolfreeze23.vbparity.village.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.ai.behavior.TradeWithVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * PAS-VB-01: native {@code TradeWithVillager.tick} throws half of the wheat when the thrower is a farmer with more than
 * 32 (1.21.1 checked the target's profession).
 */
@Mixin(TradeWithVillager.class)
public abstract class TradeWithVillagerMixin {
    @WrapOperation(method = "tick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/npc/Villager;J)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/npc/Villager;getVillagerData()Lnet/minecraft/world/entity/npc/VillagerData;",
            ordinal = 1))
    private VillagerData vbp$throwerIsFarmer(Villager target, Operation<VillagerData> original, @Local(argsOnly = true) Villager owner) {
        return ParityConfig.NATIVE_VILLAGER_WHEAT_SHARING.get() ? owner.getVillagerData() : original.call(target);
    }
}
