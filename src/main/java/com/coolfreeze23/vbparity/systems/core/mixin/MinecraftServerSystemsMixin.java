package com.coolfreeze23.vbparity.systems.core.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.core.PauseWhenEmpty;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.function.BooleanSupplier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dedicated.DedicatedServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * SYS-01: the start-up wait for spawn chunks is gone (no spawn chunks). SYS-05: a dedicated server pauses
 * {@code pause-when-empty-seconds} after the last player leaves, as the current game's {@code tickServer} does.
 */
@Mixin(MinecraftServer.class)
public abstract class MinecraftServerSystemsMixin implements PauseWhenEmpty.Host {
    @Unique
    private int vbp$emptyTicks;

    @ModifyExpressionValue(method = "prepareLevels", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/GameRules;getInt(Lnet/minecraft/world/level/GameRules$Key;)I"))
    private int vbp$noSpawnChunkWait(int radius) {
        return com.coolfreeze23.vbparity.systems.core.Sw.on(ParityConfig.NATIVE_NO_SPAWN_CHUNKS) ? 0 : radius;
    }

    @Inject(method = "tickServer", at = @At("HEAD"), cancellable = true)
    private void vbp$pauseWhenEmpty(BooleanSupplier hasTimeLeft, CallbackInfo ci) {
        if ((Object) this instanceof DedicatedServer && PauseWhenEmpty.tick((MinecraftServer) (Object) this, PauseWhenEmpty.seconds((MinecraftServer) (Object) this))) {
            ci.cancel();
        }
    }

    @Override
    public int vbp$emptyTicks() {
        return this.vbp$emptyTicks;
    }

    @Override
    public void vbp$setEmptyTicks(int ticks) {
        this.vbp$emptyTicks = ticks;
    }
}
