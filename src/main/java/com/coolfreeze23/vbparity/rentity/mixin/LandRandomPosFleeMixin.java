package com.coolfreeze23.vbparity.rentity.mixin;

import com.coolfreeze23.vbparity.rentity.REntity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** RES-ENT-G05: native LandRandomPos.getPosAway picks a random direction when the avoided position is the mob's own. */
@Mixin(LandRandomPos.class)
public abstract class LandRandomPosFleeMixin {
    @ModifyArg(method = "getPosAway", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/ai/util/LandRandomPos;getPosInDirection(Lnet/minecraft/world/entity/PathfinderMob;IILnet/minecraft/world/phys/Vec3;Z)Lnet/minecraft/world/phys/Vec3;"),
        index = 3)
    private static Vec3 vbp$randomDirection(Vec3 away, @Local(argsOnly = true) PathfinderMob mob) {
        if (away.length() == 0.0 && REntity.on(ParityConfig.NATIVE_HOME_BIAS)) {
            return new Vec3(mob.getRandom().nextDouble() - 0.5, 0.0, mob.getRandom().nextDouble() - 0.5);
        }
        return away;
    }
}
