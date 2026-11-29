package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.vblocks.InsideEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.PowderSnowBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * VBLK-X01: native PowderSnowBlock.entityInside during a path walk: the stuck-in-block part as before, then (queued)
 * the fire-melts-it check before EXTINGUISH, FREEZE (sets isInPowderSnow, +1 freeze tick; LivingEntity.aiStep's own +1
 * is skipped, see LivingEntityInsidePathMixin) and EXTINGUISH.
 */
@Mixin(PowderSnowBlock.class)
public abstract class InsideEffectBlocksMixins {
    @Inject(method = "entityInside", at = @At("HEAD"), cancellable = true)
    private void vbp$queue(BlockState state, Level level, BlockPos pos, Entity entity, CallbackInfo ci) {
        InsideEffects.Collector collector = InsideEffects.current();
        if (collector == null) {
            return;
        }
        ci.cancel();
        if (!(entity instanceof LivingEntity) || entity.getInBlockState().is((PowderSnowBlock) (Object) this)) {
            entity.makeStuckInBlock(state, new Vec3(0.9F, 1.5, 0.9F));
            if (level.isClientSide) {
                RandomSource random = level.getRandom();
                boolean moving = entity.xOld != entity.getX() || entity.zOld != entity.getZ();
                if (moving && random.nextBoolean()) {
                    level.addParticle(ParticleTypes.SNOWFLAKE, entity.getX(), pos.getY() + 1, entity.getZ(),
                        Mth.randomBetween(random, -1.0F, 1.0F) * 0.083333336F, 0.05F, Mth.randomBetween(random, -1.0F, 1.0F) * 0.083333336F);
                }
            }
        }
        BlockPos position = pos.immutable();
        collector.runBefore(InsideEffects.Type.EXTINGUISH, e -> {
            if (level instanceof ServerLevel server && e.isOnFire()
                && (server.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING) || e instanceof Player) && e.mayInteract(server, position)) {
                level.destroyBlock(position, false);
            }
        });
        collector.apply(InsideEffects.Type.FREEZE);
        collector.apply(InsideEffects.Type.EXTINGUISH);
    }
}
