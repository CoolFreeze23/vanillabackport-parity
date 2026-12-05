package com.coolfreeze23.vbparity.fui.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.client.gui.screens.options.LanguageSelectScreen$LanguageSelectionList$Entry")
public interface LanguageEntryAccessor {
    @Accessor("code")
    String vbp$code();
}
