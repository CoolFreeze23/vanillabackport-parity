package com.coolfreeze23.vbparity.systems.command.mixin;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.server.commands.SetWorldSpawnCommand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(SetWorldSpawnCommand.class)
public interface SetWorldSpawnCommandInvoker {
    @Invoker("setSpawn")
    static int vbp$setSpawn(CommandSourceStack source, BlockPos pos, float angle) {
        throw new AssertionError();
    }
}
