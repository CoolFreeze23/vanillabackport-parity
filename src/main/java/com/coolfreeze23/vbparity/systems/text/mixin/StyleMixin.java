package com.coolfreeze23.vbparity.systems.text.mixin;

import com.coolfreeze23.vbparity.systems.text.NativeShadow;
import com.coolfreeze23.vbparity.systems.text.StyleShadowHolder;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.Objects;
import net.minecraft.network.chat.Style;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * SYS-28. The current game's {@code shadowColor} style field: carried by every {@code with...}/{@code apply...} method
 * like the native ones carry it ({@code applyTo} prefers this style's colour, then the other's), and part of equality.
 */
@Mixin(Style.class)
public abstract class StyleMixin implements StyleShadowHolder {
    @Unique
    @Nullable
    private Integer vbp$shadowColor;

    @Override
    @Nullable
    public Integer vbp$getShadowColor() {
        return this.vbp$shadowColor;
    }

    @Override
    public void vbp$setShadowColor(@Nullable Integer argb) {
        this.vbp$shadowColor = argb;
    }

    @ModifyReturnValue(method = {"withColor(Lnet/minecraft/network/chat/TextColor;)Lnet/minecraft/network/chat/Style;", "withBold", "withItalic",
        "withUnderlined", "withStrikethrough", "withObfuscated", "withClickEvent", "withHoverEvent", "withInsertion", "withFont", "applyFormat",
        "applyLegacyFormat", "applyFormats"}, at = @At("RETURN"))
    private Style vbp$keepShadow(Style result) {
        return NativeShadow.carry(result, this.vbp$shadowColor, (Style) (Object) this);
    }

    @ModifyReturnValue(method = "applyTo", at = @At("RETURN"))
    private Style vbp$applyToShadow(Style result, @Local(argsOnly = true) Style other) {
        Integer desired = this.vbp$shadowColor != null ? this.vbp$shadowColor : NativeShadow.get(other);
        return NativeShadow.carry(result, desired, (Style) (Object) this, other);
    }

    @ModifyReturnValue(method = "equals", at = @At("RETURN"))
    private boolean vbp$shadowEquals(boolean equal, @Local(argsOnly = true) Object other) {
        if (!equal || other == (Object) this || !(other instanceof Style style)) {
            return equal;
        }
        return Objects.equals(this.vbp$shadowColor, NativeShadow.get(style));
    }
}
