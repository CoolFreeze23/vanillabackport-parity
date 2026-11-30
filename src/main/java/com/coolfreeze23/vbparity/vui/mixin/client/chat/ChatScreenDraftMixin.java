package com.coolfreeze23.vbparity.vui.mixin.client.chat;

import com.coolfreeze23.vbparity.vui.chat.ChatDraftScreen;
import com.coolfreeze23.vbparity.vui.chat.ChatDrafts;
import com.coolfreeze23.vbparity.vui.mixin.client.access.EditBoxFormatterAccessor;
import java.util.function.BiFunction;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.apache.commons.lang3.StringUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Native ChatScreen draft handling on the 1.21.1 ChatScreen (see {@link ChatDrafts}). */
@Mixin(ChatScreen.class)
public abstract class ChatScreenDraftMixin extends Screen implements ChatDraftScreen {
    @Shadow
    protected EditBox input;
    @Shadow
    private String initial;

    @Unique
    private boolean vbp$isDraft;
    @Unique
    private int vbp$exitReason = ChatDrafts.INTERRUPTED;

    protected ChatScreenDraftMixin(Component title) {
        super(title);
    }

    @Override
    public void vbp$restoreDraft(String text) {
        this.initial = text;
        this.vbp$isDraft = true;
    }

    @Override
    public boolean vbp$isDraft() {
        return this.vbp$isDraft;
    }

    @Override
    public void vbp$setExitReason(int reason) {
        this.vbp$exitReason = reason;
    }

    /** Native formatChat: a draft is drawn grey and italic (added in front of the command-suggestion formatter). */
    @Inject(method = "init", at = @At("TAIL"))
    private void vbp$draftFormatter(CallbackInfo ci) {
        if (!ChatDrafts.on()) {
            return;
        }
        BiFunction<String, Integer, FormattedCharSequence> previous = ((EditBoxFormatterAccessor) this.input).vbp$formatter();
        this.input.setFormatter((text, offset) -> this.vbp$isDraft
            ? FormattedCharSequence.forward(text, Style.EMPTY.withColor(ChatFormatting.GRAY).withItalic(true))
            : previous.apply(text, offset));
    }

    @Inject(method = "onEdited", at = @At("HEAD"))
    private void vbp$editEndsDraft(String value, CallbackInfo ci) {
        this.vbp$isDraft = false;
    }

    /** Native resize keeps the text (and whether it is a draft) without going through the edit listener. */
    @Inject(method = "resize", at = @At("HEAD"))
    private void vbp$resizeKeepsDraft(Minecraft minecraft, int width, int height, CallbackInfo ci) {
        this.vbp$resizeDraft = this.vbp$isDraft;
    }

    @Unique
    private boolean vbp$resizeDraft;

    @Inject(method = "resize", at = @At("TAIL"))
    private void vbp$resizeKeepsDraftTail(Minecraft minecraft, int width, int height, CallbackInfo ci) {
        this.vbp$isDraft = this.vbp$resizeDraft;
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void vbp$backspaceClearsDraft(int keyCode, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> cir) {
        if (ChatDrafts.on() && this.vbp$isDraft && keyCode == 259) {
            this.input.setValue("");
            this.vbp$isDraft = false;
            cir.setReturnValue(true);
        }
    }

    /** Sent with Enter: native exitReason DONE (the draft is discarded). */
    @Inject(method = "keyPressed", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/ChatScreen;handleChatInput(Ljava/lang/String;Z)V"))
    private void vbp$sent(int keyCode, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> cir) {
        this.vbp$exitReason = ChatDrafts.DONE;
    }

    /** Native ChatScreen.onClose (Escape): exitReason INTENTIONAL. */
    @Override
    public void onClose() {
        this.vbp$exitReason = ChatDrafts.INTENTIONAL;
        super.onClose();
    }

    /** Native ChatScreen.removed: keep or drop the draft by how the screen was left. */
    @Inject(method = "removed", at = @At("TAIL"))
    private void vbp$keepDraft(CallbackInfo ci) {
        if (!ChatDrafts.on() || this.input == null) {
            return;
        }
        this.initial = this.input.getValue();
        if (ChatDrafts.shouldDiscardDraft(this.vbp$exitReason) || StringUtils.isBlank(this.initial)) {
            ChatDrafts.discardDraft();
        } else if (!this.vbp$isDraft) {
            ChatDrafts.saveAsDraft(this.initial);
        }
        // A screen that comes back (restored after level loading) starts as interrupted again.
        this.vbp$exitReason = ChatDrafts.INTERRUPTED;
    }
}
