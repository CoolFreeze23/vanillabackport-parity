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
import net.minecraft.core.Holder;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.level.biome.Biome;

/** Native SnowGolem.aiStep: it melts where {@code gameplay/snow_golem_melts} holds at its position. */
@Mixin(SnowGolem.class)
public abstract class SnowGolemEnvMixin {
    @WrapOperation(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/Holder;is(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean vbparity$melts(Holder<Biome> biome, TagKey<Biome> tag, Operation<Boolean> original) {
        SnowGolem self = (SnowGolem) (Object) this;
        EnvSystem system = self.level().isClientSide() ? null : EnvRuntime.system(self.level());
        return system == null ? original.call(biome, tag) : system.getValue(EnvAttributes.SNOW_GOLEM_MELTS, self.position());
    }
}
