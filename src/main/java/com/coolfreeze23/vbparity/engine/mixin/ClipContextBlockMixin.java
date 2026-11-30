package com.coolfreeze23.vbparity.engine.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * ENG-C02: native {@code ClipContext.Block.FALLDAMAGE_RESETTING}: for a player, end portals and end gateways (and nether
 * portals while players_nether_portal_default_delay is 0) also stop the fall-reset ray.
 */
@Mixin(ClipContext.Block.class)
public abstract class ClipContextBlockMixin {
    @Inject(method = "get", at = @At("HEAD"), cancellable = true)
    private void vbp$portalFallReset(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context, CallbackInfoReturnable<VoxelShape> cir) {
        if ((Object) this != ClipContext.Block.FALLDAMAGE_RESETTING || state.is(BlockTags.FALL_DAMAGE_RESETTING)
                || !(context instanceof EntityCollisionContext entityContext) || !ParityConfig.on(ParityConfig.NATIVE_PORTAL_FALL_RESET)) {
            return;
        }
        Entity entity = entityContext.getEntity();
        if (entity == null || entity.getType() != EntityType.PLAYER) {
            return;
        }
        if (state.is(Blocks.END_GATEWAY) || state.is(Blocks.END_PORTAL)) {
            cir.setReturnValue(Shapes.block());
        } else if (level instanceof ServerLevel serverLevel && state.is(Blocks.NETHER_PORTAL)
                && serverLevel.getGameRules().getInt(GameRules.RULE_PLAYERS_NETHER_PORTAL_DEFAULT_DELAY) == 0) {
            cir.setReturnValue(Shapes.block());
        }
    }
}
