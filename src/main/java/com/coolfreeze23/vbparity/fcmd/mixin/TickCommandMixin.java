package com.coolfreeze23.vbparity.fcmd.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Locale;
import net.minecraft.server.commands.TickCommand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** FIN-SERVER-09 (5): /tick numbers are formatted with Locale.ROOT, as in the current game. */
@Mixin(TickCommand.class)
public abstract class TickCommandMixin {
    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Ljava/lang/String;format(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;"))
    private static String vbp$rootLocale(String format, Object[] args, Operation<String> original) {
        return ParityConfig.on(ParityConfig.NATIVE_COMMAND_MESSAGES) ? String.format(Locale.ROOT, format, args) : original.call(format, args);
    }
}
