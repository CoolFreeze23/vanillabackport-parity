package com.coolfreeze23.vbparity.rentity.mixin;

import com.coolfreeze23.vbparity.rentity.MountEvents;
import com.coolfreeze23.vbparity.rentity.REntity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vblocks.InsidePathEntity;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PortalProcessor;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native Entity teleport, portal and riding rules:
 * <ul>
 * <li>RES-ENT-E04: /tp of a non-player entity (Entity.teleportTo with relatives) is native Entity.teleport: the entity
 * stops riding; the motion on every absolute axis becomes 0 (PositionMoveRotation.calculateAbsolute with Vec3.ZERO); to
 * another dimension its passengers are teleported with their offset and remount the new entity, which is removed from
 * the old level with removeAfterChangingDimensions (leash dropped).</li>
 * <li>RES-ENT-E05: spectators whose camera is the entity follow it to another dimension and are released
 * (teleportSpectators), for portals and for /tp.</li>
 * <li>RES-ENT-E06: a vehicle carrying a player who has not seen the credits cannot go from the End to the overworld
 * (native canTeleport).</li>
 * <li>RES-ENT-E13: several portal blocks in one tick: the first sets the entry position.</li>
 * <li>RES-ENT-E14: on the server nothing can ride an entity whose type is not saved.</li>
 * </ul>
 */
@Mixin(Entity.class)
public abstract class EntityTeleportNativeMixin {
    @Shadow
    public abstract Level level();

    @Shadow
    private void teleportPassengers() {
        throw new AssertionError();
    }

    @Shadow
    protected abstract void removeAfterChangingDimensions();

    @Unique
    private static boolean vbp$on() {
        return REntity.on(ParityConfig.NATIVE_ENTITY_TELEPORT);
    }

    @Inject(method = "teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDLjava/util/Set;FF)Z", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeTeleport(ServerLevel level, double x, double y, double z, Set<RelativeMovement> relatives, float yRot, float xRot,
                                    CallbackInfoReturnable<Boolean> cir) {
        Entity self = (Entity) (Object) this;
        if (self instanceof ServerPlayer || !vbp$on()) {
            return;
        }
        cir.setReturnValue(vbp$teleport(self, level, x, y, z, relatives, yRot, xRot) != null);
    }

    /** Native Entity.teleport for a non-player /tp target; the entity in the destination, or null. */
    @Unique
    private static Entity vbp$teleport(Entity self, ServerLevel level, double x, double y, double z, Set<RelativeMovement> relatives, float yRot, float xRot) {
        if (self instanceof ServerPlayer player) {
            player.teleportTo(level, x, y, z, relatives, yRot, xRot);
            return player;
        }
        float pitch = Mth.clamp(xRot, -90.0F, 90.0F);
        self.stopRiding();
        if (level == self.level()) {
            self.moveTo(x, y, z, yRot, pitch);
            ((EntityTeleportNativeMixin) (Object) self).teleportPassengers();
            self.setYHeadRot(yRot);
            vbp$zeroAbsoluteMotion(self, self.getDeltaMovement(), relatives);
            return self;
        }
        ServerLevel oldLevel = (ServerLevel) self.level();
        List<Entity> oldPassengers = self.getPassengers();
        List<Entity> newPassengers = new ArrayList<>(oldPassengers.size());
        self.ejectPassengers();
        for (Entity passenger : oldPassengers) {
            Vec3 offset = passenger.position().subtract(self.position());
            float passengerYRot = yRot + (passenger.getYRot() - self.getYRot());
            float passengerXRot = xRot + (passenger.getXRot() - self.getXRot());
            Entity moved = vbp$teleport(passenger, level, x + offset.x, y + offset.y, z + offset.z, Set.of(), passengerYRot, passengerXRot);
            if (moved != null) {
                newPassengers.add(moved);
            }
        }
        Entity created = self.getType().create(level);
        if (created == null) {
            return null;
        }
        created.restoreFrom(self);
        Vec3 motion = self.getDeltaMovement();
        created.moveTo(x, y, z, yRot, pitch);
        created.setYHeadRot(yRot);
        vbp$zeroAbsoluteMotion(created, motion, relatives);
        ((EntityTeleportNativeMixin) (Object) self).removeAfterChangingDimensions();
        level.addDuringTeleport(created);
        for (Entity passenger : newPassengers) {
            MountEvents.silently(() -> passenger.startRiding(created, true));
        }
        level.resetEmptyTime();
        vbp$spectatorsFollow(self, oldLevel, level, x, y, z, yRot, pitch);
        return created;
    }

    /** Native calculateAbsolute with a zero transition delta: an axis keeps its motion only while relative. */
    @Unique
    private static void vbp$zeroAbsoluteMotion(Entity entity, Vec3 motion, Set<RelativeMovement> relatives) {
        entity.setDeltaMovement(relatives.contains(RelativeMovement.X) ? motion.x : 0.0, relatives.contains(RelativeMovement.Y) ? motion.y : 0.0,
            relatives.contains(RelativeMovement.Z) ? motion.z : 0.0);
    }

    /** Native teleportSpectators: each spectator of the entity goes to the destination and gets its own camera back. */
    @Unique
    private static void vbp$spectatorsFollow(Entity entity, ServerLevel oldLevel, ServerLevel newLevel, double x, double y, double z, float yRot, float xRot) {
        for (ServerPlayer spectator : List.copyOf(oldLevel.players())) {
            if (spectator.getCamera() == entity) {
                spectator.teleportTo(newLevel, x, y, z, yRot, xRot);
                spectator.setCamera(null);
            }
        }
    }

    @Inject(method = "changeDimension", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/portal/DimensionTransition$PostDimensionTransition;onTransition(Lnet/minecraft/world/entity/Entity;)V"))
    private void vbp$portalSpectators(DimensionTransition transition, CallbackInfoReturnable<Entity> cir) {
        if (vbp$on() && this.level() instanceof ServerLevel oldLevel && transition.newLevel().dimension() != oldLevel.dimension()) {
            Entity self = (Entity) (Object) this;
            for (ServerPlayer spectator : List.copyOf(oldLevel.players())) {
                if (spectator.getCamera() == self) {
                    spectator.changeDimension(transition);
                    spectator.setCamera(null);
                }
            }
        }
    }

    @Inject(method = "canChangeDimensions", at = @At("HEAD"), cancellable = true)
    private void vbp$creditsBeforeEndExit(Level oldLevel, Level newLevel, CallbackInfoReturnable<Boolean> cir) {
        if (vbp$on() && oldLevel.dimension() == Level.END && newLevel.dimension() == Level.OVERWORLD) {
            for (Entity passenger : ((Entity) (Object) this).getPassengers()) {
                if (passenger instanceof ServerPlayer player && !player.seenCredits) {
                    cir.setReturnValue(false);
                    return;
                }
            }
        }
    }

    @WrapWithCondition(method = "setAsInsidePortal", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/PortalProcessor;updateEntryPosition(Lnet/minecraft/core/BlockPos;)V"))
    private boolean vbp$firstPortalBlockWins(PortalProcessor processor, BlockPos pos) {
        return !(InsidePathEntity.on() && processor.isInsidePortalThisTick());
    }

    @Inject(method = "startRiding(Lnet/minecraft/world/entity/Entity;Z)Z", at = @At("HEAD"), cancellable = true)
    private void vbp$onlySavedVehicles(Entity vehicle, boolean force, CallbackInfoReturnable<Boolean> cir) {
        if (vbp$on() && !this.level().isClientSide && !vehicle.getType().canSerialize()) {
            cir.setReturnValue(false);
        }
    }
}
