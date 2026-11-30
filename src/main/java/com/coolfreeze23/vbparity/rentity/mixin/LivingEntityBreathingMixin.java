package com.coolfreeze23.vbparity.rentity.mixin;

import com.blackgear.vanillabackport.common.registries.entities.ModMobEffects;
import com.coolfreeze23.vbparity.rentity.REntity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * RES-ENT-L01 / L02: native LivingEntity.baseTick air handling, server side only. NeoForge's onLivingBreathe evaluates
 * decreaseAirSupply every tick (one entity-random draw on land with Respiration) and draws 24 numbers for the bubble
 * particles of each drowning hit on the server; it also freezes the air under Water Breathing, Conduit Power, creative
 * and with the eyes in lava. Natively the server draws only while losing air under water, sends entity event 67 for the
 * bubbles (makeDrownParticles on the client), and refills +4 a tick unless Breath of the Nautilus alone keeps the air.
 * While native_breathing is on, NeoForge's LivingBreatheEvent / LivingDrownEvent are not fired.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityBreathingMixin extends Entity {
    protected LivingEntityBreathingMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Shadow
    protected abstract int decreaseAirSupply(int currentAir);

    @Shadow
    protected abstract int increaseAirSupply(int currentAir);

    @Unique
    private static boolean vbp$on() {
        return REntity.on(ParityConfig.NATIVE_BREATHING);
    }

    /** The argument of the NeoForge hook: no random draw (the native block below makes the real call). */
    @WrapOperation(method = "baseTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;decreaseAirSupply(I)I", ordinal = 0))
    private int vbp$noHookDraw(LivingEntity self, int air, Operation<Integer> original) {
        return vbp$on() ? air : original.call(self, air);
    }

    @WrapOperation(method = "baseTick", at = @At(value = "INVOKE",
        target = "Lnet/neoforged/neoforge/common/CommonHooks;onLivingBreathe(Lnet/minecraft/world/entity/LivingEntity;II)V"))
    private void vbp$nativeBreathing(LivingEntity self, int consume, int refill, Operation<Void> original) {
        if (!vbp$on()) {
            original.call(self, consume, refill);
            return;
        }
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        if (this.isEyeInFluid(FluidTags.WATER)
            && !level.getBlockState(BlockPos.containing(this.getX(), this.getEyeY(), this.getZ())).is(Blocks.BUBBLE_COLUMN)) {
            boolean canDrownInWater = !self.canBreatheUnderwater() && !MobEffectUtil.hasWaterBreathing(self)
                && !((Object) this instanceof Player player && player.getAbilities().invulnerable);
            if (canDrownInWater) {
                self.setAirSupply(this.decreaseAirSupply(self.getAirSupply()));
                if (self.getAirSupply() <= -20) {
                    self.setAirSupply(0);
                    level.broadcastEntityEvent(this, (byte) 67);
                    self.hurt(this.damageSources().drown(), 2.0F);
                }
            } else if (self.getAirSupply() < self.getMaxAirSupply() && vbp$effectsRefillAir(self)) {
                self.setAirSupply(this.increaseAirSupply(self.getAirSupply()));
            }
            if (this.isPassenger() && this.getVehicle() != null && this.getVehicle().dismountsUnderwater()) {
                this.stopRiding();
            }
        } else if (self.getAirSupply() < self.getMaxAirSupply()) {
            self.setAirSupply(this.increaseAirSupply(self.getAirSupply()));
        }
    }

    /** Native MobEffectUtil.shouldEffectsRefillAirsupply. */
    @Unique
    private static boolean vbp$effectsRefillAir(LivingEntity self) {
        return !self.hasEffect(ModMobEffects.BREATH_OF_THE_NAUTILUS) || self.hasEffect(MobEffects.WATER_BREATHING) || self.hasEffect(MobEffects.CONDUIT_POWER);
    }

    /** Native entity event 67: makeDrownParticles. */
    @Inject(method = "handleEntityEvent", at = @At("HEAD"), cancellable = true)
    private void vbp$drownParticles(byte id, CallbackInfo ci) {
        if (id == 67 && vbp$on()) {
            Vec3 movement = this.getDeltaMovement();
            for (int i = 0; i < 8; i++) {
                double offsetX = this.random.triangle(0.0, 1.0);
                double offsetY = this.random.triangle(0.0, 1.0);
                double offsetZ = this.random.triangle(0.0, 1.0);
                this.level().addParticle(ParticleTypes.BUBBLE, this.getX() + offsetX, this.getY() + offsetY, this.getZ() + offsetZ,
                    movement.x, movement.y, movement.z);
            }
            ci.cancel();
        }
    }
}
