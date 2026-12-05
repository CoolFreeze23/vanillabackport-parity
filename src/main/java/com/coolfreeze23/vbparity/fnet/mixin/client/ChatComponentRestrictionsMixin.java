package com.coolfreeze23.vbparity.fnet.mixin.client;

import com.coolfreeze23.vbparity.fnet.client.ChatRestrictions;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import java.util.List;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * FIN-CLIENTUI-06: native chat filtering. Hidden chat no longer hides every line: each line is kept or dropped by its
 * source and the native chat abilities (a line the player cannot receive is not kept at all, as natively), lines are
 * re-filtered when the abilities change, and the open chat shows the red "Chat is restricted" prompt above the lines.
 */
@Mixin(ChatComponent.class)
public abstract class ChatComponentRestrictionsMixin {
    @Shadow
    @Final
    private Minecraft minecraft;
    @Shadow
    @Final
    public List<GuiMessage.Line> trimmedMessages;
    @Shadow
    public int chatScrollbarPos;
    @Unique
    private int vbp$abilitiesKey = -1;

    @Shadow
    private void refreshTrimmedMessages() {
        throw new AssertionError();
    }

    @Shadow
    public abstract double getScale();

    @Shadow
    public abstract int getWidth();

    @Shadow
    public abstract int getLinesPerPage();

    @Shadow
    private int getLineHeight() {
        throw new AssertionError();
    }

    @ModifyReturnValue(method = "isChatHidden", at = @At("RETURN"))
    private boolean vbp$neverWhollyHidden(boolean hidden) {
        return hidden && !ChatRestrictions.on();
    }

    @WrapWithCondition(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent;logChatMessage(Lnet/minecraft/client/GuiMessage;)V"))
    private boolean vbp$stampAndLog(ChatComponent chat, GuiMessage message) {
        ChatRestrictions.stamp(message);
        return ChatRestrictions.visible(message);
    }

    @WrapWithCondition(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent;addMessageToDisplayQueue(Lnet/minecraft/client/GuiMessage;)V"))
    private boolean vbp$displayIfVisible(ChatComponent chat, GuiMessage message) {
        return ChatRestrictions.visible(message);
    }

    @WrapWithCondition(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent;addMessageToQueue(Lnet/minecraft/client/GuiMessage;)V"))
    private boolean vbp$keepIfVisible(ChatComponent chat, GuiMessage message) {
        return ChatRestrictions.visible(message);
    }

    @WrapWithCondition(method = "refreshTrimmedMessages", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/components/ChatComponent;addMessageToDisplayQueue(Lnet/minecraft/client/GuiMessage;)V"))
    private boolean vbp$refreshVisible(ChatComponent chat, GuiMessage message) {
        return ChatRestrictions.visible(message);
    }

    /** Native LocalPlayer.refreshChatAbilities: a new filter re-lays the chat lines. */
    @Inject(method = "tick", at = @At("TAIL"))
    private void vbp$refilterOnChange(CallbackInfo ci) {
        int key = ChatRestrictions.abilitiesKey();
        if (key != this.vbp$abilitiesKey) {
            boolean first = this.vbp$abilitiesKey == -1;
            this.vbp$abilitiesKey = key;
            if (!first) {
                this.refreshTrimmedMessages();
            }
        }
    }

    /** Native FOREGROUND_RESTRICTED: the prompt line above the messages of the open chat. */
    @Inject(method = "render", at = @At("TAIL"))
    private void vbp$restrictedPrompt(GuiGraphics graphics, int tickCount, int mouseX, int mouseY, boolean focused, CallbackInfo ci) {
        ChatRestrictions.clearPrompt();
        if (!focused || !ChatRestrictions.on() || !ChatRestrictions.abilities().hasAnyRestrictions()) {
            return;
        }
        float scale = (float) this.getScale();
        int maxWidth = Mth.ceil(this.getWidth() / scale);
        int chatBottom = Mth.floor((graphics.guiHeight() - 40) / scale);
        int lineHeight = this.getLineHeight();
        double spacing = this.minecraft.options.chatLineSpacing().get();
        int bottomToText = (int) Math.round(8.0 * (spacing + 1.0) - 4.0 * spacing);
        int count = Math.max(0, Math.min(this.trimmedMessages.size() - this.chatScrollbarPos, this.getLinesPerPage()));
        int lineTop = chatBottom - (count + 1) * lineHeight;
        float textOpacity = (float) (this.minecraft.options.chatOpacity().get() * 0.9F + 0.1F);
        float backgroundOpacity = this.minecraft.options.textBackgroundOpacity().get().floatValue();
        List<FormattedCharSequence> lines = this.minecraft.font.split(ChatRestrictions.RESTRICTED, maxWidth);
        FormattedCharSequence text = lines.isEmpty() ? FormattedCharSequence.EMPTY : lines.get(0);
        int textY = lineTop + lineHeight - bottomToText - 1;
        graphics.pose().pushPose();
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.pose().translate(4.0F, 0.0F, 0.0F);
        graphics.fill(-2, lineTop, maxWidth + 4 + 4, lineTop + lineHeight, (int) (backgroundOpacity * 255.0F) << 24);
        graphics.pose().translate(0.0F, 0.0F, 50.0F);
        graphics.drawString(this.minecraft.font, text, 0, textY, 16777215 + ((int) (255.0F * textOpacity) << 24));
        graphics.pose().popPose();
        int textWidth = this.minecraft.font.width(text);
        ChatRestrictions.setPrompt(4.0 * scale, textY * (double) scale, (textWidth + 4) * (double) scale, (textY + 9) * (double) scale);
    }
}
