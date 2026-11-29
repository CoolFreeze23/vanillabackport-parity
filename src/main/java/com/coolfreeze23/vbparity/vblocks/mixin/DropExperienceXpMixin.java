package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Trace D-NEW-2: native DropExperienceBlock.spawnAfterBreak drops xpRange XP when dropExperience is true (see ExplosionXpMixin). */
@Mixin(DropExperienceBlock.class)
public abstract class DropExperienceXpMixin {
    @Shadow
    @Final
    private IntProvider xpRange;

    @Inject(method = "spawnAfterBreak", at = @At("TAIL"))
    private void vbp$explosionXp(BlockState state, ServerLevel level, BlockPos pos, ItemStack stack, boolean dropExperience, CallbackInfo ci) {
        if (dropExperience && ParityConfig.NATIVE_EXPLOSION_XP.get()) {
            ((BlockXpInvoker) this).vbp$tryDropExperience(level, pos, stack, this.xpRange);
        }
    }
}
