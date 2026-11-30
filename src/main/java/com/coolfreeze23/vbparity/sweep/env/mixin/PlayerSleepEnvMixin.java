package com.coolfreeze23.vbparity.sweep.env.mixin;

import com.coolfreeze23.vbparity.sweep.env.BedRule;
import com.coolfreeze23.vbparity.sweep.env.EnvBeds;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Native Player.tick: a sleeping player wakes when the {@code gameplay/bed_rule} at its position no longer lets it sleep. */
@Mixin(Player.class)
public abstract class PlayerSleepEnvMixin {
    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;isDay()Z"))
    private boolean vbparity$cannotSleep(Level level, Operation<Boolean> original) {
        BedRule rule = level.isClientSide() ? null : EnvBeds.rule(level, ((Player) (Object) this).position());
        return rule == null ? original.call(level) : !rule.canSleep(level);
    }
}
