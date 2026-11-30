package com.coolfreeze23.vbparity.vui.mixin.client.chat;

import com.coolfreeze23.vbparity.vui.chat.ChatDraftScreen;
import com.coolfreeze23.vbparity.vui.chat.ChatDrafts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.InBedChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Native ChatComponent.openScreen / createScreen (chat key: any draft, command key: a command draft; the in-bed chat
 * too) and Gui.setScreen's restoreChatScreen (a chat screen hidden by the level-loading screen comes back).
 */
@Mixin(Minecraft.class)
public abstract class MinecraftChatDraftMixin {
    @Shadow
    @Nullable
    public ClientLevel level;
    @Shadow
    @Nullable
    public LocalPlayer player;

    @ModifyArg(method = "openChatScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V"))
    private Screen vbp$restoreDraft(@Nullable Screen screen) {
        if (ChatDrafts.on() && screen instanceof ChatScreen chat && screen.getClass() == ChatScreen.class) {
            String prefix = ((com.coolfreeze23.vbparity.vui.mixin.client.access.ChatScreenAccessor) chat).vbp$initial();
            String draft = ChatDrafts.restorableDraft("/".equals(prefix));
            if (draft != null) {
                ((ChatDraftScreen) chat).vbp$restoreDraft(draft);
            }
        }
        return screen;
    }

    @ModifyArg(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V"))
    private Screen vbp$restoreDraftInBed(@Nullable Screen screen) {
        if (ChatDrafts.on() && screen instanceof InBedChatScreen chat) {
            String draft = ChatDrafts.restorableDraft(false);
            if (draft != null) {
                ((ChatDraftScreen) chat).vbp$restoreDraft(draft);
            }
        }
        return screen;
    }

    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
    private Screen vbp$restoreChatScreen(@Nullable Screen screen) {
        if (screen == null && ChatDrafts.on() && this.level != null && this.player != null && !this.player.isDeadOrDying()) {
            ChatScreen restored = ChatDrafts.restore();
            if (restored != null) {
                return restored;
            }
        }
        return screen;
    }
}
