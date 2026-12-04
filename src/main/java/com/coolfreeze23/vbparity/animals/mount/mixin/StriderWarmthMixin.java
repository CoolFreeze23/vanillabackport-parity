package com.coolfreeze23.vbparity.animals.mount.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Strider;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** PAS-BE-09: native striders are warm in warm blocks or while riding a warm strider. */
@Mixin(Strider.class)
public abstract class StriderWarmthMixin extends Animal {
    protected StriderWarmthMixin(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Strider;setSuffocating(Z)V"))
    private void vbp$warmOnWarmStrider(Strider self, boolean suffocating, Operation<Void> original) {
        if (ParityConfig.NATIVE_STRIDER_WARMTH.get() && self.getVehicle() instanceof Strider strider) {
            if (!strider.isSuffocating()) {
                suffocating = false;
            } else {
                boolean inWarmBlocks = self.level().getBlockState(self.blockPosition()).is(BlockTags.STRIDER_WARM_BLOCKS)
                        || this.getBlockStateOnLegacy().is(BlockTags.STRIDER_WARM_BLOCKS)
                        || self.getFluidHeight(FluidTags.LAVA) > 0.0;
                suffocating = !inWarmBlocks;
            }
        }
        original.call(self, suffocating);
    }
}
