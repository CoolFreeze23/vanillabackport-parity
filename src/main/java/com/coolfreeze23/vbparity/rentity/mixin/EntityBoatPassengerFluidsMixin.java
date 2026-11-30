package com.coolfreeze23.vbparity.rentity.mixin;

import com.coolfreeze23.vbparity.rentity.REntity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.fluids.FluidType;
import org.jetbrains.annotations.Nullable;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * RES-ENT-E08: native Entity.getFluidInteractionBox with AbstractBoat.modifyPassengerFluidInteractionBox. A passenger
 * of a boat that is not under water touches fluids with the part of its box above the boat (none when the boat's top is
 * at or above the passenger's): water and lava contact, currents, fall reset and eyes. 1.21.1 ignored every fluid for
 * such passengers.
 */
@Mixin(Entity.class)
public abstract class EntityBoatPassengerFluidsMixin {
    @Shadow
    protected boolean wasEyeInWater;
    @Shadow
    @Final
    private Set<TagKey<Fluid>> fluidOnEyes;
    @Shadow(remap = false)
    private FluidType forgeFluidTypeOnEyes;

    @Shadow
    @Nullable
    public abstract Entity getVehicle();

    @Shadow
    public abstract AABB getBoundingBox();

    @Shadow
    public abstract Level level();

    @Shadow
    public abstract boolean isEyeInFluid(TagKey<Fluid> fluidTag);

    @Shadow
    public abstract double getEyeY();

    @Shadow
    public abstract double getX();

    @Shadow
    public abstract double getZ();

    @Unique
    @Nullable
    private Boat vbp$dryBoat() {
        return REntity.on(ParityConfig.NATIVE_BOAT_PASSENGER_FLUIDS) && this.getVehicle() instanceof Boat boat && !boat.isUnderWater() ? boat : null;
    }

    /** Native modifyPassengerFluidInteractionBox for a boat that is not under water; null for no fluid contact. */
    @Unique
    @Nullable
    private static AABB vbp$passengerBox(Boat boat, AABB passengerBox) {
        AABB boatBox = boat.getBoundingBox();
        if (boatBox.maxY >= passengerBox.maxY) {
            return null;
        }
        return new AABB(passengerBox.minX, Math.max(passengerBox.minY, boatBox.maxY), passengerBox.minZ, passengerBox.maxX, passengerBox.maxY, passengerBox.maxZ);
    }

    @WrapOperation(method = "updateInWaterStateAndDoWaterCurrentPushing", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/vehicle/Boat;isUnderWater()Z"))
    private boolean vbp$noDryBoatSkip(Boat boat, Operation<Boolean> original) {
        return REntity.on(ParityConfig.NATIVE_BOAT_PASSENGER_FLUIDS) || original.call(boat);
    }

    @Inject(method = "updateFluidHeightAndDoFluidPushing()V", at = @At("HEAD"), cancellable = true)
    private void vbp$noFluidBelowBoatTop(CallbackInfo ci) {
        Boat boat = this.vbp$dryBoat();
        if (boat != null && vbp$passengerBox(boat, this.getBoundingBox().deflate(0.001)) == null) {
            ci.cancel();
        }
    }

    @ModifyVariable(method = "updateFluidHeightAndDoFluidPushing()V", at = @At("STORE"), ordinal = 0)
    private AABB vbp$aboveBoatBox(AABB box) {
        Boat boat = this.vbp$dryBoat();
        if (boat != null) {
            AABB modified = vbp$passengerBox(boat, box);
            return modified == null ? box : modified;
        }
        return box;
    }

    /** The fluid height is still measured from the passenger's own feet (native EntityFluidInteraction entityY). */
    @ModifyExpressionValue(method = "updateFluidHeightAndDoFluidPushing()V", at = @At(value = "FIELD", target = "Lnet/minecraft/world/phys/AABB;minY:D", opcode = Opcodes.GETFIELD, ordinal = 2))
    private double vbp$heightFromFeet(double minY) {
        return this.vbp$dryBoat() != null ? this.getBoundingBox().deflate(0.001).minY : minY;
    }

    @Inject(method = "updateFluidOnEyes", at = @At("HEAD"), cancellable = true)
    private void vbp$eyesAboveBoat(CallbackInfo ci) {
        Boat boat = this.vbp$dryBoat();
        if (boat == null) {
            return;
        }
        ci.cancel();
        this.wasEyeInWater = this.isEyeInFluid(FluidTags.WATER);
        this.fluidOnEyes.clear();
        this.forgeFluidTypeOnEyes = NeoForgeMod.EMPTY_TYPE.value();
        AABB box = vbp$passengerBox(boat, this.getBoundingBox().deflate(0.001));
        if (box == null) {
            return;
        }
        double eyeY = this.getEyeY();
        if (Mth.floor(eyeY) < Mth.floor(box.minY)) {
            return;
        }
        BlockPos pos = BlockPos.containing(this.getX(), eyeY, this.getZ());
        FluidState fluid = this.level().getFluidState(pos);
        double top = pos.getY() + fluid.getHeight(this.level(), pos);
        if (top > eyeY && top >= box.minY) {
            this.forgeFluidTypeOnEyes = fluid.getFluidType();
        }
    }
}
