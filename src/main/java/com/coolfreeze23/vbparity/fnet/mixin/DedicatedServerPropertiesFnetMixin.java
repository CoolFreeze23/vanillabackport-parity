package com.coolfreeze23.vbparity.fnet.mixin;

import com.coolfreeze23.vbparity.fnet.CodeOfConduct;
import com.coolfreeze23.vbparity.fnet.SpamThrottle;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.Properties;
import net.minecraft.server.dedicated.DedicatedServerProperties;
import net.minecraft.server.dedicated.Settings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The current game's server properties of this branch: {@code enable-code-of-conduct} (default false, FIN-SERVER-20)
 * and {@code chat-spam-threshold-seconds} / {@code command-spam-threshold-seconds} (default 10, FIN-SERVER-30). Read
 * through {@code Settings.get}, so they are written into server.properties like every native property.
 */
@Mixin(DedicatedServerProperties.class)
public abstract class DedicatedServerPropertiesFnetMixin extends Settings<DedicatedServerProperties>
    implements CodeOfConduct.Properties, SpamThrottle.Properties {
    @Unique
    private boolean vbp$codeOfConduct;
    @Unique
    private int vbp$chatSpamThresholdSeconds = 10;
    @Unique
    private int vbp$commandSpamThresholdSeconds = 10;

    private DedicatedServerPropertiesFnetMixin(Properties properties) {
        super(properties);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void vbp$readFnetProperties(Properties properties, CallbackInfo ci) {
        if (ParityConfig.on(ParityConfig.NATIVE_CODE_OF_CONDUCT)) {
            this.vbp$codeOfConduct = this.get("enable-code-of-conduct", false);
        }
        if (ParityConfig.on(ParityConfig.NATIVE_SPAM_THROTTLE)) {
            this.vbp$commandSpamThresholdSeconds = this.get("command-spam-threshold-seconds", 10);
            this.vbp$chatSpamThresholdSeconds = this.get("chat-spam-threshold-seconds", 10);
        }
    }

    @Override
    public boolean vbp$codeOfConduct() {
        return this.vbp$codeOfConduct;
    }

    @Override
    public int vbp$chatSpamThresholdSeconds() {
        return this.vbp$chatSpamThresholdSeconds;
    }

    @Override
    public int vbp$commandSpamThresholdSeconds() {
        return this.vbp$commandSpamThresholdSeconds;
    }
}
