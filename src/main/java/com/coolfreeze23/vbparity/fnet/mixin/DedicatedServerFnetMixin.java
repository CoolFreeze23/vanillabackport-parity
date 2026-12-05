package com.coolfreeze23.vbparity.fnet.mixin;

import com.coolfreeze23.vbparity.fnet.CodeOfConduct;
import java.nio.file.Path;
import java.util.Map;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.dedicated.DedicatedServerProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** FIN-SERVER-20: native {@code DedicatedServer.<init>} reads the Code of Conduct texts when the property is on. */
@Mixin(DedicatedServer.class)
public abstract class DedicatedServerFnetMixin implements CodeOfConduct.Host {
    @Unique
    private Map<String, String> vbp$codeOfConducts = Map.of();

    @Shadow
    public abstract DedicatedServerProperties getProperties();

    @Inject(method = "<init>", at = @At("TAIL"))
    private void vbp$readCodeOfConducts(CallbackInfo ci) {
        if (CodeOfConduct.on() && this.getProperties() instanceof CodeOfConduct.Properties properties && properties.vbp$codeOfConduct()) {
            this.vbp$codeOfConducts = CodeOfConduct.read(Path.of("codeofconduct"));
        }
    }

    @Override
    public Map<String, String> vbp$codeOfConducts() {
        return this.vbp$codeOfConducts;
    }
}
