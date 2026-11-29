package com.coolfreeze23.vbparity.animals.water.mixin;

import com.coolfreeze23.vbparity.animals.water.WaterBaby;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * PAS-GW-04: native baby squid (and glow squid) dimensions and the baby ink offset.
 * PAS-GW-10: native squid swimming sets the stroke velocity only during the stroke and otherwise lets it decay by 0.9.
 * PAS-GW-16 (c): native squid do not reseed their random from the entity id.
 */
@Mixin(Squid.class)
public abstract class SquidMixin extends WaterAnimal {
    @Shadow
    public float tentacleMovement;
    @Shadow
    private float tx;
    @Shadow
    private float ty;
    @Shadow
    private float tz;

    protected SquidMixin(EntityType<? extends WaterAnimal> type, Level level) {
        super(type, level);
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return this.isBaby() ? WaterBaby.SQUID_BABY : super.getDefaultDimensions(pose);
    }

    @Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;setSeed(J)V"))
    private void vbp$noIdSeed(RandomSource random, long seed) {
        if (!ParityConfig.NATIVE_MOB_RNG_SOURCES.get()) {
            random.setSeed(seed);
        }
    }

    /**
     * Native Squid.aiStep in water: {@code tentacleScale > 0.75} sets the movement vector; the rest of the first half of
     * the stroke leaves the velocity alone; the second half scales it by 0.9.
     */
    @Redirect(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/Squid;setDeltaMovement(DDD)V", ordinal = 0))
    private void vbp$nativeSwim(Squid self, double x, double y, double z) {
        if (!ParityConfig.NATIVE_SQUID_SWIM.get()) {
            self.setDeltaMovement(x, y, z);
            return;
        }
        if (this.tentacleMovement < (float) Math.PI) {
            float tentacleScale = this.tentacleMovement / (float) Math.PI;
            if ((double) tentacleScale > 0.75) {
                self.setDeltaMovement(this.tx, this.ty, this.tz);
            }
        } else {
            self.setDeltaMovement(self.getDeltaMovement().scale(0.9));
        }
    }

    /** Native {@code inkPosOffsetScale = isBaby() ? 0.1F : 0.3F}. */
    @ModifyConstant(method = "spawnInk", constant = @Constant(doubleValue = 0.3, ordinal = 2))
    private double vbp$babyInkOffset(double original) {
        return this.isBaby() ? (double) 0.1F : original;
    }
}
