package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * VP-TH01 with ender pearls: the current game teleports the owner to the pearl's {@code oldPosition()} (where it was at
 * the start of the impact tick) while the portal particles are at the impact point. With the native throwable tick the
 * pearl is already at the impact point when it hits, so the teleport target is moved back to the old position (MISC-15's
 * rule, which relied on 1.21.1 hitting before the move).
 */
@Mixin(ThrownEnderpearl.class)
public abstract class ThrownEnderpearlTeleportMixin {
    @org.spongepowered.asm.mixin.Unique
    private Vec3 vbp$oldPosition() {
        Entity self = (Entity) (Object) this;
        return new Vec3(self.xOld, self.yOld, self.zOld);
    }

    @WrapOperation(method = "onHit", at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/event/EventHooks;onEnderPearlLand(Lnet/minecraft/server/level/ServerPlayer;DDDLnet/minecraft/world/entity/projectile/ThrownEnderpearl;FLnet/minecraft/world/phys/HitResult;)Lnet/neoforged/neoforge/event/entity/EntityTeleportEvent$EnderPearl;"))
    private EntityTeleportEvent.EnderPearl vbp$landAtOldPosition(ServerPlayer player, double x, double y, double z, ThrownEnderpearl pearl, float damage, HitResult hit,
                                                                Operation<EntityTeleportEvent.EnderPearl> original) {
        if (ParityConfig.NATIVE_THROWABLE_TICK.get()) {
            Vec3 old = this.vbp$oldPosition();
            return original.call(player, old.x, old.y, old.z, pearl, damage, hit);
        }
        return original.call(player, x, y, z, pearl, damage, hit);
    }

    @WrapOperation(method = "onHit", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/ThrownEnderpearl;position()Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 vbp$teleportPos(ThrownEnderpearl pearl, Operation<Vec3> original) {
        return ParityConfig.NATIVE_THROWABLE_TICK.get() ? this.vbp$oldPosition() : original.call(pearl);
    }
}
