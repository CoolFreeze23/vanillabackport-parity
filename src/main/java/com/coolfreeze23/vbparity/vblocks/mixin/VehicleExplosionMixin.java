package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * VBLK-M03: native VehicleEntity.ignoreExplosion: minecarts and boats ignore explosions caused by a mob while
 * mobGriefing is off. Applied in Entity.ignoreExplosion for VehicleEntity instances (1.21.1 VehicleEntity has no
 * override, so subclasses that override it are not affected).
 */
@Mixin(Entity.class)
public abstract class VehicleExplosionMixin {
    @ModifyReturnValue(method = "ignoreExplosion", at = @At("RETURN"))
    private boolean vbp$mobGriefingVehicles(boolean ignore, @Local(argsOnly = true) Explosion explosion) {
        if (!ignore && (Object) this instanceof VehicleEntity vehicle && ParityConfig.NATIVE_VEHICLE_EXPLOSIONS.get()) {
            return explosion.getIndirectSourceEntity() instanceof Mob
                && !vehicle.level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
        }
        return ignore;
    }
}
