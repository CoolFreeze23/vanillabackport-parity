package com.coolfreeze23.vbparity.etrade.mixin;

import com.coolfreeze23.vbparity.etrade.golden.AgeLock;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.world.entity.animal.Bee;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Native BeehiveBlockEntity.Occupant.updateBeeAge: {@code if (!bee.isAgeLocked())} around the age catch-up. */
@Mixin(targets = "net.minecraft.world.level.block.entity.BeehiveBlockEntity$Occupant")
public abstract class BeeOccupantAgeLockMixin {
    @WrapWithCondition(method = "setBeeReleaseData", require = 2, at = @At(value = "INVOKE", target = "setAge(I)V"))
    private static boolean vbp$lockedBeeKeepsAge(Bee bee, int age) {
        return !(AgeLock.on() && AgeLock.isAgeLocked(bee));
    }
}
