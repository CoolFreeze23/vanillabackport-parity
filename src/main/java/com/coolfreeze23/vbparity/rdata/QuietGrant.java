package com.coolfreeze23.vbparity.rdata;

import com.coolfreeze23.vbparity.rdata.mixin.PlayerAdvancementsAccessor;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;

/**
 * DATA-A02: {@code /advancement grant <targets> everything} sends its progress without toasts. Native sends it with
 * {@code showAdvancements=false}. A client with this mod gets exactly that ({@code ldata/QuietAdvancements}); the 1.21.1
 * protocol has no such flag, so for other clients the grant's progress goes out in a reset
 * packet (the full visible tree and progress), on which the client never adds toasts. Pending progress from before the
 * command is flushed normally first, as native's first {@code flushDirty(player, true)}.
 */
public final class QuietGrant {
    /** Set while the {@code grant … everything} command runs. */
    public static final ThreadLocal<Boolean> ACTIVE = ThreadLocal.withInitial(() -> false);

    private QuietGrant() {
    }

    public static void before(ServerPlayer player) {
        player.getAdvancements().flushDirty(player);
    }

    public static void after(ServerPlayer player) {
        // native: a normal update packet with showAdvancements=false, for clients that can take it (ldata/QuietAdvancements)
        if (com.coolfreeze23.vbparity.ldata.QuietAdvancements.canSendQuietly(player)) {
            com.coolfreeze23.vbparity.ldata.QuietAdvancements.flushQuietly(player);
            return;
        }
        PlayerAdvancements advancements = player.getAdvancements();
        PlayerAdvancementsAccessor access = (PlayerAdvancementsAccessor) advancements;
        access.vbp$setFirstPacket(true);
        access.vbp$visible().clear();
        for (AdvancementNode root : access.vbp$tree().roots()) {
            access.vbp$rootsToUpdate().add(root);
        }
        advancements.flushDirty(player);
    }
}
