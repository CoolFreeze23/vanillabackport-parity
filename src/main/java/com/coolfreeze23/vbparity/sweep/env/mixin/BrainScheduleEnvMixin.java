package com.coolfreeze23.vbparity.sweep.env.mixin;

import com.coolfreeze23.vbparity.sweep.env.BrainOwnerDuck;
import com.coolfreeze23.vbparity.sweep.env.EnvAttributes;
import com.coolfreeze23.vbparity.sweep.env.EnvRuntime;
import com.coolfreeze23.vbparity.sweep.env.EnvSystem;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.lang.ref.WeakReference;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.entity.schedule.Schedule;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Native Brain.updateActivityFromSchedule: a villager's scheduled activity is the {@code gameplay/villager_activity}
 * (baby: {@code baby_villager_activity}) attribute at its position, driven by the {@code minecraft:villager_schedule}
 * timeline (same keyframes as 1.21.1's schedules), so datapack timelines change villager days. Other schedules are
 * unchanged (native: no schedule = idle, as 1.21.1's empty schedule).
 */
@Mixin(Brain.class)
public abstract class BrainScheduleEnvMixin implements BrainOwnerDuck {
    @Unique
    @Nullable
    private WeakReference<LivingEntity> vbparity$owner;

    @Override
    public LivingEntity vbparity$owner() {
        return this.vbparity$owner == null ? null : this.vbparity$owner.get();
    }

    @Override
    public void vbparity$setOwner(LivingEntity owner) {
        this.vbparity$owner = new WeakReference<>(owner);
    }

    @WrapOperation(method = "updateActivityFromSchedule", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/schedule/Schedule;getActivityAt(I)Lnet/minecraft/world/entity/schedule/Activity;"))
    private Activity vbparity$scheduleAttribute(Schedule schedule, int time, Operation<Activity> original) {
        boolean adult = schedule == Schedule.VILLAGER_DEFAULT;
        if (adult || schedule == Schedule.VILLAGER_BABY) {
            LivingEntity owner = this.vbparity$owner();
            EnvSystem system = owner == null ? null : EnvRuntime.system(owner.level());
            if (system != null) {
                return system.getValue(adult ? EnvAttributes.VILLAGER_ACTIVITY : EnvAttributes.BABY_VILLAGER_ACTIVITY, owner.position());
            }
        }
        return original.call(schedule, time);
    }
}
