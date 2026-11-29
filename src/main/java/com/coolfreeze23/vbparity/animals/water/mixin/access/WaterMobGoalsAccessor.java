package com.coolfreeze23.vbparity.animals.water.mixin.access;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Read access to a mob's goal selector (used by the water-mob GameTests). */
@Mixin(Mob.class)
public interface WaterMobGoalsAccessor {
    @Accessor("goalSelector")
    GoalSelector vbp$waterGoalSelector();
}
