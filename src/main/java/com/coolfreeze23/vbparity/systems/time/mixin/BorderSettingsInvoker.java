package com.coolfreeze23.vbparity.systems.time.mixin;

import net.minecraft.world.level.border.WorldBorder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(WorldBorder.Settings.class)
public interface BorderSettingsInvoker {
    @Invoker("<init>")
    static WorldBorder.Settings vbp$create(double centerX, double centerZ, double damagePerBlock, double safeZone, int warningBlocks,
                                           int warningTime, double size, long sizeLerpTime, double sizeLerpTarget) {
        throw new AssertionError();
    }
}
