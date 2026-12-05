package com.coolfreeze23.vbparity.rem.text;

import com.coolfreeze23.vbparity.fdata.text.ObjectTextContents;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.function.Function;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * FIN-SERVER-14, client half. Native {@code ObjectContents.visit(styled)} gives one placeholder character
 * ({@code U+FFFC}) in the object's font description ({@code FontDescription.AtlasSprite / PlayerSprite}), and the font
 * manager draws that glyph as the sprite or the player's head. 1.21.1 fonts are ids, so a client with this add-on maps
 * each object to a font id {@code vbparity:object/<n>} that its font renderer resolves ({@code client/ObjectTextFonts}).
 * Without the client side (a dedicated server) or with {@code native_object_text_render} off, the styled text is the
 * fallback, as before.
 */
public final class ObjectTextRender {
    private ObjectTextRender() {
    }

    public static final String PLACEHOLDER = Character.toString('\uFFFC');

    @Nullable
    private static volatile Function<ObjectTextContents.Info, ResourceLocation> clientFonts;

    public static void setClientFonts(@Nullable Function<ObjectTextContents.Info, ResourceLocation> fonts) {
        clientFonts = fonts;
    }

    @Nullable
    public static Function<ObjectTextContents.Info, ResourceLocation> clientFonts() {
        return clientFonts;
    }

    public static boolean on() {
        return ParityConfig.on(ParityConfig.NATIVE_OBJECT_TEXT_RENDER);
    }

    /** The font that draws this object, or null to show the fallback text. */
    @Nullable
    public static ResourceLocation fontFor(ObjectTextContents.Info info) {
        Function<ObjectTextContents.Info, ResourceLocation> fonts = clientFonts;
        return fonts != null && on() ? fonts.apply(info) : null;
    }
}
