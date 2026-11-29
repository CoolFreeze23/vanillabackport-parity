package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.Holder;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.vibrations.VibrationSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Trace E-NEW-9 (native_block_details): native sculk sensors ignore game events whose vibration frequency is 0. */
@Mixin(targets = "net.minecraft.world.level.block.entity.SculkSensorBlockEntity$VibrationUser")
public abstract class SculkFrequencyMixin {
    @ModifyReturnValue(method = "canReceiveVibration", at = @At("RETURN"))
    private boolean vbp$noFrequencyZero(boolean canReceive, @Local(argsOnly = true) Holder<GameEvent> gameEvent) {
        return canReceive && (!ParityConfig.NATIVE_BLOCK_DETAILS.get() || VibrationSystem.getGameEventFrequency(gameEvent) != 0);
    }
}
