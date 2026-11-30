package com.coolfreeze23.vbparity.engine.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import org.spongepowered.asm.mixin.Mixin;

/**
 * ENG-D03: native JukeboxBlockEntity.setRemoved: whenever the block entity goes away (broken, replaced, chunk unloaded on
 * either side) it emits jukebox_stop_play (allays stop dancing) and level event 1011 (the client stops the song).
 */
@Mixin(JukeboxBlockEntity.class)
public abstract class JukeboxRemovalMixin extends BlockEntity {
    protected JukeboxRemovalMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (this.level != null && ParityConfig.on(ParityConfig.NATIVE_JUKEBOX_REMOVAL_STOP)) {
            this.level.gameEvent(GameEvent.JUKEBOX_STOP_PLAY, this.getBlockPos(), GameEvent.Context.of(this.getBlockState()));
            this.level.levelEvent(1011, this.getBlockPos(), 0);
        }
    }
}
