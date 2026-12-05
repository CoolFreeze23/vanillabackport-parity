package com.coolfreeze23.vbparity.fcmd;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;

/**
 * FIN-SERVER-06. The current game's {@code ComponentArgument.getResolvedComponent}: selector, score and nbt text is
 * resolved once with the command's source (no entity override, so a {@code *} score name stays the wildcard).
 */
public final class ResolvedCommandText {
    private ResolvedCommandText() {
    }

    public static Component resolve(CommandContext<CommandSourceStack> context, Component raw) throws CommandSyntaxException {
        if (!ParityConfig.on(ParityConfig.NATIVE_RESOLVED_COMMAND_TEXT)) {
            return raw;
        }
        return ComponentUtils.updateForEntity(context.getSource(), raw, null, 0);
    }
}
