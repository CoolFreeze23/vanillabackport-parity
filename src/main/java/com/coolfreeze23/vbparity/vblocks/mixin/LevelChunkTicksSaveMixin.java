package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Queue;
import java.util.function.Function;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.ticks.LevelChunkTicks;
import net.minecraft.world.ticks.SavedTick;
import net.minecraft.world.ticks.ScheduledTick;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Trace S-NEW-5 (native_block_update_order): native LevelChunkTicks.pack saves the scheduled ticks sorted by their
 * sub-tick order, so same-tick, same-priority ticks keep their order across a chunk reload; 1.21.1 saves them in the
 * priority queue's array order.
 */
@Mixin(LevelChunkTicks.class)
public abstract class LevelChunkTicksSaveMixin<T> {
    @Shadow
    @Final
    private Queue<ScheduledTick<T>> tickQueue;

    @Shadow
    @Nullable
    private List<SavedTick<T>> pendingTicks;

    @Inject(method = "save", at = @At("HEAD"), cancellable = true)
    private void vbp$sortedSave(long gameTime, Function<T, String> idGetter, CallbackInfoReturnable<ListTag> cir) {
        if (!ParityConfig.NATIVE_BLOCK_UPDATE_ORDER.get()) {
            return;
        }
        ListTag list = new ListTag();
        if (this.pendingTicks != null) {
            for (SavedTick<T> saved : this.pendingTicks) {
                list.add(saved.save(idGetter));
            }
        }
        List<ScheduledTick<T>> sorted = new ArrayList<>(this.tickQueue);
        sorted.sort(Comparator.comparingLong(ScheduledTick::subTickOrder));
        for (ScheduledTick<T> tick : sorted) {
            list.add(SavedTick.saveTick(tick, idGetter, gameTime));
        }
        cir.setReturnValue(list);
    }
}
