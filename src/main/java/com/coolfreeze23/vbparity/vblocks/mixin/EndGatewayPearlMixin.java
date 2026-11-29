package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.level.block.EndGatewayBlock;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Trace D-NEW-3: native EndGatewayBlock.getPortalDestination sends an ender pearl with motion zero and rotation 0 / 0
 * (1.21.1: motion (0, -1, 0) and the pearl's own rotation). Other entities are unchanged.
 */
@Mixin(EndGatewayBlock.class)
public abstract class EndGatewayPearlMixin {
    @Inject(method = "calculateExitMovement", at = @At("HEAD"), cancellable = true)
    private static void vbp$pearlAtRest(Entity entity, CallbackInfoReturnable<Vec3> cir) {
        if (entity instanceof ThrownEnderpearl && ParityConfig.NATIVE_END_GATEWAY_PEARL.get()) {
            cir.setReturnValue(Vec3.ZERO);
        }
    }

    @ModifyArg(method = "getPortalDestination", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/portal/DimensionTransition;<init>(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;FFLnet/minecraft/world/level/portal/DimensionTransition$PostDimensionTransition;)V"),
        index = 3)
    private float vbp$pearlYaw(float yRot, @Local(argsOnly = true) Entity entity) {
        return entity instanceof ThrownEnderpearl && ParityConfig.NATIVE_END_GATEWAY_PEARL.get() ? 0.0F : yRot;
    }

    @ModifyArg(method = "getPortalDestination", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/portal/DimensionTransition;<init>(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;FFLnet/minecraft/world/level/portal/DimensionTransition$PostDimensionTransition;)V"),
        index = 4)
    private float vbp$pearlPitch(float xRot, @Local(argsOnly = true) Entity entity) {
        return entity instanceof ThrownEnderpearl && ParityConfig.NATIVE_END_GATEWAY_PEARL.get() ? 0.0F : xRot;
    }
}
