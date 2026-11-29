package com.coolfreeze23.vbparity.animals.ground.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * PAS-FA-15: native rabbit jumps: the stroll speed (0.6) still hops 0.5 up a wall or rising path, standing jumps get
 * lift, the jump state lasts 15 ticks, and the panic landing delay is 3.
 */
@Mixin(Rabbit.class)
public abstract class RabbitHopsMixin extends Animal {
    protected RabbitHopsMixin(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    @ModifyArg(method = "getJumpPower", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/Animal;getJumpPower(F)F"), index = 0)
    private float vbp$nativeJumpPower(float legacy) {
        if (!ParityConfig.NATIVE_RABBIT_HOPS.get()) {
            return legacy;
        }
        float power = 0.3F;
        if (this.moveControl.getSpeedModifier() <= 0.6) {
            power = 0.2F;
        }
        Path path = this.navigation.getPath();
        if (path != null && !path.isDone()) {
            Vec3 next = path.getNextEntityPos(this);
            if (next.y > this.getY() + 0.5) {
                power = 0.5F;
            }
        }
        if (this.horizontalCollision || this.jumping && this.moveControl.getWantedY() > this.getY() + 0.5) {
            power = 0.5F;
        }
        return power / 0.42F;
    }

    @ModifyArg(method = "jumpFromGround", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/Rabbit;moveRelative(FLnet/minecraft/world/phys/Vec3;)V"), index = 1)
    private Vec3 vbp$standingLift(Vec3 legacy) {
        return ParityConfig.NATIVE_RABBIT_HOPS.get() ? new Vec3(0.0, this.isBaby() ? 0.5 : 1.5, 1.0) : legacy;
    }

    @ModifyConstant(method = {"startJumping", "handleEntityEvent"}, constant = @Constant(intValue = 10))
    private int vbp$jumpDuration(int ticks) {
        return ParityConfig.NATIVE_RABBIT_HOPS.get() ? 15 : ticks;
    }

    @ModifyConstant(method = "setLandingDelay", constant = @Constant(intValue = 1))
    private int vbp$panicLandingDelay(int ticks) {
        return ParityConfig.NATIVE_RABBIT_HOPS.get() ? 3 : ticks;
    }
}
