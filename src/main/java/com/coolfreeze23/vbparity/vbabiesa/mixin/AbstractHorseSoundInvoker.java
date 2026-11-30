package com.coolfreeze23.vbparity.vbabiesa.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Lets GameTests read the foal sounds an equine would play. */
@Mixin(AbstractHorse.class)
public interface AbstractHorseSoundInvoker {
    @Invoker("getEatingSound")
    SoundEvent vbp$getEatingSound();

    @Invoker("getAngrySound")
    SoundEvent vbp$getAngrySound();

    @Invoker("playStepSound")
    void vbp$playStepSound(BlockPos pos, BlockState state);

    @Invoker("playGallopSound")
    void vbp$playGallopSound(SoundType soundType);
}
