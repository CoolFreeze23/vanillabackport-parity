package com.coolfreeze23.vbparity.systems.core.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.core.NativeRules;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.BaseCommandBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** SYS-09: command blocks run while {@code command_blocks_work} is on (default true), replacing {@code enable-command-block}. */
@Mixin(BaseCommandBlock.class)
public abstract class BaseCommandBlockRuleMixin {
    @WrapOperation(method = "performCommand", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;isCommandBlockEnabled()Z"))
    private boolean vbp$commandBlocksWork(MinecraftServer server, Operation<Boolean> original) {
        return com.coolfreeze23.vbparity.systems.core.Sw.on(ParityConfig.NATIVE_COMMAND_BLOCKS_GAMERULE) ? NativeRules.commandBlocksWork(server) : original.call(server);
    }
}
