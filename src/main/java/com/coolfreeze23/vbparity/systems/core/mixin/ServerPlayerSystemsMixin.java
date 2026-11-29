package com.coolfreeze23.vbparity.systems.core.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.core.ClientLoaded;
import com.coolfreeze23.vbparity.systems.core.NativeRules;
import com.coolfreeze23.vbparity.systems.core.PearlDamage;
import com.coolfreeze23.vbparity.systems.core.RespawnSearch;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * SYS-07 pvp game rule, SYS-13 join/respawn protection and pearl damage in transit, SYS-14 respawn search.
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerSystemsMixin {
    @Shadow
    @Final
    public MinecraftServer server;

    @ModifyReturnValue(method = "isPvpAllowed", at = @At("RETURN"))
    private boolean vbp$pvpRule(boolean allowed) {
        return allowed && NativeRules.pvp(this.server);
    }

    /** Native: changing dimension protects from everything but ender pearl damage. */
    @ModifyExpressionValue(method = "isInvulnerableTo", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;isChangingDimension()Z"))
    private boolean vbp$pearlDamageInTransit(boolean changing) {
        return changing && !(com.coolfreeze23.vbparity.systems.core.Sw.on(ParityConfig.NATIVE_SPAWN_INVULNERABILITY) && PearlDamage.active());
    }

    /** Native: {@code || !connection.hasClientLoaded()}. */
    @ModifyReturnValue(method = "isInvulnerableTo", at = @At("RETURN"))
    private boolean vbp$notLoadedYet(boolean invulnerable) {
        return invulnerable || !ClientLoaded.hasClientLoaded((ServerPlayer) (Object) this);
    }

    /** The 1.21.1 fixed 60-tick spawn protection (with its PvP fall-damage exception) is replaced by the loaded state. */
    @ModifyExpressionValue(method = "hurt", at = @At(value = "FIELD", target = "Lnet/minecraft/server/level/ServerPlayer;spawnInvulnerableTime:I"))
    private int vbp$noFixedSpawnProtection(int ticks) {
        return com.coolfreeze23.vbparity.systems.core.Sw.on(ParityConfig.NATIVE_SPAWN_INVULNERABILITY) ? 0 : ticks;
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void vbp$tickClientLoadTimeout(CallbackInfo ci) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        if (self.connection instanceof ClientLoaded.State state) {
            state.vbp$tickClientLoadTimeout();
        }
    }

    @Inject(method = "die", at = @At("TAIL"))
    private void vbp$unloadedAfterDeath(DamageSource source, CallbackInfo ci) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        if (self.connection instanceof ClientLoaded.State state) {
            state.vbp$markClientUnloadedAfterDeath();
        }
    }

    @Inject(method = "adjustSpawnLocation", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeRespawnSearch(ServerLevel level, BlockPos pos, CallbackInfoReturnable<BlockPos> cir) {
        if (com.coolfreeze23.vbparity.systems.core.Sw.on(ParityConfig.NATIVE_RESPAWN_SEARCH)) {
            cir.setReturnValue(RespawnSearch.findSpawn(level, pos, this.server.getSpawnRadius(level)));
        }
    }
}
