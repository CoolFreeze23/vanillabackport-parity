package com.coolfreeze23.vbparity.sweep.env.mixin;

import com.coolfreeze23.vbparity.sweep.env.EnvAttributes;
import com.coolfreeze23.vbparity.sweep.env.EnvRuntime;
import com.coolfreeze23.vbparity.sweep.env.EnvSystem;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;

/** Native Hoglin/AbstractPiglin.isConverting: they zombify where {@code gameplay/piglins_zombify} holds at their position. */
@Mixin({AbstractPiglin.class, Hoglin.class})
public abstract class PiglinZombifyEnvMixin {
    @WrapOperation(method = "isConverting", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/dimension/DimensionType;piglinSafe()Z"))
    private boolean vbparity$piglinsZombify(DimensionType type, Operation<Boolean> original) {
        Entity self = (Entity) (Object) this;
        EnvSystem system = EnvRuntime.system(self.level());
        return system == null ? original.call(type) : !system.getValue(EnvAttributes.PIGLINS_ZOMBIFY, self.position());
    }
}
