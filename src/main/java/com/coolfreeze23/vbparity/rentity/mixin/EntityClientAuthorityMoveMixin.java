package com.coolfreeze23.vbparity.rentity.mixin;

import com.coolfreeze23.vbparity.rentity.VehicleAuthority;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * RES-ENT-E15: native Entity.move on an instance that is not authoritative (the server replaying a client-steered
 * vehicle): vertical collision flags and on-ground are updated only when the move had a vertical part, checkFallDamage
 * is not called, and there is no restitution (horizontal velocity zeroing, updateEntityAfterFallOn).
 */
@Mixin(Entity.class)
public abstract class EntityClientAuthorityMoveMixin {
    @Shadow
    public boolean verticalCollision;
    @Shadow
    public boolean verticalCollisionBelow;

    @Unique
    private boolean vbp$savedVerticalCollision;
    @Unique
    private boolean vbp$savedVerticalCollisionBelow;

    @Inject(method = "move", at = @At("HEAD"))
    private void vbp$saveVerticalFlags(MoverType type, Vec3 pos, CallbackInfo ci) {
        if (VehicleAuthority.clientMove()) {
            this.vbp$savedVerticalCollision = this.verticalCollision;
            this.vbp$savedVerticalCollisionBelow = this.verticalCollisionBelow;
        }
    }

    @WrapWithCondition(method = "move", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;setOnGroundWithMovement(ZLnet/minecraft/world/phys/Vec3;)V"))
    private boolean vbp$groundOnlyWhenMovedVertically(Entity self, boolean onGround, Vec3 movement, @Local(argsOnly = true) Vec3 delta) {
        if (VehicleAuthority.clientMove() && !(Math.abs(delta.y) > 0.0)) {
            this.verticalCollision = this.vbp$savedVerticalCollision;
            this.verticalCollisionBelow = this.vbp$savedVerticalCollisionBelow;
            return false;
        }
        return true;
    }

    @WrapWithCondition(method = "move", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/Entity;checkFallDamage(DZLnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)V"))
    private boolean vbp$noServerFallDamage(Entity self, double y, boolean onGround, BlockState state, BlockPos pos) {
        return !VehicleAuthority.clientMove();
    }

    @WrapWithCondition(method = "move", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;setDeltaMovement(DDD)V"))
    private boolean vbp$noHorizontalRestitution(Entity self, double x, double y, double z) {
        return !VehicleAuthority.clientMove();
    }

    @WrapWithCondition(method = "move", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/Block;updateEntityAfterFallOn(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/entity/Entity;)V"))
    private boolean vbp$noFallOnRestitution(Block block, BlockGetter level, Entity entity) {
        return !VehicleAuthority.clientMove();
    }
}
