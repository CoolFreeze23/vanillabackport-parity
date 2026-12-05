package com.coolfreeze23.vbparity.fmgmt.security;

import com.google.common.collect.Sets;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;
import java.util.Set;
import org.jetbrains.annotations.Nullable;

/**
 * The current game's management-server authentication: a bearer token in {@code Authorization}, or
 * {@code Sec-WebSocket-Protocol: minecraft-v1,<secret>} from an allowed {@code Origin}. The WebSocket codec calls it for
 * every HTTP request before the upgrade, and adds {@code sec-websocket-protocol: minecraft-v1} to the 101 reply when the
 * token came in that header.
 */
public class AuthenticationHandler {
    public static final String SUBPROTOCOL_VALUE = "minecraft-v1";
    private static final String SUBPROTOCOL_HEADER_PREFIX = "minecraft-v1,";
    public static final String BEARER_PREFIX = "Bearer ";
    private final SecurityConfig securityConfig;
    private final Set<String> allowedOrigins;

    public AuthenticationHandler(SecurityConfig securityConfig, String allowedOrigins) {
        this.securityConfig = securityConfig;
        this.allowedOrigins = Sets.newHashSet(allowedOrigins.split(","));
    }

    /** @param headers request headers with lower-case names (first value of each). */
    public SecurityCheckResult performSecurityChecks(Map<String, String> headers) {
        String tokenInAuthorizationHeader = this.parseTokenInAuthorizationHeader(headers);
        if (tokenInAuthorizationHeader != null) {
            return this.isValidApiKey(tokenInAuthorizationHeader) ? SecurityCheckResult.allowed() : SecurityCheckResult.denied("Invalid API key");
        }
        String tokenInSecWebsocketProtocolHeader = this.parseTokenInSecWebsocketProtocolHeader(headers);
        if (tokenInSecWebsocketProtocolHeader != null) {
            if (!this.isAllowedOriginHeader(headers)) {
                return SecurityCheckResult.denied("Origin Not Allowed");
            }
            return this.isValidApiKey(tokenInSecWebsocketProtocolHeader) ? SecurityCheckResult.allowed(true) : SecurityCheckResult.denied("Invalid API key");
        }
        return SecurityCheckResult.denied("Missing API key");
    }

    private boolean isAllowedOriginHeader(Map<String, String> headers) {
        String originHeader = headers.get("origin");
        return originHeader != null && !originHeader.isEmpty() && this.allowedOrigins.contains(originHeader);
    }

    @Nullable
    private String parseTokenInAuthorizationHeader(Map<String, String> headers) {
        String authHeader = headers.get("authorization");
        return authHeader != null && authHeader.startsWith(BEARER_PREFIX) ? authHeader.substring(BEARER_PREFIX.length()).trim() : null;
    }

    @Nullable
    private String parseTokenInSecWebsocketProtocolHeader(Map<String, String> headers) {
        String authHeader = headers.get("sec-websocket-protocol");
        return authHeader != null && authHeader.startsWith(SUBPROTOCOL_HEADER_PREFIX) ? authHeader.substring(SUBPROTOCOL_HEADER_PREFIX.length()).trim() : null;
    }

    public boolean isValidApiKey(String suppliedKey) {
        if (suppliedKey.isEmpty()) {
            return false;
        }
        byte[] suppliedKeyBytes = suppliedKey.getBytes(StandardCharsets.UTF_8);
        byte[] configuredKeyBytes = this.securityConfig.secretKey().getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(suppliedKeyBytes, configuredKeyBytes);
    }

    public static String unauthorizedBody(String reason) {
        return "{\"error\":\"Unauthorized\",\"message\":\"" + reason + "\"}";
    }

    public record SecurityCheckResult(boolean isAllowed, @Nullable String reason, boolean isTokenSentInSecWebsocketProtocol) {
        public static SecurityCheckResult allowed() {
            return new SecurityCheckResult(true, null, false);
        }

        public static SecurityCheckResult allowed(boolean tokenSentInSecWebsocketProtocol) {
            return new SecurityCheckResult(true, null, tokenSentInSecWebsocketProtocol);
        }

        public static SecurityCheckResult denied(String reason) {
            return new SecurityCheckResult(false, reason, false);
        }
    }
}
