package com.coolfreeze23.vbparity.systems.command.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.datafixers.util.Either;
import com.mojang.datafixers.util.Pair;
import java.util.Collection;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.functions.CommandFunction;
import net.minecraft.commands.functions.MacroFunction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.commands.ScheduleCommand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** SYS-26: native {@code /schedule function} refuses a macro function ({@code commands.schedule.macro}), after the same-tick check. */
@Mixin(ScheduleCommand.class)
public abstract class ScheduleMacroMixin {
    @Unique
    private static final SimpleCommandExceptionType VBP_ERROR_MACRO = new SimpleCommandExceptionType(Component.translatable("commands.schedule.macro"));

    @Inject(method = "schedule", at = @At("HEAD"))
    private static void vbp$refuseMacro(CommandSourceStack source,
                                        Pair<ResourceLocation, Either<CommandFunction<CommandSourceStack>, Collection<CommandFunction<CommandSourceStack>>>> function,
                                        int time, boolean append, CallbackInfoReturnable<Integer> cir) throws CommandSyntaxException {
        if (ParityConfig.NATIVE_SCHEDULE_MACRO.get() && time != 0 && function.getSecond().left().filter(f -> f instanceof MacroFunction).isPresent()) {
            throw VBP_ERROR_MACRO.create();
        }
    }
}
