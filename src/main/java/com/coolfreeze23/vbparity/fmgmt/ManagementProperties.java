package com.coolfreeze23.vbparity.fmgmt;

import net.minecraft.server.dedicated.DedicatedServer;

/**
 * The current game's management server properties, read from server.properties with native keys and defaults
 * (implemented on {@code DedicatedServerProperties} by {@code DedicatedServerPropertiesManagementMixin}).
 */
public interface ManagementProperties {
    boolean vbp$managementServerEnabled();

    String vbp$managementServerHost();

    int vbp$managementServerPort();

    String vbp$managementServerSecret();

    boolean vbp$managementServerTlsEnabled();

    String vbp$managementServerTlsKeystore();

    String vbp$managementServerTlsKeystorePassword();

    String vbp$managementServerAllowedOrigins();

    int vbp$statusHeartbeatInterval();

    static ManagementProperties of(DedicatedServer server) {
        return (ManagementProperties) server.getProperties();
    }
}
