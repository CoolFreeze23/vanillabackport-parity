package com.coolfreeze23.vbparity.village.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import javax.annotation.Nullable;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.GolemRandomStrollInVillageGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * PAS-GW-16 (d): native {@code getPosition} draws the 0.3 test first and the 0.7 test only when it is reached
 * (1.21.1 draws both up front, in the other order).
 */
@Mixin(GolemRandomStrollInVillageGoal.class)
public abstract class GolemRandomStrollInVillageGoalMixin extends RandomStrollGoal {
    protected GolemRandomStrollInVillageGoalMixin(PathfinderMob mob, double speed) {
        super(mob, speed);
    }

    @Shadow
    @Nullable
    private Vec3 getPositionTowardsAnywhere() {
        throw new AssertionError();
    }

    @Shadow
    @Nullable
    private Vec3 getPositionTowardsVillagerWhoWantsGolem() {
        throw new AssertionError();
    }

    @Shadow
    @Nullable
    private Vec3 getPositionTowardsPoi() {
        throw new AssertionError();
    }

    @Inject(method = "getPosition", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeOrder(CallbackInfoReturnable<Vec3> cir) {
        if (!ParityConfig.nativeGolemStrollRng()) {
            return;
        }
        RandomSource random = this.mob.level().getRandom();
        if (random.nextFloat() < 0.3F) {
            cir.setReturnValue(this.getPositionTowardsAnywhere());
            return;
        }
        Vec3 target;
        if (random.nextFloat() < 0.7F) {
            target = this.getPositionTowardsVillagerWhoWantsGolem();
            if (target == null) {
                target = this.getPositionTowardsPoi();
            }
        } else {
            target = this.getPositionTowardsPoi();
            if (target == null) {
                target = this.getPositionTowardsVillagerWhoWantsGolem();
            }
        }
        cir.setReturnValue(target == null ? this.getPositionTowardsAnywhere() : target);
    }
}
