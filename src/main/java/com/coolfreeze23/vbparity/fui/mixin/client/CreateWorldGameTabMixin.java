package com.coolfreeze23.vbparity.fui.mixin.client;

import com.coolfreeze23.vbparity.fui.FuiSwitches;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.network.chat.Component;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** FIN-CLIENTUI-11: native CreateWorldScreen.GameTab labels the toggle "Allow Cheats" (selectWorld.allowCommands). */
@Mixin(targets = "net.minecraft.client.gui.screens.worldselection.CreateWorldScreen$GameTab")
public abstract class CreateWorldGameTabMixin {
    @Unique
    private static final Component VBP_ALLOW_COMMANDS = Component.translatable("selectWorld.allowCommands");

    @ModifyExpressionValue(method = "<init>",
        at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/screens/worldselection/CreateWorldScreen$GameTab;ALLOW_COMMANDS:Lnet/minecraft/network/chat/Component;",
            opcode = Opcodes.GETSTATIC))
    private Component vbp$allowCheats(Component label) {
        return FuiSwitches.screens() ? VBP_ALLOW_COMMANDS : label;
    }
}
