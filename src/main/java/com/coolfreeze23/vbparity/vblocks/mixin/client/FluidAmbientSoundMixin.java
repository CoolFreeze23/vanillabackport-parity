package com.coolfreeze23.vbparity.vblocks.mixin.client;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.material.LavaFluid;
import net.minecraft.world.level.material.WaterFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Trace S-NEW-2 (client): native water ambient, lava pop and lava ambient sounds use SoundSource.AMBIENT (1.21.1: BLOCKS). */
@Mixin({WaterFluid.class, LavaFluid.class})
public abstract class FluidAmbientSoundMixin {
    @ModifyArg(method = "animateTick", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;playLocalSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZ)V"), index = 4)
    private SoundSource vbp$ambient(SoundSource source) {
        return ParityConfig.NATIVE_FLUID_SOUNDS.get() ? SoundSource.AMBIENT : source;
    }
}
