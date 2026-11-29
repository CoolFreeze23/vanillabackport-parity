package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.vblocks.InsidePathEntity;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * VBLK-X01: native moved the lava damage of Entity.baseTick into LavaFluid's inside effect (CLEAR_FREEZE,
 * LAVA_IGNITE, lavaHurt) and the water fire-clear of the water-state update into WaterFluid's EXTINGUISH, both applied
 * by applyEffectsFromBlocks. The 1.21.1 calls are skipped. Modded NeoForge fluid types keep their own handling.
 */
@Mixin(Entity.class)
public abstract class EntityFluidEffectsMixin {
    @WrapWithCondition(method = "baseTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;lavaHurt()V"))
    private boolean vbp$noBaseTickLava(Entity self) {
        return !InsidePathEntity.on();
    }

    @WrapWithCondition(method = "updateInWaterStateAndDoWaterCurrentPushing", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;clearFire()V"))
    private boolean vbp$noWaterStateClearFire(Entity self) {
        return !InsidePathEntity.on();
    }
}
