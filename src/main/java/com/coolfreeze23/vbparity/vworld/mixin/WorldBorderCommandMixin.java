package com.coolfreeze23.vbparity.vworld.mixin;

import com.coolfreeze23.vbparity.vworld.PerDimensionBorder;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.commands.WorldBorderCommand;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** WORLD-22: /worldborder acts on the border of the dimension it runs in, as native does. */
@Mixin(WorldBorderCommand.class)
public abstract class WorldBorderCommandMixin {
    @WrapOperation(method = {"setDamageBuffer", "setDamageAmount", "setWarningTime", "setWarningDistance", "getSize", "setCenter", "setSize"},
        at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;overworld()Lnet/minecraft/server/level/ServerLevel;"))
    private static ServerLevel vbp$sourceLevel(MinecraftServer server, Operation<ServerLevel> original, @Local(argsOnly = true) CommandSourceStack source) {
        return PerDimensionBorder.on() ? source.getLevel() : original.call(server);
    }
}
