package com.coolfreeze23.vbparity.vworld.mixin;

import com.coolfreeze23.vbparity.vworld.NativeDamage;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** WORLD-16: native isInvulnerableTo is {@code isChangingDimension() && !source.is(ENDER_PEARL)}: a pearl into another dimension still hurts. */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerPearlMixin {
    @WrapOperation(method = "isInvulnerableTo", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;isChangingDimension()Z"))
    private boolean vbp$pearlHurts(ServerPlayer self, Operation<Boolean> original, DamageSource source) {
        return original.call(self) && !NativeDamage.isEnderPearl(source);
    }
}
