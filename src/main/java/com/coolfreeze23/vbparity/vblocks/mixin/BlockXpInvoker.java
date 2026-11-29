package com.coolfreeze23.vbparity.vblocks.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Block.class)
public interface BlockXpInvoker {
    @Invoker("tryDropExperience")
    void vbp$tryDropExperience(ServerLevel level, BlockPos pos, ItemStack heldItem, IntProvider amount);
}
