package com.coolfreeze23.vbparity.fnet.mixin.client;

import com.coolfreeze23.vbparity.fnet.client.ChatRestrictions;
import com.coolfreeze23.vbparity.vui.screen.world.NativeChatAbilities;
import com.coolfreeze23.vbparity.vui.screen.world.RestrictionsScreen;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * FIN-CLIENTUI-06: native ChatScreen restrictions. The command suggestions learn what may be sent (red hints under the
 * input), clicking the restricted prompt opens the Restrictions screen, and narration reads the restriction.
 */
@Mixin(ChatScreen.class)
public abstract class ChatScreenRestrictionsMixin extends Screen {
    @Shadow
    CommandSuggestions commandSuggestions;

    protected ChatScreenRestrictionsMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void vbp$restrictions(CallbackInfo ci) {
        if (ChatRestrictions.on()) {
            NativeChatAbilities abilities = ChatRestrictions.abilities();
            ((ChatRestrictions.Suggestions) this.commandSuggestions).vbp$setRestrictions(abilities.sendMessages(), abilities.sendCommands());
            this.commandSuggestions.updateCommandInfo();
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void vbp$openRestrictions(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
        if (button == 0 && ChatRestrictions.on() && ChatRestrictions.promptContains(mouseX, mouseY)) {
            this.minecraft.setScreen(new RestrictionsScreen(this, ChatRestrictions.abilities()));
            cir.setReturnValue(true);
        }
    }

    @ModifyArg(method = "updateNarrationState", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/narration/NarrationElementOutput;add(Lnet/minecraft/client/gui/narration/NarratedElementType;Lnet/minecraft/network/chat/Component;)V",
        ordinal = 1), index = 1)
    private Component vbp$restrictedNarration(Component usage) {
        if (ChatRestrictions.on() && ChatRestrictions.abilities().hasAnyRestrictions()) {
            return CommonComponents.joinForNarration(usage, Component.translatable("chat_screen.restricted.narration"));
        }
        return usage;
    }
}
