package com.coolfreeze23.vbparity.systems.time.mixin;

import com.coolfreeze23.vbparity.systems.time.WorldBorderTicks;
import net.minecraft.world.level.border.WorldBorder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * SYS-21: marks client-side borders (their time unit comes from the server), and gives a new world the native default
 * warning time of 300 ticks (15 s) when border time is in ticks.
 */
@Mixin(WorldBorder.class)
public abstract class WorldBorderMixin implements WorldBorderTicks.BorderDuck {
    @Unique
    private boolean vbp$clientSide;

    @Override
    public void vbp$setClientSide(boolean clientSide) {
        this.vbp$clientSide = clientSide;
    }

    @Override
    public boolean vbp$isClientSide() {
        return this.vbp$clientSide;
    }

    @ModifyVariable(method = "applySettings", at = @At("HEAD"), argsOnly = true)
    private WorldBorder.Settings vbp$nativeDefaults(WorldBorder.Settings settings) {
        if (settings == WorldBorder.DEFAULT_SETTINGS && WorldBorderTicks.ticksMode((WorldBorder) (Object) this)) {
            return BorderSettingsInvoker.vbp$create(settings.getCenterX(), settings.getCenterZ(), settings.getDamagePerBlock(), settings.getSafeZone(),
                    settings.getWarningBlocks(), WorldBorderTicks.NATIVE_DEFAULT_WARNING_TICKS, settings.getSize(), settings.getSizeLerpTime(),
                    settings.getSizeLerpTarget());
        }
        return settings;
    }
}
