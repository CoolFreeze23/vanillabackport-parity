package com.coolfreeze23.vbparity.systems.text;

import com.coolfreeze23.vbparity.systems.text.mixin.StyleAccessor;
import java.util.Objects;
import net.minecraft.network.chat.Style;
import org.jetbrains.annotations.Nullable;

/** SYS-28. Reads and sets the current game's text shadow colour on a style; setting always makes a new style. */
public final class NativeShadow {
    private NativeShadow() {
    }

    @Nullable
    public static Integer get(Style style) {
        return ((StyleShadowHolder) (Object) style).vbp$getShadowColor();
    }

    /** A copy of the style with this shadow colour (never changes the given style, which may be shared). */
    public static Style withShadow(Style style, @Nullable Integer argb) {
        if (Objects.equals(get(style), argb)) {
            return style;
        }
        StyleAccessor acc = (StyleAccessor) (Object) style;
        Style copy = StyleAccessor.vbp$new(style.getColor(), acc.vbp$bold(), acc.vbp$italic(), acc.vbp$underlined(), acc.vbp$strikethrough(),
            acc.vbp$obfuscated(), style.getClickEvent(), style.getHoverEvent(), style.getInsertion(), style.getFont());
        ((StyleShadowHolder) (Object) copy).vbp$setShadowColor(argb);
        return copy;
    }

    /**
     * Gives a style built by a 1.21.1 {@code with...}/{@code apply...} method the shadow colour the current game's method
     * would give it. {@code result} is a style the method just created, or one of its inputs (then it is copied).
     */
    public static Style carry(Style result, @Nullable Integer desired, Style... inputs) {
        if (desired == null || Objects.equals(get(result), desired)) {
            return result;
        }
        if (result == Style.EMPTY) {
            return withShadow(result, desired);
        }
        for (Style input : inputs) {
            if (result == input) {
                return withShadow(result, desired);
            }
        }
        ((StyleShadowHolder) (Object) result).vbp$setShadowColor(desired);
        return result;
    }
}
