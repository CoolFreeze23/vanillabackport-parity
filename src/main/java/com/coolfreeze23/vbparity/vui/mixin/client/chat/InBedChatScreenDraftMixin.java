package com.coolfreeze23.vbparity.vui.mixin.client.chat;

import com.coolfreeze23.vbparity.vui.chat.ChatDraftScreen;
import com.coolfreeze23.vbparity.vui.chat.ChatDrafts;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.InBedChatScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native InBedChatScreen.onPlayerWokeUp: typed text moves to a normal chat screen (exit DONE, so this screen drops the
 * draft); an empty line or an untouched draft closes the screen as interrupted (the draft stays).
 */
@Mixin(InBedChatScreen.class)
public abstract class InBedChatScreenDraftMixin extends ChatScreen {
    protected InBedChatScreenDraftMixin(String initial) {
        super(initial);
    }

    @Inject(method = "onPlayerWokeUp", at = @At("HEAD"), cancellable = true)
    private void vbp$wokeUp(CallbackInfo ci) {
        if (!ChatDrafts.on()) {
            return;
        }
        ci.cancel();
        String text = this.input.getValue();
        ChatDraftScreen self = (ChatDraftScreen) this;
        if (!self.vbp$isDraft() && !text.isEmpty()) {
            self.vbp$setExitReason(ChatDrafts.DONE);
            this.minecraft.setScreen(new ChatScreen(text));
        } else {
            self.vbp$setExitReason(ChatDrafts.INTERRUPTED);
            this.minecraft.setScreen(null);
        }
    }
}
