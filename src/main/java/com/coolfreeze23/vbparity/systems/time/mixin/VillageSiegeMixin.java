package com.coolfreeze23.vbparity.systems.time.mixin;

import com.coolfreeze23.vbparity.systems.time.ServerClocks;
import com.coolfreeze23.vbparity.systems.time.TimeRegistries;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.VillageSiege;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * SYS-22: the village siege rolls when the level's default clock is at the {@code minecraft:roll_village_siege} time
 * marker (native VillageSiege.tick). With the default data that is day time 18000, where 1.21.1's
 * {@code getTimeOfDay(0) == 0.5} test is true.
 */
@Mixin(VillageSiege.class)
public abstract class VillageSiegeMixin {
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;getTimeOfDay(F)F"))
    private float vbp$siegeMarker(float timeOfDay, @Local(argsOnly = true) ServerLevel level) {
        if (!ServerClocks.enabled()) {
            return timeOfDay;
        }
        var clock = ServerClocks.defaultClock(level);
        boolean atMarker = clock.isPresent() && ServerClocks.isAtTimeMarker(level.getServer(), clock.get(), TimeRegistries.ROLL_VILLAGE_SIEGE);
        // The value is only compared with 0.5.
        return atMarker ? 0.5F : 0.25F;
    }
}
