package com.coolfreeze23.vbparity.vui.mixin.client;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(OptionsSubScreen.class)
public interface OptionsSubScreenAccessor {
    @Accessor("lastScreen")
    Screen vbp$lastScreen();

    @Accessor("list")
    net.minecraft.client.gui.components.OptionsList vbp$list();
}
