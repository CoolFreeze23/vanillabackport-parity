package com.coolfreeze23.vbparity.systems.core.mixin;

import com.coolfreeze23.vbparity.systems.core.FireSpread;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** SYS-04: lightning only places fire near a player (checked at the bolt's block position, as natively). */
@Mixin(LightningBolt.class)
public abstract class LightningBoltSpreadMixin {
    @WrapOperation(method = "spawnFire", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
    private boolean vbp$nearPlayer(GameRules rules, GameRules.Key<GameRules.BooleanValue> key, Operation<Boolean> original) {
        LightningBolt bolt = (LightningBolt) (Object) this;
        return original.call(rules, key) && FireSpread.canSpreadFireAround(bolt.level(), bolt.blockPosition());
    }
}
