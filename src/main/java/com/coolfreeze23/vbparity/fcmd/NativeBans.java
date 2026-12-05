package com.coolfreeze23.vbparity.fcmd;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.server.players.BanListEntry;

/**
 * FIN-SERVER-24 / FIN-SERVER-09 (2). The current game's {@code BanListEntry.getReasonMessage}: a ban without a reason
 * shows {@code multiplayer.disconnect.banned.reason.default}. 1.21.1 clients lack that key, so it carries the English
 * text as its fallback.
 */
public final class NativeBans {
    public static final String DEFAULT_REASON_KEY = "multiplayer.disconnect.banned.reason.default";
    public static final String DEFAULT_REASON_TEXT = "Banned by an operator.";

    private NativeBans() {
    }

    public static boolean on() {
        return ParityConfig.on(ParityConfig.NATIVE_BAN_REASON);
    }

    public static boolean isDefault(BanListEntry<?> entry) {
        return ((BanReasonHolder) entry).vbp$defaultReason();
    }

    public static Component reasonMessage(BanListEntry<?> entry) {
        return isDefault(entry) ? Component.translatableWithFallback(DEFAULT_REASON_KEY, DEFAULT_REASON_TEXT) : Component.literal(entry.getReason());
    }
}
