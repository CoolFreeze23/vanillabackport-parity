package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.llamalad7.mixinextras.sugar.ref.LocalDoubleRef;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ChorusFruitItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * VP-IP02 (native_chorus_teleport): the current game's TeleportRandomlyConsumeEffect picks the height as a continuous
 * offset in [-8, +8) ({@code (nextDouble() - 0.5) * 16}, one draw in the same place as 1.21.1's nextInt(16)), and resets
 * the fall-damage impulse context only after a teleport that worked.
 */
@Mixin(ChorusFruitItem.class)
public abstract class ChorusFruitItemMixin {
    @WrapOperation(method = "finishUsingItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextInt(I)I"))
    private int vbp$continuousHeight(RandomSource random, int bound, Operation<Integer> original, @Share("vbpDy") LocalDoubleRef dy) {
        if (!ParityConfig.NATIVE_CHORUS_TELEPORT.get()) {
            dy.set(0.0);
            return original.call(random, bound);
        }
        dy.set((random.nextDouble() - 0.5) * 16.0);
        return 8;
    }

    @ModifyArg(method = "finishUsingItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;clamp(DDD)D"), index = 0)
    private double vbp$addHeight(double y, @Share("vbpDy") LocalDoubleRef dy) {
        return y + dy.get();
    }

    @WrapOperation(method = "finishUsingItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;randomTeleport(DDDZ)Z"))
    private boolean vbp$noteTeleport(LivingEntity entity, double x, double y, double z, boolean particles, Operation<Boolean> original,
                                     @Share("vbpTeleported") LocalBooleanRef teleported) {
        boolean done = original.call(entity, x, y, z, particles);
        if (done) {
            teleported.set(true);
        }
        return done;
    }

    @WrapWithCondition(method = "finishUsingItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;resetCurrentImpulseContext()V"))
    private boolean vbp$resetOnlyIfTeleported(Player player, @Share("vbpTeleported") LocalBooleanRef teleported) {
        return !ParityConfig.NATIVE_CHORUS_TELEPORT.get() || teleported.get();
    }
}
