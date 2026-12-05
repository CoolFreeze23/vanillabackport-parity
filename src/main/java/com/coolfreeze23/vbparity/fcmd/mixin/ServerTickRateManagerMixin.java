package com.coolfreeze23.vbparity.fcmd.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Locale;
import net.minecraft.server.ServerTickRateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** FIN-SERVER-26: the /tick sprint report formats its milliseconds with Locale.ROOT, as in the current game. */
@Mixin(ServerTickRateManager.class)
public abstract class ServerTickRateManagerMixin {
    @WrapOperation(method = "finishTickSprint", at = @At(value = "INVOKE", target = "Ljava/lang/String;format(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;"))
    private String vbp$rootLocale(String format, Object[] args, Operation<String> original) {
        return ParityConfig.on(ParityConfig.NATIVE_COMMAND_MESSAGES) ? String.format(Locale.ROOT, format, args) : original.call(format, args);
    }
}
