package com.coolfreeze23.vbparity.fmgmt.mixin;

import com.coolfreeze23.vbparity.fmgmt.ManagementProperties;
import com.coolfreeze23.vbparity.fmgmt.security.SecurityConfig;
import com.coolfreeze23.vbparity.shared.ParityConfig;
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
 * FIN-SERVER-21: the current game's management server properties with its keys and defaults. Reading them through
 * {@code Settings.get} also writes them into server.properties (a missing secret is generated and saved), as native does.
 */
@Mixin(DedicatedServerProperties.class)
public abstract class DedicatedServerPropertiesManagementMixin extends Settings<DedicatedServerProperties> implements ManagementProperties {
    @Unique
    private boolean vbp$managementServerEnabled;
    @Unique
    private String vbp$managementServerHost = "localhost";
    @Unique
    private int vbp$managementServerPort;
    @Unique
    private String vbp$managementServerSecret = "";
    @Unique
    private boolean vbp$managementServerTlsEnabled = true;
    @Unique
    private String vbp$managementServerTlsKeystore = "";
    @Unique
    private String vbp$managementServerTlsKeystorePassword = "";
    @Unique
    private String vbp$managementServerAllowedOrigins = "";
    @Unique
    private int vbp$statusHeartbeatInterval;

    private DedicatedServerPropertiesManagementMixin(Properties properties) {
        super(properties);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void vbp$readManagementProperties(Properties properties, CallbackInfo ci) {
        if (Sw.on(ParityConfig.NATIVE_MANAGEMENT_SERVER)) {
            this.vbp$managementServerEnabled = this.get("management-server-enabled", false);
            this.vbp$managementServerHost = this.get("management-server-host", "localhost");
            this.vbp$managementServerPort = this.get("management-server-port", 0);
            this.vbp$managementServerSecret = this.get("management-server-secret", SecurityConfig.generateSecretKey());
            this.vbp$managementServerTlsEnabled = this.get("management-server-tls-enabled", true);
            this.vbp$managementServerTlsKeystore = this.get("management-server-tls-keystore", "");
            this.vbp$managementServerTlsKeystorePassword = this.get("management-server-tls-keystore-password", "");
            this.vbp$managementServerAllowedOrigins = this.get("management-server-allowed-origins", "");
            this.vbp$statusHeartbeatInterval = this.get("status-heartbeat-interval", 0);
        }
    }

    @Override
    public boolean vbp$managementServerEnabled() {
        return this.vbp$managementServerEnabled;
    }

    @Override
    public String vbp$managementServerHost() {
        return this.vbp$managementServerHost;
    }

    @Override
    public int vbp$managementServerPort() {
        return this.vbp$managementServerPort;
    }

    @Override
    public String vbp$managementServerSecret() {
        return this.vbp$managementServerSecret;
    }

    @Override
    public boolean vbp$managementServerTlsEnabled() {
        return this.vbp$managementServerTlsEnabled;
    }

    @Override
    public String vbp$managementServerTlsKeystore() {
        return this.vbp$managementServerTlsKeystore;
    }

    @Override
    public String vbp$managementServerTlsKeystorePassword() {
        return this.vbp$managementServerTlsKeystorePassword;
    }

    @Override
    public String vbp$managementServerAllowedOrigins() {
        return this.vbp$managementServerAllowedOrigins;
    }

    @Override
    public int vbp$statusHeartbeatInterval() {
        return this.vbp$statusHeartbeatInterval;
    }
}
