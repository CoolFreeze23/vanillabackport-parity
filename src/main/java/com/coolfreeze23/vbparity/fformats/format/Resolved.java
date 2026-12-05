package com.coolfreeze23.vbparity.fformats.format;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

/**
 * The layers one item resolves to (native ItemStackRenderState): each is a model, a special renderer, the missing model, or
 * a stack drawn the 1.21.1 way (the selected item of a bundle that has no item definition of its own).
 */
public final class Resolved {
    public enum Kind {
        MODEL,
        SPECIAL,
        MISSING,
        LEGACY
    }

    public enum Foil {
        NONE,
        STANDARD,
        SPECIAL
    }

    public record Layer(Kind kind, @Nullable ResourceLocation model, @Nullable ModelNode.Special special, @Nullable Object argument,
                        Matrix4f transform, int[] tints, Foil foil, @Nullable ItemStack legacyStack) {
    }

    public final List<Layer> layers = new ArrayList<>(2);
    /** Native ItemStackRenderState.isOversizedInGui; 1.21.1 never clips items to their slot, so it is only recorded. */
    public boolean oversizedInGui;

    public boolean isEmpty() {
        return this.layers.isEmpty();
    }

    /** The ids of the models and special models used, in order (for tests and debugging). */
    public List<String> describe() {
        List<String> out = new ArrayList<>(this.layers.size());
        for (Layer layer : this.layers) {
            out.add(switch (layer.kind()) {
                case MODEL -> String.valueOf(layer.model());
                case SPECIAL -> "special:" + specialName(layer.special());
                case MISSING -> "missing";
                case LEGACY -> "legacy:" + layer.legacyStack().getItem();
            });
        }
        return out;
    }

    private static String specialName(ModelNode.Special special) {
        return special.model().getClass().getSimpleName().toLowerCase(java.util.Locale.ROOT);
    }
}
