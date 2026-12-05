package com.coolfreeze23.vbparity.fnet.mixin.client;

import com.coolfreeze23.vbparity.fnet.client.ChatRestrictions;
import com.mojang.brigadier.ParseResults;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * FIN-CLIENTUI-06: native {@code CommandSuggestions.setRestrictions}. Under the chat input, a red line says that commands
 * cannot be sent, or that chat messages cannot (typed text, or a command with a message argument such as {@code /say}).
 */
@Mixin(CommandSuggestions.class)
public abstract class CommandSuggestionsRestrictionsMixin implements ChatRestrictions.Suggestions {
    @Shadow
    @Final
    EditBox input;
    @Shadow
    @Final
    Font font;
    @Shadow
    @Final
    private boolean commandsOnly;
    @Shadow
    @Final
    private List<FormattedCharSequence> commandUsage;
    @Shadow
    private int commandUsagePosition;
    @Shadow
    private int commandUsageWidth;
    @Shadow
    @Nullable
    private ParseResults<SharedSuggestionProvider> currentParse;

    @Unique
    private boolean vbp$messagesAllowed = true;
    @Unique
    private boolean vbp$commandsAllowed = true;

    @Override
    public void vbp$setRestrictions(boolean messagesAllowed, boolean commandsAllowed) {
        this.vbp$messagesAllowed = messagesAllowed;
        this.vbp$commandsAllowed = commandsAllowed;
    }

    @Unique
    private void vbp$addHint(Component hint) {
        FormattedCharSequence line = hint.getVisualOrderText();
        this.commandUsage.add(line);
        this.commandUsageWidth = Math.max(this.commandUsageWidth, this.font.width(line));
    }

    /** Native updateUsageInfo: the hints after the command's own usage lines. */
    @Inject(method = "updateUsageInfo", at = @At("TAIL"))
    private void vbp$commandHints(CallbackInfo ci) {
        if (!ChatRestrictions.on() || this.currentParse == null) {
            return;
        }
        if (!this.vbp$commandsAllowed) {
            this.vbp$addHint(ChatRestrictions.COMMANDS_NOT_ALLOWED);
        }
        if (!this.vbp$messagesAllowed && ChatRestrictions.hasMessageArguments(this.currentParse)) {
            this.vbp$addHint(ChatRestrictions.MESSAGES_NOT_ALLOWED);
        }
    }

    /** Native updateCommandInfo: typed chat text that cannot be sent gets the hint at the left edge. */
    @Inject(method = "updateCommandInfo", at = @At("TAIL"))
    private void vbp$messageHint(CallbackInfo ci) {
        if (!ChatRestrictions.on() || this.vbp$messagesAllowed) {
            return;
        }
        String text = this.input.getValue();
        boolean command = this.commandsOnly || text.startsWith("/");
        if (!command && !text.isBlank()) {
            this.commandUsageWidth = 0;
            this.vbp$addHint(ChatRestrictions.MESSAGES_NOT_ALLOWED);
            this.commandUsagePosition = 0;
        }
    }
}
