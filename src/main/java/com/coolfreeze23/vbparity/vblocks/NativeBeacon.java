package com.coolfreeze23.vbparity.vblocks;

import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.inventory.BeaconMenu;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import org.jetbrains.annotations.Nullable;

/** Trace E-NEW-3: native BeaconBlockEntity.validateEffects / getRequiredLevelsFor and BeaconMenu.updateEffects' result. */
public final class NativeBeacon {
    private NativeBeacon() {
    }

    public static boolean validateEffects(@Nullable Holder<MobEffect> primary, @Nullable Holder<MobEffect> secondary, int levels) {
        if (secondary != null && levels < 4) {
            return false;
        }
        int primaryLevel = requiredLevels(primary);
        int secondaryLevel = requiredLevels(secondary);
        if (primaryLevel > levels || secondaryLevel > levels) {
            return false;
        }
        return primaryLevel >= 4 ? false : secondaryLevel == 0 || secondaryLevel >= 4 || primary.equals(secondary);
    }

    private static int requiredLevels(@Nullable Holder<MobEffect> effect) {
        if (effect == null) {
            return 0;
        }
        for (int i = 0; i < BeaconBlockEntity.BEACON_EFFECTS.size(); i++) {
            List<Holder<MobEffect>> forLevel = BeaconBlockEntity.BEACON_EFFECTS.get(i);
            if (forLevel.contains(effect)) {
                return i + 1;
            }
        }
        return Integer.MAX_VALUE;
    }

    /** True when native updateEffects would return true (payment present and a valid pair). */
    public static boolean wouldAccept(BeaconMenu menu, Optional<Holder<MobEffect>> primary, Optional<Holder<MobEffect>> secondary) {
        return menu.hasPayment() && validateEffects(primary.orElse(null), secondary.orElse(null), menu.getLevels());
    }
}
