package com.coolfreeze23.vbparity.hostile.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.projectile.WitherSkull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** HOS-B02: native places the wither skull with {@code setPos}, so its hitbox starts at the head, not at the wither's feet. */
@Mixin(WitherBoss.class)
public abstract class WitherSkullSpawnMixin {
    @WrapOperation(method = "performRangedAttack(IDDDZ)V", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/projectile/WitherSkull;setPosRaw(DDD)V"))
    private void vbp$setPos(WitherSkull skull, double x, double y, double z, Operation<Void> original) {
        if (ParityConfig.NATIVE_WITHER_SKULL_SPAWN.get()) {
            skull.setPos(x, y, z);
        } else {
            original.call(skull, x, y, z);
        }
    }
}
