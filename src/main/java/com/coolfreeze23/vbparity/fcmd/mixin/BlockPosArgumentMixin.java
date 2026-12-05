package com.coolfreeze23.vbparity.fcmd.mixin;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * FIN-SERVER-08. NeoForge's patch checks loading and build height in the source's level instead of the level passed in;
 * vanilla (both 1.21.1 and the current game) checks the given level. Bug fix, no switch.
 */
@Mixin(BlockPosArgument.class)
public abstract class BlockPosArgumentMixin {
    @Inject(method = "getLoadedBlockPos(Lcom/mojang/brigadier/context/CommandContext;Lnet/minecraft/server/level/ServerLevel;Ljava/lang/String;)Lnet/minecraft/core/BlockPos;",
        at = @At("HEAD"), cancellable = true)
    private static void vbp$givenLevel(CommandContext<CommandSourceStack> context, ServerLevel level, String name, CallbackInfoReturnable<BlockPos> cir)
        throws CommandSyntaxException {
        BlockPos pos = BlockPosArgument.getBlockPos(context, name);
        if (!level.hasChunkAt(pos)) {
            throw BlockPosArgument.ERROR_NOT_LOADED.create();
        } else if (!level.isInWorldBounds(pos)) {
            throw BlockPosArgument.ERROR_OUT_OF_WORLD.create();
        }
        cir.setReturnValue(pos);
    }
}
