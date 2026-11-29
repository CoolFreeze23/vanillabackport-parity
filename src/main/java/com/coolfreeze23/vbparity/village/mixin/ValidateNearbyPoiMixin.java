package com.coolfreeze23.vbparity.village.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.DebugPackets;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.ValidateNearbyPoi;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * PAS-VB-03: native {@code ValidateNearbyPoi} forgets an occupied bed but keeps its ticket while a villager sleeps in it
 * ({@code bedIsOccupiedByVillager}).
 */
@Mixin(ValidateNearbyPoi.class)
public abstract class ValidateNearbyPoiMixin {
    @Unique
    private static boolean vbp$keepTicket(ServerLevel poiLevel, BlockPos pos) {
        return ParityConfig.NATIVE_VILLAGER_BED_CLAIMS.get()
            && !poiLevel.getEntitiesOfClass(Villager.class, new AABB(pos), LivingEntity::isSleeping).isEmpty();
    }

    @WrapOperation(method = "lambda$create$0", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/ai/village/poi/PoiManager;release(Lnet/minecraft/core/BlockPos;)Z"))
    private static boolean vbp$keepSleepingVillagersBed(PoiManager manager, BlockPos pos, Operation<Boolean> original,
                                                        @Local(ordinal = 1) ServerLevel poiLevel) {
        return vbp$keepTicket(poiLevel, pos) ? false : original.call(manager, pos);
    }

    @WrapWithCondition(method = "lambda$create$0", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/network/protocol/game/DebugPackets;sendPoiTicketCountPacket(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;)V"))
    private static boolean vbp$noTicketUpdate(ServerLevel level, BlockPos pos, @Local(ordinal = 1) ServerLevel poiLevel) {
        return !vbp$keepTicket(poiLevel, pos);
    }
}
