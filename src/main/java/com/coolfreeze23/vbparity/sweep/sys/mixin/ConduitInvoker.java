package com.coolfreeze23.vbparity.sweep.sys.mixin;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.ConduitBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Test access to the conduit's target update (the attack step of serverTick). */
@Mixin(ConduitBlockEntity.class)
public interface ConduitInvoker {
    @Invoker("updateDestroyTarget")
    static void vbp$updateDestroyTarget(Level level, BlockPos pos, BlockState state, List<BlockPos> positions, ConduitBlockEntity be) {
        throw new AssertionError();
    }
}
