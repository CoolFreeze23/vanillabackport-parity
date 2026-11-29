package com.coolfreeze23.vbparity.vclient.mixin.client;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractContainerScreen.class)
public interface ContainerScreenAccessor {
    @Accessor("leftPos")
    int vbp$leftPos();

    @Accessor("topPos")
    int vbp$topPos();

    @Accessor("imageHeight")
    int vbp$imageHeight();

    @Accessor("imageWidth")
    int vbp$imageWidth();
}
