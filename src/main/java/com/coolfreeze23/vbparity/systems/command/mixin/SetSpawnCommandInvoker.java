package com.coolfreeze23.vbparity.systems.command.mixin;

import java.util.Collection;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.server.commands.SetSpawnCommand;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(SetSpawnCommand.class)
public interface SetSpawnCommandInvoker {
    @Invoker("setSpawn")
    static int vbp$setSpawn(CommandSourceStack source, Collection<ServerPlayer> targets, BlockPos pos, float angle) {
        throw new AssertionError();
    }
}
