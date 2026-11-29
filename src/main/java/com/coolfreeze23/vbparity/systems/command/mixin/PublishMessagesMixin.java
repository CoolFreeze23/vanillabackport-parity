package com.coolfreeze23.vbparity.systems.command.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.commands.PublishCommand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** SYS-33: native {@code /publish} messages {@code commands.publish.started.lan} and {@code commands.publish.alreadyPublished.lan}. */
@Mixin(PublishCommand.class)
public abstract class PublishMessagesMixin {
    @Unique
    private static final DynamicCommandExceptionType VBP_ALREADY_PUBLISHED = new DynamicCommandExceptionType(
        port -> Component.translatableEscape("commands.publish.alreadyPublished.lan", port));

    @ModifyConstant(method = "getSuccessMessage", constant = @Constant(stringValue = "commands.publish.started"))
    private static String vbp$startedLan(String key) {
        return ParityConfig.NATIVE_COMMAND_MESSAGES.get() ? "commands.publish.started.lan" : key;
    }

    @WrapOperation(method = "publish", at = @At(value = "INVOKE",
        target = "Lcom/mojang/brigadier/exceptions/DynamicCommandExceptionType;create(Ljava/lang/Object;)Lcom/mojang/brigadier/exceptions/CommandSyntaxException;"))
    private static CommandSyntaxException vbp$alreadyLan(DynamicCommandExceptionType type, Object port, Operation<CommandSyntaxException> original) {
        return ParityConfig.NATIVE_COMMAND_MESSAGES.get() ? VBP_ALREADY_PUBLISHED.create(port) : original.call(type, port);
    }
}
