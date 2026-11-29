package com.coolfreeze23.vbparity.systems.command.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.commands.TeamCommand;
import net.minecraft.world.scores.PlayerTeam;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * SYS-24: native {@code /team modify <team> color}: only the 16 colours ({@code TeamColorArgument}), and the
 * {@code reset} literal clears the colour ({@code clearColor}: fails with "unchanged" when there is none, returns 0).
 */
@Mixin(TeamCommand.class)
public abstract class TeamColorMixin {
    @Unique
    private static final DynamicCommandExceptionType VBP_INVALID_COLOR = new DynamicCommandExceptionType(
        value -> Component.translatableEscape("argument.color.invalid", value));
    @Unique
    private static final SimpleCommandExceptionType VBP_UNCHANGED = new SimpleCommandExceptionType(
        Component.translatable("commands.team.option.color.unchanged"));

    @Inject(method = "setColor", at = @At("HEAD"), cancellable = true)
    private static void vbp$nativeColor(CommandSourceStack source, PlayerTeam team, ChatFormatting value, CallbackInfoReturnable<Integer> cir)
        throws CommandSyntaxException {
        if (!ParityConfig.NATIVE_TEAM_COLOR.get()) {
            return;
        }
        if (value == ChatFormatting.RESET) {
            if (team.getColor() == ChatFormatting.RESET) {
                throw VBP_UNCHANGED.create();
            }
            team.setColor(ChatFormatting.RESET);
            source.sendSuccess(() -> Component.translatable("commands.team.option.color.clear.success", team.getFormattedDisplayName()), true);
            cir.setReturnValue(0);
        } else if (!value.isColor()) {
            throw VBP_INVALID_COLOR.create(value.getName());
        }
    }
}
