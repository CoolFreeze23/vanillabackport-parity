package com.coolfreeze23.vbparity.animals.tame.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.function.Predicate;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.PolarBear;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** PAS-TN-05: only adult polar bears hunt foxes. */
@Mixin(PolarBear.class)
public abstract class PolarBearCubsMixin {
    @ModifyArg(
        method = "registerGoals",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/goal/target/NearestAttackableTargetGoal;<init>(Lnet/minecraft/world/entity/Mob;Ljava/lang/Class;IZZLjava/util/function/Predicate;)V", ordinal = 1),
        index = 5
    )
    private Predicate<LivingEntity> vbp$adultsOnly(Predicate<LivingEntity> predicate) {
        PolarBear self = (PolarBear) (Object) this;
        return target -> (predicate == null || predicate.test(target)) && !(ParityConfig.NATIVE_POLAR_BEAR_CUBS.get() && self.isBaby());
    }
}
