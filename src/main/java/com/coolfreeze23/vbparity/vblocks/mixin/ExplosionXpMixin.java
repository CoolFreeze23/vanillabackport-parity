package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.RedStoneOreBlock;
import net.minecraft.world.level.block.SculkCatalystBlock;
import net.minecraft.world.level.block.SculkSensorBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Trace D-NEW-2: native spawnAfterBreak of RedStoneOreBlock (1-5), SculkCatalystBlock (5) and SculkSensorBlock (5)
 * drops the XP when dropExperience is true. NeoForge moved it into getExpDrop, which only the break event reads, so
 * an explosion a player caused (the only caller passing true: BlockBehaviour.onExplosionHit) dropped none.
 * DropExperienceBlock: {@link DropExperienceXpMixin}.
 */
@Mixin({RedStoneOreBlock.class, SculkCatalystBlock.class, SculkSensorBlock.class})
public abstract class ExplosionXpMixin {
    @Inject(method = "spawnAfterBreak", at = @At("TAIL"))
    private void vbp$explosionXp(BlockState state, ServerLevel level, BlockPos pos, ItemStack stack, boolean dropExperience, CallbackInfo ci) {
        if (dropExperience && ParityConfig.NATIVE_EXPLOSION_XP.get()) {
            ((BlockXpInvoker) this).vbp$tryDropExperience(level, pos, stack, (Object) this instanceof RedStoneOreBlock ? UniformInt.of(1, 5) : ConstantInt.of(5));
        }
    }
}
