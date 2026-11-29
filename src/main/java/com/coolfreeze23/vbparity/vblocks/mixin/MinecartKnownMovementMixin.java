package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Trace M-NEW-1: native AbstractMinecart.getKnownMovement -> OldMinecartBehavior.getKnownMovement clamps x and z to
 * +-0.4 (NaN gives zero). A rider's projectiles inherit this (ServerPlayer.getKnownMovement of a passenger).
 */
@Mixin(Entity.class)
public abstract class MinecartKnownMovementMixin {
    @ModifyReturnValue(method = "getKnownMovement", at = @At("RETURN"))
    private Vec3 vbp$clampCart(Vec3 movement) {
        if ((Object) this instanceof AbstractMinecart && ParityConfig.NATIVE_MINECART_PHYSICS.get()) {
            if (Double.isNaN(movement.x) || Double.isNaN(movement.y) || Double.isNaN(movement.z)) {
                return Vec3.ZERO;
            }
            return new Vec3(Mth.clamp(movement.x, -0.4, 0.4), movement.y, Mth.clamp(movement.z, -0.4, 0.4));
        }
        return movement;
    }
}
