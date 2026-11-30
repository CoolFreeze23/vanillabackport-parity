package com.coolfreeze23.vbparity.vui.mixin.client;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Minecraft.class)
public interface MinecraftDebugAccessor {
    @Invoker("getFramerateLimit")
    int vbp$getFramerateLimit();
}
