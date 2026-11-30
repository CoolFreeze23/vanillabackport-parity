package com.coolfreeze23.vbparity.vhand;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.Objects;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.world.item.ItemStack;

/** First-person hand and swing parity with the current game (switch {@code native_hand_animation}). */
public final class NativeHand {
    private NativeHand() {
    }

    public static boolean on() {
        return ParityConfig.SPEC.isLoaded() && ParityConfig.NATIVE_HAND_ANIMATION.get();
    }

    /**
     * Native ItemStack.matchesIgnoringComponents(a, b, DataComponentType::ignoreSwapAnimation): same count, item and
     * component set, values equal except for the components that ignore the swap animation (only minecraft:damage).
     */
    public static boolean sameIgnoringSwapComponents(ItemStack a, ItemStack b) {
        if (a == b) {
            return true;
        } else if (a.getCount() != b.getCount()) {
            return false;
        } else if (!a.is(b.getItem())) {
            return false;
        } else if (a.isEmpty() && b.isEmpty()) {
            return true;
        }
        DataComponentMap ca = a.getComponents();
        DataComponentMap cb = b.getComponents();
        if (ca.size() != cb.size()) {
            return false;
        }
        for (TypedDataComponent<?> component : ca) {
            Object other = cb.get(component.type());
            if (other == null) {
                return false;
            }
            if (!Objects.equals(component.value(), other) && component.type() != DataComponents.DAMAGE) {
                return false;
            }
        }
        return true;
    }
}
