package com.coolfreeze23.vbparity.animals.bee.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** PAS-FA-11: an explosion that hits a hive or nest angers the bees around it, as native onExplosionHit does. */
@Mixin(BeehiveBlock.class)
public abstract class BeehiveBlockMixin extends BaseEntityBlock {
    protected BeehiveBlockMixin(Properties properties) {
        super(properties);
    }

    @Shadow
    private void angerNearbyBees(Level level, BlockPos pos) {
        throw new AssertionError();
    }

    @Override
    protected void onExplosionHit(BlockState state, Level level, BlockPos pos, Explosion explosion, BiConsumer<ItemStack, BlockPos> dropConsumer) {
        super.onExplosionHit(state, level, pos, explosion, dropConsumer);
        if (ParityConfig.NATIVE_BEEHIVE_EXPLOSION_ANGER.get() && !level.isClientSide) {
            this.angerNearbyBees(level, pos);
        }
    }
}
