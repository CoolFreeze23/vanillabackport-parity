package com.coolfreeze23.vbparity.systems.text;

import org.jetbrains.annotations.Nullable;

/** SYS-28. The current game's {@code Style.shadowColor} (ARGB), added to 1.21.1 styles. */
public interface StyleShadowHolder {
    @Nullable
    Integer vbp$getShadowColor();

    void vbp$setShadowColor(@Nullable Integer argb);
}
