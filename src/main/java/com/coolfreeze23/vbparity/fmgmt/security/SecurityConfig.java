package com.coolfreeze23.vbparity.fmgmt.security;

import java.security.SecureRandom;

/** The management server secret: 40 characters from [A-Za-z0-9], generated when server.properties has none. */
public record SecurityConfig(String secretKey) {
    private static final String SECRET_KEY_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";

    public static boolean isValid(String secretKey) {
        return !secretKey.isEmpty() && secretKey.matches("^[a-zA-Z0-9]{40}$");
    }

    public static String generateSecretKey() {
        SecureRandom random = new SecureRandom();
        StringBuilder key = new StringBuilder(40);
        for (int i = 0; i < 40; i++) {
            key.append(SECRET_KEY_CHARS.charAt(random.nextInt(SECRET_KEY_CHARS.length())));
        }
        return key.toString();
    }
}
