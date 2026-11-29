package com.coolfreeze23.vbparity.spawn.mixin;

import com.coolfreeze23.vbparity.spawn.NativeConversion;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.world.entity.monster.Zombie;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Native zombie-type conversion copies door breaking in {@code convertCommon} (set when the old zombie could break
 * doors) before {@code handleAttributes}, so a new leader keeps the doors it rolls. 1.21.1 overwrites the result after
 * {@code handleAttributes} with {@code supportsBreakDoorGoal() && canBreakDoors()}.
 */
@Mixin(Zombie.class)
public abstract class ZombieTypeConversionMixin {
    @WrapWithCondition(method = "convertToZombieType", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Zombie;setCanBreakDoors(Z)V"))
    private boolean vbp$doorsFromConvertCommon(Zombie zombie, boolean canBreakDoors) {
        return !NativeConversion.enabled();
    }
}
