package com.coolfreeze23.vbparity.lclient.mixin.client;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.ShareToLanScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ShareToLanScreen.class)
public interface ShareToLanScreenAccessor {
    @Accessor("lastScreen")
    Screen vbp$lastScreen();
}
