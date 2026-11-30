package com.coolfreeze23.vbparity.vui.mixin.client.screen;

import net.minecraft.client.gui.screens.inventory.BeaconScreen;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BeaconScreen.class)
public interface BeaconScreenAccessor {
    @Accessor("secondary")
    Holder<MobEffect> vbp$secondary();

    @Accessor("secondary")
    void vbp$setSecondary(Holder<MobEffect> effect);
}
