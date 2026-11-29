package com.coolfreeze23.vbparity.systems.time.mixin;

import com.coolfreeze23.vbparity.systems.time.WorldBorderTicks;
import com.mojang.serialization.DynamicLike;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.border.WorldBorder;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * SYS-21 saves: with border time in ticks, level.dat keeps the 1.21.1 keys in 1.21.1 units and adds the tick keys; a
 * save without tick keys is upgraded like native (warning time x20, lerp time copied). See WorldBorderTicks.
 */
@Mixin(WorldBorder.Settings.class)
public abstract class BorderSettingsMixin {
    @Shadow
    @Final
    private int warningTime;
    @Shadow
    @Final
    private long sizeLerpTime;

    @Inject(method = "read", at = @At("RETURN"), cancellable = true)
    private static void vbp$readTicks(DynamicLike<?> dynamic, WorldBorder.Settings defaultValue, CallbackInfoReturnable<WorldBorder.Settings> cir) {
        if (!WorldBorderTicks.serverTicks()) {
            return;
        }
        WorldBorder.Settings s = cir.getReturnValue();
        int warning = dynamic.get(WorldBorderTicks.WARNING_TICKS_KEY).result().isPresent()
                ? dynamic.get(WorldBorderTicks.WARNING_TICKS_KEY).asInt(0) : s.getWarningTime() * 20;
        long lerp = dynamic.get(WorldBorderTicks.LERP_TICKS_KEY).result().isPresent()
                ? dynamic.get(WorldBorderTicks.LERP_TICKS_KEY).asLong(0L) : s.getSizeLerpTime();
        cir.setReturnValue(BorderSettingsInvoker.vbp$create(s.getCenterX(), s.getCenterZ(), s.getDamagePerBlock(), s.getSafeZone(),
                s.getWarningBlocks(), warning, s.getSize(), lerp, s.getSizeLerpTarget()));
    }

    @Inject(method = "write", at = @At("TAIL"))
    private void vbp$writeTicks(CompoundTag nbt, CallbackInfo ci) {
        if (WorldBorderTicks.serverTicks()) {
            WorldBorderTicks.writeTicks(nbt, this.warningTime, this.sizeLerpTime);
        }
    }
}
