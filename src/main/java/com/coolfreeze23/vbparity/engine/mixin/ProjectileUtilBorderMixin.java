package com.coolfreeze23.vbparity.engine.mixin;

import com.coolfreeze23.vbparity.engine.BorderClip;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * ENG-C01: native ProjectileUtil.getHitResult clips the movement ray with {@code clipIncludingBorder}, so every
 * getHitResultOnMoveVector / OnViewVector user (thrown items, fireballs and wind charges, shulker bullets, llama spit,
 * fireworks, fishing hooks) hits the world border at the clamped point.
 */
@Mixin(ProjectileUtil.class)
public abstract class ProjectileUtilBorderMixin {
    @WrapOperation(method = "getHitResult", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;clip(Lnet/minecraft/world/level/ClipContext;)Lnet/minecraft/world/phys/BlockHitResult;"))
    private static BlockHitResult vbp$clipIncludingBorder(Level level, ClipContext context, Operation<BlockHitResult> original) {
        if (ParityConfig.on(ParityConfig.NATIVE_PROJECTILE_BORDER_HIT)) {
            return BorderClip.clipIncludingBorder(level, context);
        }
        return original.call(level, context);
    }
}
