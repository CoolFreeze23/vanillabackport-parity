package com.coolfreeze23.vbparity.systems.component.mixin.client;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Gui.class)
public interface GuiInvoker {
    @Invoker("renderTextureOverlay")
    void vbp$renderTextureOverlay(GuiGraphics graphics, ResourceLocation texture, float alpha);
}
