package com.coolfreeze23.vbparity.vworld.mixin;

import com.coolfreeze23.vbparity.vworld.PerDimensionBorder;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.border.BorderChangeListener;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.storage.WorldData;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** WORLD-22: no overworld-to-dimension border delegation; each dimension gets its own border and listener. */
@Mixin(MinecraftServer.class)
public abstract class MinecraftServerBorderMixin {
    @Shadow
    @Final
    protected WorldData worldData;

    @Shadow
    public abstract Iterable<ServerLevel> getAllLevels();

    @WrapWithCondition(method = "createLevels", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/border/WorldBorder;addListener(Lnet/minecraft/world/level/border/BorderChangeListener;)V"))
    private boolean vbp$noSharedBorder(WorldBorder border, BorderChangeListener listener) {
        return !PerDimensionBorder.on();
    }

    @WrapWithCondition(method = "createLevels", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/players/PlayerList;addWorldborderListener(Lnet/minecraft/server/level/ServerLevel;)V"))
    private boolean vbp$dimensionBorderListener(PlayerList list, ServerLevel level) {
        if (PerDimensionBorder.on()) {
            PerDimensionBorder.listen(level);
            return false;
        }
        return true;
    }

    @Inject(method = "createLevels", at = @At("TAIL"))
    private void vbp$ownBorders(CallbackInfo ci) {
        if (!PerDimensionBorder.on()) {
            return;
        }
        WorldBorder.Settings shared = this.worldData.overworldData().getWorldBorder();
        for (ServerLevel level : this.getAllLevels()) {
            if (level.dimension() != Level.OVERWORLD) {
                PerDimensionBorder.attach(level, shared);
            }
        }
    }
}
