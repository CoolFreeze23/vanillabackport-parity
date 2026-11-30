package com.coolfreeze23.vbparity.sweep.sys.mixin;

import com.coolfreeze23.vbparity.sweep.sys.VillagerDataFinalized;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.npc.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native ZombieVillager.finishConversion: the cured villager takes the zombie villager's finalized flag before its
 * finalizeSpawn (which NeoForge routes through EventHooks.finalizeMobSpawn, so this hooks the data copy before it).
 */
@Mixin(ZombieVillager.class)
public abstract class ZombieVillagerCureFinalizedMixin {
    @Inject(method = "finishConversion", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/npc/Villager;setVillagerData(Lnet/minecraft/world/entity/npc/VillagerData;)V", shift = At.Shift.AFTER))
    private void vbp$copyFinalized(ServerLevel level, CallbackInfo ci, @Local Villager villager) {
        ((VillagerDataFinalized) villager).vbp$setVillagerDataFinalized(((VillagerDataFinalized) this).vbp$villagerDataFinalized());
    }
}
