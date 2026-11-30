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
import net.minecraft.world.entity.animal.Cat;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Native Cat.CatRelaxOnOwnerGoal.stop: after a full night's sleep the owner gets a gift with probability
 * {@code gameplay/cat_waking_up_gift_chance} at the cat (day timeline: 0.7 from 23667 to 361, else 0), one draw every
 * time. 1.21.1 draws 0.7 only while getTimeOfDay is in (0.77, 0.8); with the attribute the time window always passes and
 * the 0.7 is the attribute.
 */
@Mixin(targets = "net.minecraft.world.entity.animal.Cat$CatRelaxOnOwnerGoal")
public abstract class CatGiftEnvMixin {
    @Shadow
    @Final
    private Cat cat;

    @WrapOperation(method = "stop", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getTimeOfDay(F)F"))
    private float vbparity$alwaysInWindow(Level level, float partialTick, Operation<Float> original) {
        return EnvRuntime.system(level) != null ? 0.785F : original.call(level, partialTick);
    }

    @ModifyConstant(method = "stop", constant = @Constant(doubleValue = 0.7))
    private double vbparity$giftChance(double chance) {
        EnvSystem system = EnvRuntime.system(this.cat.level());
        return system == null ? chance : (double) system.getValue(EnvAttributes.CAT_WAKING_UP_GIFT_CHANCE, this.cat.position());
    }
}
