package com.coolfreeze23.vbparity.rentity.mixin;

import com.coolfreeze23.vbparity.rentity.REntity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native Entity fire, freeze, no-physics move and pitch rules:
 * <ul>
 * <li>RES-ENT-E02: getFireImmuneTicks is 0 (players keep their own 20), so an unburnt entity rests at 0 fire ticks and a
 * lightning strike (thunderHit adds 1) no longer ignites it for 8 seconds.</li>
 * <li>RES-ENT-E07: a no-physics move clears horizontalCollision, verticalCollision, verticalCollisionBelow and
 * minorHorizontalCollision.</li>
 * <li>RES-ENT-E09: igniting clears the freeze ticks (clearFreeze); baseTick no longer thaws a burning entity with level
 * event 1009.</li>
 * <li>RES-ENT-E11: the extinguish fizz is played on the server with level.playSound (silent entities too), and
 * extinguishFire (water potions) tests isOnFire() now, not the flag from the last move.</li>
 * <li>RES-ENT-E12: setXRot wraps and clamps the pitch to [-90, 90].</li>
 * </ul>
 */
@Mixin(Entity.class)
public abstract class EntityFireMoveNativeMixin {
    @Shadow
    public boolean horizontalCollision;
    @Shadow
    public boolean verticalCollision;
    @Shadow
    public boolean verticalCollisionBelow;
    @Shadow
    public boolean minorHorizontalCollision;
    @Shadow
    public boolean noPhysics;
    @Shadow
    @org.spongepowered.asm.mixin.Final
    protected RandomSource random;

    @Shadow
    public abstract Level level();

    @Shadow
    public abstract void setTicksFrozen(int ticks);

    @Shadow
    public abstract boolean isOnFire();

    @Shadow
    public abstract double getX();

    @Shadow
    public abstract double getY();

    @Shadow
    public abstract double getZ();

    @Shadow
    public abstract SoundSource getSoundSource();

    @Inject(method = "getFireImmuneTicks", at = @At("HEAD"), cancellable = true)
    private void vbp$noFireImmuneTicks(CallbackInfoReturnable<Integer> cir) {
        if (!((Object) this instanceof Player) && REntity.on(ParityConfig.NATIVE_FIRE_IMMUNE_TICKS)) {
            cir.setReturnValue(0);
        }
    }

    @Inject(method = "move", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;setPos(DDD)V", ordinal = 0, shift = At.Shift.AFTER))
    private void vbp$noPhysicsClearsCollisions(MoverType type, Vec3 pos, CallbackInfo ci) {
        if (this.noPhysics && ParityConfig.nativeNoPhysicsCollisionReset()) {
            this.horizontalCollision = false;
            this.verticalCollision = false;
            this.verticalCollisionBelow = false;
            this.minorHorizontalCollision = false;
        }
    }

    @Inject(method = "igniteForTicks", at = @At("TAIL"))
    private void vbp$igniteClearsFreeze(int ticks, CallbackInfo ci) {
        if (REntity.on(ParityConfig.NATIVE_FIRE_CONTACT)) {
            this.setTicksFrozen(0);
        }
    }

    @WrapWithCondition(method = "baseTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;setTicksFrozen(I)V"))
    private boolean vbp$noBurningThaw(Entity self, int ticks) {
        return !REntity.on(ParityConfig.NATIVE_FIRE_CONTACT);
    }

    @WrapWithCondition(method = "baseTick", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;levelEvent(Lnet/minecraft/world/entity/player/Player;ILnet/minecraft/core/BlockPos;I)V"))
    private boolean vbp$noThawEvent(Level level, Player player, int type, BlockPos pos, int data) {
        return !REntity.on(ParityConfig.NATIVE_FIRE_CONTACT);
    }

    @Inject(method = "playEntityOnFireExtinguishedSound", at = @At("HEAD"), cancellable = true)
    private void vbp$serverFizz(CallbackInfo ci) {
        if (REntity.on(ParityConfig.NATIVE_FIRE_SOUNDS)) {
            ci.cancel();
            if (!this.level().isClientSide) {
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.GENERIC_EXTINGUISH_FIRE, this.getSoundSource(), 0.7F,
                    1.6F + (this.random.nextFloat() - this.random.nextFloat()) * 0.4F);
            }
        }
    }

    @ModifyExpressionValue(method = "extinguishFire", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/Entity;wasOnFire:Z", opcode = Opcodes.GETFIELD))
    private boolean vbp$burningNow(boolean wasOnFire) {
        return REntity.on(ParityConfig.NATIVE_FIRE_SOUNDS) ? this.isOnFire() : wasOnFire;
    }

    @ModifyVariable(method = "setXRot", at = @At("HEAD"), argsOnly = true)
    private float vbp$clampPitch(float xRot) {
        return Float.isFinite(xRot) && REntity.on(ParityConfig.NATIVE_ROTATION_CLAMP) ? Math.clamp(xRot % 360.0F, -90.0F, 90.0F) : xRot;
    }
}
