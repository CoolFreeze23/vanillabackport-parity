package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.gameevent.GameEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Trace A-NEW-5: native AbstractBoat.onAboveBubbleColumn: the splash sound, splash particle and SPLASH game event
 * come together, 1 time in 100 and only when the boat is not under water (1.21.1: a particle every tick, the sound
 * and game event 1 in 20).
 */
@Mixin(Boat.class)
public abstract class BoatBubbleColumnMixin {
    @Shadow
    private boolean isAboveBubbleColumn;

    @Shadow
    private boolean bubbleColumnDirectionIsDown;

    @Shadow
    private int getBubbleTime() {
        throw new AssertionError();
    }

    @Shadow
    private void setBubbleTime(int time) {
        throw new AssertionError();
    }

    @Inject(method = "onAboveBubbleCol", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeSplash(boolean downwards, CallbackInfo ci) {
        if (!ParityConfig.NATIVE_BUBBLE_COLUMNS.get()) {
            return;
        }
        ci.cancel();
        Boat self = (Boat) (Object) this;
        if (!self.level().isClientSide) {
            this.isAboveBubbleColumn = true;
            this.bubbleColumnDirectionIsDown = downwards;
            if (this.getBubbleTime() == 0) {
                this.setBubbleTime(60);
            }
        }
        if (!self.isUnderWater() && self.getRandom().nextInt(100) == 0) {
            self.level().playLocalSound(self.getX(), self.getY(), self.getZ(), ((EntitySplashInvoker) self).vbp$getSwimSplashSound(), self.getSoundSource(),
                1.0F, 0.8F + 0.4F * self.getRandom().nextFloat(), false);
            self.level().addParticle(ParticleTypes.SPLASH, self.getX() + self.getRandom().nextFloat(), self.getY() + 0.7,
                self.getZ() + self.getRandom().nextFloat(), 0.0, 0.0, 0.0);
            self.gameEvent(GameEvent.SPLASH, self.getControllingPassenger());
        }
    }
}
