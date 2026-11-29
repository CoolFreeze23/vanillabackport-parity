package com.coolfreeze23.vbparity.systems.core.mixin;

import com.coolfreeze23.vbparity.systems.core.TemptRange;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** SYS-19: native {@code TemptGoal.canUse} ranges the search by the mob's {@code tempt_range} (1.21.1: fixed 10). */
@Mixin(TemptGoal.class)
public abstract class TemptGoalRangeMixin {
    @Shadow
    @Final
    protected PathfinderMob mob;

    @WrapOperation(method = "canUse", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;getNearestPlayer(Lnet/minecraft/world/entity/ai/targeting/TargetingConditions;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/entity/player/Player;"))
    private Player vbp$temptRange(Level level, TargetingConditions conditions, LivingEntity source, Operation<Player> original) {
        // 1.21.1 builds these conditions with a fixed range 10; set every time so the range follows the attribute.
        return original.call(level, conditions.range(TemptRange.of(this.mob, 10.0)), source);
    }
}
