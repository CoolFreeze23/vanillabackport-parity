package com.coolfreeze23.vbparity.engine.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * ENG-C08 (native_client_move_authority, off by default): on the client, an entity the client does not control keeps
 * its vertical flags and on-ground state on a purely horizontal move, keeps its velocity on a horizontal collision, skips
 * the fall check and the landing velocity change (native {@code isLocalInstanceAuthoritative} / {@code canSimulateMovement}).
 * (ENG-C03 no-physics collision reset and ENG-B07 boat passenger fluids are unified in EntityFireMoveNativeMixin and
 * EntityBoatPassengerFluidsMixin.)
 */
@Mixin(Entity.class)
public abstract class EntityEngineMixin {
    @Unique
    private static boolean vbp$nonAuthoritativeClient(Entity entity) {
        return entity.level().isClientSide() && !entity.isControlledByLocalInstance() && ParityConfig.on(ParityConfig.NATIVE_CLIENT_MOVE_AUTHORITY);
    }

    @WrapOperation(method = "move", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/Entity;verticalCollision:Z", opcode = Opcodes.PUTFIELD))
    private void vbp$keepVerticalCollision(Entity self, boolean value, Operation<Void> original, @Local(argsOnly = true) Vec3 delta) {
        if (!(delta.y == 0.0 && vbp$nonAuthoritativeClient(self))) {
            original.call(self, value);
        }
    }

    @WrapOperation(method = "move", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/Entity;verticalCollisionBelow:Z", opcode = Opcodes.PUTFIELD))
    private void vbp$keepVerticalCollisionBelow(Entity self, boolean value, Operation<Void> original, @Local(argsOnly = true) Vec3 delta) {
        if (!(delta.y == 0.0 && vbp$nonAuthoritativeClient(self))) {
            original.call(self, value);
        }
    }

    @WrapWithCondition(method = "move", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;setOnGroundWithMovement(ZLnet/minecraft/world/phys/Vec3;)V"))
    private boolean vbp$keepOnGround(Entity self, boolean onGround, Vec3 movement, @Local(argsOnly = true) Vec3 delta) {
        return !(delta.y == 0.0 && vbp$nonAuthoritativeClient(self));
    }

    @WrapWithCondition(method = "move", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;checkFallDamage(DZLnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)V"))
    private boolean vbp$authoritativeFallCheck(Entity self, double y, boolean onGround, BlockState state, BlockPos pos) {
        return !vbp$nonAuthoritativeClient(self);
    }

    @WrapWithCondition(method = "move", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;setDeltaMovement(DDD)V"))
    private boolean vbp$authoritativeWallStop(Entity self, double x, double y, double z) {
        return !vbp$nonAuthoritativeClient(self);
    }

    @WrapWithCondition(method = "move", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;updateEntityAfterFallOn(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/entity/Entity;)V"))
    private boolean vbp$authoritativeLanding(Block block, BlockGetter level, Entity entity) {
        return !vbp$nonAuthoritativeClient(entity);
    }
}
