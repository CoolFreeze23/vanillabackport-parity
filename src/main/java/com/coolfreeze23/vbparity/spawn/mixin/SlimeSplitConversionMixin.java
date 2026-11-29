package com.coolfreeze23.vbparity.spawn.mixin;

import com.coolfreeze23.vbparity.spawn.NativeConversion;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.monster.Slime;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Native slime and magma cube splits ({@code AbstractCubeMob.remove}) convert each child with
 * {@code new ConversionParams(SPLIT_ON_DEATH, false, false, team)} before {@code setUpSplitCube}: the passenger
 * dismounts, the leash drops, and {@code convertCommon} copies effects, absorption, name visibility, fire, no-gravity,
 * portal cooldown, silence, tags, left-handedness and the team. 1.21.1 copies only persistence, name, no-AI and
 * invulnerability.
 */
@Mixin(Slime.class)
public abstract class SlimeSplitConversionMixin {
    @WrapOperation(method = "remove", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Slime;setSize(IZ)V"))
    private void vbp$nativeSplit(Slime child, int size, boolean resetHealth, Operation<Void> original) {
        if (NativeConversion.enabled()) {
            Slime self = (Slime) (Object) this;
            NativeConversion.splitOnDeath(self, child, self.getTeam());
        }
        original.call(child, size, resetHealth);
    }
}
