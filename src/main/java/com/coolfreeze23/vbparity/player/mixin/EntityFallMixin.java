package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * VP-MV01 step 1: the current game's Entity.checkFallDamage adds the landing tick's downward movement to the fall
 * distance before fallOn runs (not in water). 1.21.1 only adds it on airborne ticks, so every fall measures 0 to 3.9
 * blocks short. (1.21.1 resets the fall distance in water every tick, so the airborne branch needs no change.)
 */
@Mixin(Entity.class)
public abstract class EntityFallMixin {
    @Shadow
    public float fallDistance;

    @Shadow
    public abstract boolean isInWater();

    @Inject(method = "checkFallDamage", at = @At("HEAD"))
    private void vbp$countLandingTick(double y, boolean onGround, BlockState state, BlockPos pos, CallbackInfo ci) {
        if (onGround && y < 0.0 && !this.isInWater() && ParityConfig.NATIVE_FALL_DAMAGE.get()) {
            this.fallDistance -= (float) y;
        }
    }
}
