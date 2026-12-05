package com.coolfreeze23.vbparity.fcmd.mixin;

import com.coolfreeze23.vbparity.fcmd.ResolvedCommandText;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.commands.ScoreboardCommand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** FIN-SERVER-06: text arguments of /scoreboard are resolved when the command runs, as in the current game. */
@Mixin(ScoreboardCommand.class)
public abstract class ScoreboardCommandTextMixin {
    @WrapOperation(method = "*", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/commands/arguments/ComponentArgument;getComponent(Lcom/mojang/brigadier/context/CommandContext;Ljava/lang/String;)Lnet/minecraft/network/chat/Component;"))
    private static Component vbp$resolve(CommandContext<CommandSourceStack> context, String name, Operation<Component> original) throws CommandSyntaxException {
        return ResolvedCommandText.resolve(context, original.call(context, name));
    }
}
