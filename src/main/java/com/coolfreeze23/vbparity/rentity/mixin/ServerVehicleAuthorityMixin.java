package com.coolfreeze23.vbparity.rentity.mixin;

import com.coolfreeze23.vbparity.rentity.VehicleAuthority;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * RES-ENT-E15 (server): a vehicle move packet that came with the client's on-ground flag is handled as the current
 * game does: the replayed move runs as a client-authoritative move (EntityClientAuthorityMoveMixin), then the vehicle
 * takes on-ground and fall damage from the client (setOnGroundWithMovement + doCheckFallDamage with the client's delta).
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerVehicleAuthorityMixin implements VehicleAuthority.State {
    @Shadow
    public ServerPlayer player;

    @Unique
    @Nullable
    private Boolean vbp$pendingVehicleOnGround;

    @Override
    public void vbp$setPendingVehicleOnGround(@Nullable Boolean onGround) {
        this.vbp$pendingVehicleOnGround = onGround;
    }

    @Nullable
    @Override
    public Boolean vbp$pendingVehicleOnGround() {
        return this.vbp$pendingVehicleOnGround;
    }

    /** The flag belongs to the move packet that follows it; it is used once. */
    @Inject(method = "handleMoveVehicle", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;getRootVehicle()Lnet/minecraft/world/entity/Entity;"))
    private void vbp$takeFlag(ServerboundMoveVehiclePacket packet, CallbackInfo ci, @Share("onGround") LocalRef<Boolean> onGround) {
        onGround.set(VehicleAuthority.on() ? this.vbp$pendingVehicleOnGround : null);
        this.vbp$pendingVehicleOnGround = null;
    }

    @WrapOperation(method = "handleMoveVehicle", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V"))
    private void vbp$clientAuthoritativeReplay(Entity vehicle, MoverType type, Vec3 movement, Operation<Void> original,
                                               @Share("onGround") LocalRef<Boolean> onGround) {
        if (onGround.get() != null) {
            VehicleAuthority.runClientMove(() -> original.call(vehicle, type, movement));
        } else {
            original.call(vehicle, type, movement);
        }
    }

    @Inject(method = "handleMoveVehicle", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;setKnownMovement(Lnet/minecraft/world/phys/Vec3;)V"))
    private void vbp$clientGroundAndFall(ServerboundMoveVehiclePacket packet, CallbackInfo ci, @Local Entity vehicle, @Local(ordinal = 0) Vec3 clientDelta,
                                         @Share("onGround") LocalRef<Boolean> onGround) {
        Boolean clientOnGround = onGround.get();
        if (clientOnGround == null) {
            return;
        }
        vehicle.setOnGroundWithMovement(clientOnGround, clientDelta);
        // native Entity.doCheckFallDamage
        if (!vehicle.touchingUnloadedChunk()) {
            EntityFallAccess access = (EntityFallAccess) vehicle;
            access.vbp$checkSupportingBlock(clientOnGround, clientDelta);
            BlockPos pos = vehicle.getOnPosLegacy();
            BlockState state = vehicle.level().getBlockState(pos);
            access.vbp$checkFallDamage(clientDelta.y, clientOnGround, state, pos);
        }
    }
}
