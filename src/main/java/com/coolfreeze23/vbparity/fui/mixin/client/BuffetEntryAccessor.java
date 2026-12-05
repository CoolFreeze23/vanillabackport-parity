package com.coolfreeze23.vbparity.fui.mixin.client;

import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.client.gui.screens.CreateBuffetWorldScreen$BiomeList$Entry")
public interface BuffetEntryAccessor {
    @Accessor("name")
    Component vbp$name();
}
