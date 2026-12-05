package com.coolfreeze23.vbparity.fcmd;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;

/**
 * The current game's {@code InvertableSetOptionState} for the selector {@code type=} option: a positive element is only
 * allowed first and closes the option; negated elements and tags may repeat, but the same tag only once.
 */
public final class TypeOptionState {
    private enum Limitation {
        NONE,
        SINGLE,
        MULTIPLE
    }

    private Limitation state = Limitation.NONE;
    private final Set<ResourceLocation> tags = new HashSet<>();

    public boolean canParsePositiveElement() {
        return this.state == Limitation.NONE;
    }

    public boolean canParseNegativeElement() {
        return this.state != Limitation.SINGLE;
    }

    public boolean canParseAnyTag() {
        return this.state != Limitation.SINGLE;
    }

    public boolean canParseTag(ResourceLocation tag) {
        return this.canParseAnyTag() && !this.tags.contains(tag);
    }

    public boolean canParseAny() {
        return this.state != Limitation.SINGLE;
    }

    public boolean canParseElement(boolean inverted) {
        return inverted ? this.canParseNegativeElement() : this.canParsePositiveElement();
    }

    public void markParsedTag(ResourceLocation tag) {
        this.state = Limitation.MULTIPLE;
        this.tags.add(tag);
    }

    public void markParsedElement(boolean inverted) {
        this.state = inverted ? Limitation.MULTIPLE : Limitation.SINGLE;
    }
}
