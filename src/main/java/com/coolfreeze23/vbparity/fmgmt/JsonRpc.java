package com.coolfreeze23.vbparity.fmgmt;

import com.coolfreeze23.vbparity.fmgmt.internalapi.MinecraftApi;
import com.coolfreeze23.vbparity.fmgmt.notifications.NotificationManager;
import com.coolfreeze23.vbparity.fmgmt.security.AuthenticationHandler;
import com.coolfreeze23.vbparity.fmgmt.security.JsonRpcSslContextProvider;
import com.coolfreeze23.vbparity.fmgmt.security.SecurityConfig;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.core.Sw;
import com.google.common.net.HostAndPort;
import com.mojang.logging.LogUtils;
import io.netty.handler.ssl.SslContext;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/** Starts the management server from server.properties, as the current game's {@code JsonRpc.create} does. */
public class JsonRpc {
    private static final Logger LOGGER = LogUtils.getLogger();

    @Nullable
    public static ManagementServer create(ManagementProperties properties, NotificationManager notificationManager) {
        if (!Sw.on(ParityConfig.NATIVE_MANAGEMENT_SERVER) || !properties.vbp$managementServerEnabled()) {
            return null;
        }
        String managementServerSecret = properties.vbp$managementServerSecret();
        if (!SecurityConfig.isValid(managementServerSecret)) {
            throw new IllegalStateException("Invalid management server secret, must be 40 alphanumeric characters");
        }
        String managementHost = properties.vbp$managementServerHost();
        int managementPort = properties.vbp$managementServerPort();
        HostAndPort hostAndPort = HostAndPort.fromParts(managementHost, managementPort);
        SecurityConfig securityConfig = new SecurityConfig(managementServerSecret);
        String allowedOrigins = properties.vbp$managementServerAllowedOrigins();
        AuthenticationHandler authenticationHandler = new AuthenticationHandler(securityConfig, allowedOrigins);
        LOGGER.info("Starting json RPC server on {}", hostAndPort);
        ManagementServer jsonRpcServer = new ManagementServer(hostAndPort, authenticationHandler);
        MinecraftApi minecraftApi = MinecraftApi.of(notificationManager);
        minecraftApi.notificationManager().registerService(new JsonRpcNotificationService(minecraftApi, jsonRpcServer));
        if (properties.vbp$managementServerTlsEnabled()) {
            SslContext sslContext = createSslContext(properties);
            jsonRpcServer.startWithTls(minecraftApi, sslContext);
        } else {
            jsonRpcServer.startWithoutTls(minecraftApi);
        }
        jsonRpcServer.scheduleHeartbeat(notificationManager, properties.vbp$statusHeartbeatInterval());
        return jsonRpcServer;
    }

    private static SslContext createSslContext(ManagementProperties properties) {
        try {
            return JsonRpcSslContextProvider.createFrom(properties.vbp$managementServerTlsKeystore(), properties.vbp$managementServerTlsKeystorePassword());
        } catch (Exception e) {
            JsonRpcSslContextProvider.printInstructions();
            throw new IllegalStateException("Failed to configure TLS for the server management protocol", e);
        }
    }
}
