package com.coolfreeze23.vbparity.systems.core.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.core.PauseWhenEmpty;
import com.coolfreeze23.vbparity.systems.core.Sw;
import java.util.Properties;
import net.minecraft.server.dedicated.DedicatedServerProperties;
import net.minecraft.server.dedicated.Settings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * SYS-05: the current game's {@code pause-when-empty-seconds} server property (default 60). Reading it through
 * {@code Settings.get} also writes it into server.properties, as every native property is.
 */
@Mixin(DedicatedServerProperties.class)
public abstract class DedicatedServerPropertiesMixin extends Settings<DedicatedServerProperties> implements PauseWhenEmpty.Properties {
    @Unique
    private int vbp$pauseWhenEmptySeconds;

    private DedicatedServerPropertiesMixin(Properties properties) {
        super(properties);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void vbp$readPauseWhenEmpty(Properties properties, CallbackInfo ci) {
        if (Sw.on(ParityConfig.NATIVE_PAUSE_WHEN_EMPTY)) {
            this.vbp$pauseWhenEmptySeconds = this.get("pause-when-empty-seconds", 60);
        }
    }

    @Override
    public int vbp$pauseWhenEmptySeconds() {
        return this.vbp$pauseWhenEmptySeconds;
    }
}
