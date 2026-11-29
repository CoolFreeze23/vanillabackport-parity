package com.coolfreeze23.vbparity.etrade.mixin;

import com.coolfreeze23.vbparity.etrade.golden.AgeLock;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.animal.Sheep;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Native Sheep.ate grows a lamb only {@code if (this.canAgeUp())}. */
@Mixin(Sheep.class)
public abstract class SheepAgeLockMixin {
    @ModifyExpressionValue(method = "ate", require = 1, at = @At(value = "INVOKE", target = "isBaby()Z"))
    private boolean vbp$canAgeUp(boolean isBaby) {
        return AgeLock.on() ? AgeLock.canAgeUp((AgeableMob) (Object) this) : isBaby;
    }
}
