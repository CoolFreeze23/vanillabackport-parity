package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vblocks.NativeBlockTags;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.MinecartFurnace;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * VBLK-M02 + trace M-NEW-4: native MinecartFurnace.
 * <ul>
 * <li>interact / addFuel: only a successful refuel (#furnace_minecart_fuel, room for 3600) sets the push, to the
 * horizontal cart - player offset; clicking with anything else does not re-aim the cart.</li>
 * <li>applyNaturalSlowdown: the push keeps its length (no normalisation) and is re-aimed by projecting it on this
 * tick's motion (native calculateNewPushAlong), which keeps its sign and gives it a y part; 1.21.1 re-aimed it
 * along last tick's motion after the move (removed from moveAlongTrack).</li>
 * </ul>
 * PushX/PushZ are still the saved values, as native; the y part is not saved (native saves only x and z too).
 */
@Mixin(MinecartFurnace.class)
public abstract class MinecartFurnaceNativeMixin {
    @Shadow
    private int fuel;
    @Shadow
    public double xPush;
    @Shadow
    public double zPush;

    @Unique
    private double vbp$pushY;

    @Inject(method = "tick", at = @At("TAIL"))
    private void vbp$clearPushY(CallbackInfo ci) {
        if (this.xPush == 0.0 && this.zPush == 0.0) {
            this.vbp$pushY = 0.0;
        }
    }

    @Inject(method = "interact", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/player/Player;getItemInHand(Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/item/ItemStack;"),
        cancellable = true)
    private void vbp$nativeAddFuel(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        if (!ParityConfig.NATIVE_FURNACE_MINECART.get()) {
            return;
        }
        MinecartFurnace self = (MinecartFurnace) (Object) this;
        ItemStack stack = player.getItemInHand(hand);
        boolean fuelItem = stack.is(Items.COAL) || stack.is(Items.CHARCOAL) || stack.is(NativeBlockTags.FURNACE_MINECART_FUEL);
        if (fuelItem && this.fuel + 3600 <= 32000) {
            this.fuel += 3600;
            if (this.fuel > 0) {
                this.xPush = self.getX() - player.getX();
                this.zPush = self.getZ() - player.getZ();
                this.vbp$pushY = 0.0;
            }
            stack.consume(1, player);
        }
        cir.setReturnValue(InteractionResult.sidedSuccess(self.level().isClientSide));
    }

    @Inject(method = "moveAlongTrack", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/vehicle/AbstractMinecart;moveAlongTrack(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V",
        shift = At.Shift.AFTER), cancellable = true)
    private void vbp$noReaimAfterMove(BlockPos pos, BlockState state, CallbackInfo ci) {
        if (ParityConfig.NATIVE_FURNACE_MINECART.get()) {
            ci.cancel();
        }
    }

    @Inject(method = "applyNaturalSlowdown", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeSlowdown(CallbackInfo ci) {
        if (!ParityConfig.NATIVE_FURNACE_MINECART.get()) {
            return;
        }
        ci.cancel();
        MinecartFurnace self = (MinecartFurnace) (Object) this;
        Vec3 delta = self.getDeltaMovement();
        Vec3 push = new Vec3(this.xPush, this.vbp$pushY, this.zPush);
        Vec3 next;
        if (push.lengthSqr() > 1.0E-7) {
            if (push.horizontalDistanceSqr() > 1.0E-4 && delta.horizontalDistanceSqr() > 0.001) {
                // native Vec3.projectedOn(delta).normalize().scale(push.length())
                Vec3 projected = delta.scale(push.dot(delta) / delta.lengthSqr());
                push = projected.normalize().scale(push.length());
            }
            this.xPush = push.x;
            this.vbp$pushY = push.y;
            this.zPush = push.z;
            next = delta.multiply(0.8, 0.0, 0.8).add(push);
            if (self.isInWater()) {
                next = next.scale(0.1);
            }
        } else {
            next = delta.multiply(0.98, 0.0, 0.98);
        }
        // native AbstractMinecart.applyNaturalSlowdown (OldMinecartBehavior.getSlowdownFactor), as the 1.21.1 super call
        double factor = self.isVehicle() ? 0.997 : 0.96;
        next = next.multiply(factor, 0.0, factor);
        if (self.isInWater()) {
            next = next.scale(0.95F);
        }
        self.setDeltaMovement(next);
    }
}
