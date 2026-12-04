package com.coolfreeze23.vbparity.sweep.env.mixin;

import com.coolfreeze23.vbparity.sweep.env.TimeCheckClockCodec;
import com.coolfreeze23.vbparity.sweep.env.EnvRuntime;
import com.coolfreeze23.vbparity.systems.time.ServerClocks;
import com.coolfreeze23.vbparity.systems.time.TimeRegistries;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.serialization.MapCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.TimeCheck;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native {@code minecraft:time_check} has a {@code clock} (a world clock) and tests that clock's total ticks. The 1.21.1
 * record has no field for it, so the codec keeps the decoded clock next to the condition (and writes it back), and the
 * test reads that clock (native ClockManager.getTotalTicks) while {@code native_time} is on. Without a {@code clock}
 * (1.21.1 data) the overworld clock is used, which is the 1.21.1 day time, so old datapacks keep loading and working.
 */
@Mixin(TimeCheck.class)
public abstract class TimeCheckClockMixin {
    @Shadow
    public abstract java.util.Optional<Long> period();

    @Shadow
    public abstract net.minecraft.world.level.storage.loot.IntRange value();

    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE",
            target = "Lcom/mojang/serialization/codecs/RecordCodecBuilder;mapCodec(Ljava/util/function/Function;)Lcom/mojang/serialization/MapCodec;"))
    private static MapCodec<TimeCheck> vbparity$withClock(MapCodec<TimeCheck> inner) {
        return new TimeCheckClockCodec(inner);
    }

    @Inject(method = "test(Lnet/minecraft/world/level/storage/loot/LootContext;)Z", at = @At("HEAD"), cancellable = true)
    private void vbparity$clockTime(LootContext context, CallbackInfoReturnable<Boolean> cir) {
        ResourceLocation clock = TimeCheckClockCodec.CLOCKS.get((TimeCheck) (Object) this);
        if (clock == null || clock.equals(TimeRegistries.OVERWORLD.location()) || !ServerClocks.enabled()) {
            return;
        }
        ServerLevel level = context.getLevel();
        long time = EnvRuntime.clockTicks(level, clock);
        if (this.period().isPresent()) {
            time %= this.period().get();
        }
        cir.setReturnValue(this.value().test(context, (int) time));
    }
}
