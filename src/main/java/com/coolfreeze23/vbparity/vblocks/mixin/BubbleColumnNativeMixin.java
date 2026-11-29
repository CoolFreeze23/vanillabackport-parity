package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vblocks.VBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BubbleColumnBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Trace A-NEW-5: native BubbleColumnBlock.entityInside and the entity overrides of onAboveBubbleColumn /
 * onInsideBubbleColumn.
 * <ul>
 * <li>Only on a precise visit (native isPrecise, see VBLK-X01).</li>
 * <li>"Above" when the block above has no collision shape and no fluid (1.21.1: only air).</li>
 * <li>Flying players and arrows stuck in the ground are not moved; other projectiles (not ender pearls) get the
 * unclamped push (+0.1 / -0.03 above, +0.06 / -0.03 inside); boats send no server particles from the block.</li>
 * </ul>
 */
@Mixin(BubbleColumnBlock.class)
public abstract class BubbleColumnNativeMixin {
    @Inject(method = "entityInside", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeEntityInside(BlockState state, Level level, BlockPos pos, Entity entity, CallbackInfo ci) {
        if (!ParityConfig.NATIVE_BUBBLE_COLUMNS.get()) {
            return;
        }
        ci.cancel();
        if (!VBlocks.PATH_PRECISE.get()) {
            return;
        }
        BlockState above = level.getBlockState(pos.above());
        boolean nothingAbove = above.getCollisionShape(level, pos).isEmpty() && above.getFluidState().isEmpty();
        boolean drag = state.getValue(BubbleColumnBlock.DRAG_DOWN);
        if (entity instanceof Player player && player.getAbilities().flying) {
            return;
        }
        if (entity instanceof AbstractArrow arrow && ((AbstractArrowAccessor) arrow).vbp$inGround()) {
            return;
        }
        boolean freeProjectile = entity instanceof Projectile && !(entity instanceof ThrownEnderpearl);
        if (nothingAbove) {
            if (freeProjectile) {
                entity.setDeltaMovement(entity.getDeltaMovement().add(0.0, drag ? -0.03 : 0.1, 0.0));
            } else {
                entity.onAboveBubbleCol(drag);
            }
            if (!(entity instanceof Boat)) {
                vbp$sendParticles(level, pos);
            }
        } else if (freeProjectile) {
            entity.setDeltaMovement(entity.getDeltaMovement().add(0.0, drag ? -0.03 : 0.06, 0.0));
            entity.resetFallDistance();
        } else {
            entity.onInsideBubbleColumn(drag);
        }
    }

    /** Native Entity.sendBubbleColumnParticles. */
    @Unique
    private static void vbp$sendParticles(Level level, BlockPos pos) {
        if (level instanceof ServerLevel server) {
            RandomSource random = level.getRandom();
            for (int i = 0; i < 2; i++) {
                server.sendParticles(ParticleTypes.SPLASH, pos.getX() + random.nextDouble(), pos.getY() + 1, pos.getZ() + random.nextDouble(), 1, 0.0, 0.0, 0.0, 1.0);
                server.sendParticles(ParticleTypes.BUBBLE, pos.getX() + random.nextDouble(), pos.getY() + 1, pos.getZ() + random.nextDouble(), 1, 0.0, 0.01, 0.0, 0.2);
            }
        }
    }
}
