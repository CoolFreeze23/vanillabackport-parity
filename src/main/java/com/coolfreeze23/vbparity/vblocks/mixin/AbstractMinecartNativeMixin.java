package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vblocks.VBlocks;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native AbstractMinecart + OldMinecartBehavior details.
 * <ul>
 * <li>VBLK-M01: the rider's push comes from the move keys (ServerPlayer.getLastClientMoveIntent) and adds intent x 0.001
 * while the cart is below 0.1 b/t; 1.21.1 added a tenth of the rider entity's own motion. The passenger motion read
 * returns intent x 0.01, the 1.0E-4 threshold becomes 0 (native: intent length &gt; 0) and the existing x 0.1 makes
 * the 0.001.</li>
 * <li>Trace M-NEW-5 (native_minecart_physics): native runs stepOn (OldMinecartBehavior applyEffectsFromBlocks) a second
 * time per tick after the rail or off-rail move; 1.21.1 only in move().</li>
 * <li>Trace M-NEW-10 (native_minecart_physics): double speed caps (0.4 / 0.2 / furnace 0.4 x 0.5, 0.2 x 0.75) instead
 * of the float 0.4f etc., and the push / pick-up branch at a squared speed &gt;= 0.01.</li>
 * <li>Trace M-NEW-6 (native_minecart_details): FlippedRotation and HasTicked are saved.</li>
 * </ul>
 */
@Mixin(AbstractMinecart.class)
public abstract class AbstractMinecartNativeMixin {
    @Shadow
    private boolean flipped;

    @Shadow
    @Nullable
    private Float maxSpeedAirLateral;

    @Shadow
    protected abstract double getMaxSpeed();

    @WrapOperation(method = "moveAlongTrack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getDeltaMovement()Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 vbp$riderIntent(Entity entity, Operation<Vec3> original) {
        if (ParityConfig.NATIVE_MINECART_RIDER_PUSH.get() && entity instanceof ServerPlayer player
            && ((AbstractMinecart) (Object) this).getFirstPassenger() == player) {
            return VBlocks.moveIntent(player).scale(0.01);
        }
        return original.call(entity);
    }

    @ModifyConstant(method = "moveAlongTrack", constant = @Constant(doubleValue = 1.0E-4))
    private double vbp$anyIntent(double threshold) {
        return ParityConfig.NATIVE_MINECART_RIDER_PUSH.get() && ((AbstractMinecart) (Object) this).getFirstPassenger() instanceof ServerPlayer ? 0.0 : threshold;
    }

    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/vehicle/AbstractMinecart;checkInsideBlocks()V"))
    private void vbp$secondStepOn(CallbackInfo ci) {
        AbstractMinecart self = (AbstractMinecart) (Object) this;
        if (ParityConfig.NATIVE_MINECART_PHYSICS.get() && !com.coolfreeze23.vbparity.vblocks.InsidePathEntity.on() && !self.isRemoved() && self.onGround()) {
            BlockPos pos = self.getOnPosLegacy();
            BlockState state = self.level().getBlockState(pos);
            state.getBlock().stepOn(self.level(), pos, state, self);
        }
    }

    @ModifyReturnValue(method = "getMaxSpeedWithRail", at = @At("RETURN"))
    private double vbp$doubleRailCap(double speed) {
        if (!ParityConfig.NATIVE_MINECART_PHYSICS.get()) {
            return speed;
        }
        if (speed == (double) 0.4F) {
            return 0.4;
        }
        if (speed == (double) 0.2F) {
            return 0.2;
        }
        if (speed == (double) 0.15F) {
            return 0.2 * 0.75;
        }
        return speed;
    }

    @ModifyVariable(method = "comeOffTrack", at = @At("STORE"), ordinal = 0)
    private double vbp$doubleAirCap(double cap) {
        AbstractMinecart self = (AbstractMinecart) (Object) this;
        if (ParityConfig.NATIVE_MINECART_PHYSICS.get() && !self.onGround() && this.maxSpeedAirLateral == null) {
            return this.getMaxSpeed();
        }
        return cap;
    }

    @ModifyConstant(method = "tick", constant = @Constant(doubleValue = 0.01))
    private double vbp$pushAtOrAbove(double threshold) {
        return ParityConfig.NATIVE_MINECART_PHYSICS.get() ? Math.nextDown(0.01) : threshold;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void vbp$saveFlags(CompoundTag tag, CallbackInfo ci) {
        if (ParityConfig.NATIVE_MINECART_DETAILS.get()) {
            tag.putBoolean("FlippedRotation", this.flipped);
            tag.putBoolean("HasTicked", ((EntityFirstTickAccessor) this).vbp$firstTick());
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void vbp$loadFlags(CompoundTag tag, CallbackInfo ci) {
        if (ParityConfig.NATIVE_MINECART_DETAILS.get()) {
            this.flipped = tag.getBoolean("FlippedRotation");
            // native getBooleanOr("HasTicked", false)
            ((EntityFirstTickAccessor) this).vbp$setFirstTick(tag.getBoolean("HasTicked"));
        }
    }
}
