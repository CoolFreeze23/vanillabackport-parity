package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.world.level.storage.loot.LootParams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** DATA-A06: advancement reward loot is rolled with luck 0, as natively (NeoForge added the player's luck). */
@Mixin(AdvancementRewards.class)
public abstract class AdvancementRewardsLuckMixin {
    @WrapOperation(method = "grant", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/storage/loot/LootParams$Builder;withLuck(F)Lnet/minecraft/world/level/storage/loot/LootParams$Builder;"))
    private LootParams.Builder vbp$noLuck(LootParams.Builder builder, float luck, Operation<LootParams.Builder> original) {
        return ParityConfig.on(ParityConfig.NATIVE_REWARD_LUCK) ? builder : original.call(builder, luck);
    }
}
