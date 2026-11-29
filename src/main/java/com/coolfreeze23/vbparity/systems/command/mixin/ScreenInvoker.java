package com.coolfreeze23.vbparity.systems.command.mixin;

import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Native suggest_command inserts its text into the screen under the dialog. */
@Mixin(Screen.class)
public interface ScreenInvoker {
    @Invoker("insertText")
    void vbp$insertText(String text, boolean overwrite);
}
