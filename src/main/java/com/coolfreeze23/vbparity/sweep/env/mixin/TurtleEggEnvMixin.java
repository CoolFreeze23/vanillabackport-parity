package com.coolfreeze23.vbparity.sweep.env.mixin;

import com.coolfreeze23.vbparity.sweep.env.EnvAttributes;
import com.coolfreeze23.vbparity.sweep.env.EnvRuntime;
import com.coolfreeze23.vbparity.sweep.env.EnvSystem;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.TurtleEggBlock;

/**
 * Native TurtleEggBlock.shouldUpdateHatchLevel(level, pos): {@code level.random.nextFloat() < turtle_egg_hatch_chance}
 * at the egg (day timeline: 1.0 from 21062 to 21904, else 0.002). With the attribute system off, vblocks' fixed port of
 * the same values (or 1.21.1) applies.
 */
@Mixin(TurtleEggBlock.class)
public abstract class TurtleEggEnvMixin {
    @WrapOperation(method = "randomTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/TurtleEggBlock;shouldUpdateHatchLevel(Lnet/minecraft/world/level/Level;)Z"))
    private boolean vbparity$hatchChance(TurtleEggBlock self, Level level, Operation<Boolean> original,
                                         @Local(argsOnly = true) BlockPos pos) {
        EnvSystem system = ParityConfig.NATIVE_RNG_ORDER.get() ? EnvRuntime.system(level) : null;
        if (system == null) {
            return original.call(self, level);
        }
        return level.getRandom().nextFloat() < system.getValue(EnvAttributes.TURTLE_EGG_HATCH_CHANCE, pos);
    }
}
