package com.coolfreeze23.vbparity.vui.mixin.client.access;

import com.mojang.authlib.minecraft.UserApiService;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Minecraft.class)
public interface MinecraftChatAccessor {
    @Accessor("allowsChat")
    boolean vbp$allowsChat();

    @Invoker("isMultiplayerServer")
    boolean vbp$isMultiplayerServer();

    @Invoker("userProperties")
    UserApiService.UserProperties vbp$userProperties();
}
