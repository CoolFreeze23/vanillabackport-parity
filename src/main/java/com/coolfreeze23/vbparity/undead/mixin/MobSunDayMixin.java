package com.coolfreeze23.vbparity.undead.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.undead.UndeadParity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * HOS-Z03: native Mob.isSunBurnTick asks the MONSTERS_BURN environment attribute, a clock-only keyframe track (burns
 * from 23460 to 12542). 1.21.1 asks Level.isDay(), which is skyDarken &lt; 4 and so shrinks in rain and vanishes in
 * thunder. Same draws either way.
 */
@Mixin(Mob.class)
public abstract class MobSunDayMixin {
    @WrapOperation(method = "isSunBurnTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;isDay()Z"))
    private boolean vbp$monstersBurn(Level level, Operation<Boolean> original) {
        if (UndeadParity.on(ParityConfig.NATIVE_SUN_BURN)) {
            com.coolfreeze23.vbparity.sweep.env.EnvSystem env = com.coolfreeze23.vbparity.sweep.env.EnvRuntime.system(level);
            if (env != null) {
                // Native Mob.isSunBurnTick: gameplay/monsters_burn at the mob's position.
                return env.getValue(com.coolfreeze23.vbparity.sweep.env.EnvAttributes.MONSTERS_BURN, ((net.minecraft.world.entity.Entity) (Object) this).position());
            }
            return UndeadParity.monstersBurn(level);
        }
        return original.call(level);
    }
}
