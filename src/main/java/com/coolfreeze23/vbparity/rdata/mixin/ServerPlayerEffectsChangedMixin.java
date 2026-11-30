package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.rdata.EffectBatchAccess;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.advancements.critereon.EffectsChangedTrigger;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** DATA-A08: no per-effect {@code effects_changed} while a batch removal runs (see {@link EffectsChangedBatchMixin}). */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerEffectsChangedMixin {
    @WrapWithCondition(method = "onEffectRemoved", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/advancements/critereon/EffectsChangedTrigger;trigger(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/entity/Entity;)V"))
    private boolean vbp$notInBatch(EffectsChangedTrigger trigger, ServerPlayer player, @Nullable Entity source) {
        return !EffectBatchAccess.inBatch(player);
    }
}
