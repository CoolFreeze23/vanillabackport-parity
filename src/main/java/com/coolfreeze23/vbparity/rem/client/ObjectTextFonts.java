package com.coolfreeze23.vbparity.rem.client;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.fdata.text.ObjectTextContents;
import com.coolfreeze23.vbparity.rem.text.ObjectTextRender;
import com.mojang.blaze3d.font.GlyphInfo;
import com.mojang.blaze3d.font.SheetGlyphInfo;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.client.gui.font.GlyphRenderTypes;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.component.ResolvableProfile;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/**
 * FIN-SERVER-14, client: the fonts {@code vbparity:object/<n>} that draw object text like native 26.2.
 * <ul>
 * <li>Atlas sprite (native {@code AtlasGlyphProvider}): the sprite of the named atlas, 8x8 from 1 px above the line to
 * 7 px below it ({@code PlainTextRenderable}), advance 8, tinted with the text colour; an unknown sprite draws the
 * atlas's missing sprite, an unknown atlas the missing glyph (native {@code missingFontSet}). Native atlas ids map to
 * the 1.21.1 atlases: {@code items} is the block atlas (1.21.1 keeps item sprites there), {@code chests} is
 * {@code chest}, and a {@code gui} {@code mob_effect/…} sprite falls back to the 1.21.1 mob effect atlas.</li>
 * <li>Player sprite (native {@code PlayerGlyphProvider}): the face (skin u/v 8,8) and, with {@code hat}, the hat layer
 * (40,8), same box and advance; a profile without textures is resolved first (default skin meanwhile).</li>
 * </ul>
 * Shadows follow the text shadow; bold only widens the advance by 1 (no second draw, see {@code FontRenderCharMixin}).
 */
@EventBusSubscriber(modid = VBParity.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ObjectTextFonts {
    private ObjectTextFonts() {
    }

    public static final String PREFIX = "object/";
    private static final ResourceLocation MISSING_FONT = ResourceLocation.withDefaultNamespace("missing");

    private static final Map<ObjectTextContents.Info, ResourceLocation> IDS = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, ObjectTextContents.Info> INFOS = new ConcurrentHashMap<>();
    private static final Map<ResourceLocation, FontSet> FONT_SETS = new ConcurrentHashMap<>();
    private static final Map<ResolvableProfile, ResolvableProfile> PROFILES = new ConcurrentHashMap<>();
    private static final AtomicInteger NEXT_ID = new AtomicInteger();

    @SubscribeEvent
    static void clientSetup(FMLClientSetupEvent event) {
        ObjectTextRender.setClientFonts(ObjectTextFonts::fontId);
    }

    /** The font id of an object (one per distinct object, stable for the session). */
    public static ResourceLocation fontId(ObjectTextContents.Info info) {
        return IDS.computeIfAbsent(info, key -> {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(VBParity.MOD_ID, PREFIX + NEXT_ID.getAndIncrement());
            INFOS.put(id, key);
            return id;
        });
    }

    public static boolean isObjectFont(ResourceLocation id) {
        return VBParity.MOD_ID.equals(id.getNamespace()) && id.getPath().startsWith(PREFIX);
    }

    /** The font set of an object font id; an id this session never made is the missing font. */
    public static FontSet fontSet(ResourceLocation id, Function<ResourceLocation, FontSet> fonts) {
        ObjectTextContents.Info info = INFOS.get(id);
        if (info == null) {
            return fonts.apply(MISSING_FONT);
        }
        return FONT_SETS.computeIfAbsent(id, key -> new ObjectFontSet(key, info, fonts));
    }

    // ------------------------------------------------------------------ atlases

    /** The 1.21.1 atlas texture for a native atlas id. */
    static ResourceLocation atlasTexture(ResourceLocation nativeAtlas) {
        if (nativeAtlas.getNamespace().equals("minecraft")) {
            switch (nativeAtlas.getPath()) {
                case "items":
                    return TextureAtlas.LOCATION_BLOCKS;
                case "chests":
                    return ResourceLocation.withDefaultNamespace("textures/atlas/chest.png");
                default:
                    break;
            }
        }
        return nativeAtlas.withPath(path -> "textures/atlas/" + path + ".png");
    }

    @Nullable
    static TextureAtlas atlas(ResourceLocation texture) {
        AbstractTexture texture1 = Minecraft.getInstance().getTextureManager().getTexture(texture, MissingTextureAtlasSprite.getTexture());
        return texture1 instanceof TextureAtlas atlas ? atlas : null;
    }

    /** The sprite to draw, with the gui mob_effect fallback; null when the atlas does not exist. */
    @Nullable
    static TextureAtlasSprite sprite(ObjectTextContents.AtlasSprite info) {
        TextureAtlas atlas = atlas(atlasTexture(info.atlas()));
        if (atlas == null) {
            return null;
        }
        TextureAtlasSprite sprite = atlas.getSprite(info.sprite());
        if (isMissing(sprite) && info.atlas().equals(ResourceLocation.withDefaultNamespace("gui")) && info.sprite().getPath().startsWith("mob_effect/")) {
            TextureAtlas effects = atlas(ResourceLocation.withDefaultNamespace("textures/atlas/mob_effects.png"));
            if (effects != null) {
                TextureAtlasSprite effect = effects.getSprite(info.sprite().withPath(p -> p.substring("mob_effect/".length())));
                if (!isMissing(effect)) {
                    return effect;
                }
            }
        }
        return sprite;
    }

    private static boolean isMissing(TextureAtlasSprite sprite) {
        return sprite.contents().name().equals(MissingTextureAtlasSprite.getLocation());
    }

    // ------------------------------------------------------------------ players

    static PlayerSkin skin(ResolvableProfile profile) {
        ResolvableProfile resolved = PROFILES.computeIfAbsent(profile, key -> {
            if (!key.isResolved()) {
                key.resolve().thenAcceptAsync(r -> PROFILES.put(key, r), Minecraft.getInstance());
            }
            return key;
        });
        if (!resolved.isResolved() && resolved.id().isEmpty()) {
            return DefaultPlayerSkin.get(net.minecraft.Util.NIL_UUID);
        }
        return Minecraft.getInstance().getSkinManager().getInsecureSkin(resolved.gameProfile());
    }

    // ------------------------------------------------------------------ font set and glyphs

    /** A glyph drawn as one 8x8 picture (native PlainTextRenderable); see FontRenderCharMixin for bold. */
    public abstract static class ObjectGlyph extends BakedGlyph {
        ObjectGlyph() {
            super(GlyphRenderTypes.createForColorTexture(MissingTextureAtlasSprite.getLocation()), 0.0F, 1.0F, 0.0F, 1.0F, 0.0F, 8.0F, -1.0F, 7.0F);
        }

        static void quad(Matrix4f matrix, VertexConsumer buffer, float x, float y, float u0, float u1, float v0, float v1,
                         float r, float g, float b, float a, int light) {
            float x0 = x;
            float x1 = x + 8.0F;
            float y0 = y - 1.0F;
            float y1 = y + 7.0F;
            buffer.addVertex(matrix, x0, y0, 0.0F).setColor(r, g, b, a).setUv(u0, v0).setLight(light);
            buffer.addVertex(matrix, x0, y1, 0.0F).setColor(r, g, b, a).setUv(u0, v1).setLight(light);
            buffer.addVertex(matrix, x1, y1, 0.0F).setColor(r, g, b, a).setUv(u1, v1).setLight(light);
            buffer.addVertex(matrix, x1, y0, 0.0F).setColor(r, g, b, a).setUv(u1, v0).setLight(light);
        }
    }

    static final class AtlasGlyph extends ObjectGlyph {
        private final ObjectTextContents.AtlasSprite info;
        private final ResourceLocation texture;
        private final GlyphRenderTypes renderTypes;

        AtlasGlyph(ObjectTextContents.AtlasSprite info) {
            this.info = info;
            this.texture = atlasTexture(info.atlas());
            this.renderTypes = GlyphRenderTypes.createForColorTexture(this.texture);
        }

        @Override
        public RenderType renderType(Font.DisplayMode mode) {
            // The gui mob_effect fallback draws from the 1.21.1 mob effect atlas, so bind the atlas of the sprite drawn.
            TextureAtlasSprite sprite = sprite(this.info);
            if (sprite != null && !sprite.atlasLocation().equals(this.texture)) {
                return GlyphRenderTypes.createForColorTexture(sprite.atlasLocation()).select(mode);
            }
            return this.renderTypes.select(mode);
        }

        @Override
        public void render(boolean italic, float x, float y, Matrix4f matrix, VertexConsumer buffer, float r, float g, float b, float a, int light) {
            TextureAtlasSprite sprite = sprite(this.info);
            if (sprite != null) {
                quad(matrix, buffer, x, y, sprite.getU0(), sprite.getU1(), sprite.getV0(), sprite.getV1(), r, g, b, a, light);
            }
        }
    }

    static final class PlayerGlyph extends ObjectGlyph {
        private final ObjectTextContents.PlayerSprite info;

        PlayerGlyph(ObjectTextContents.PlayerSprite info) {
            this.info = info;
        }

        @Override
        public RenderType renderType(Font.DisplayMode mode) {
            return GlyphRenderTypes.createForColorTexture(skin(this.info.player()).texture()).select(mode);
        }

        @Override
        public void render(boolean italic, float x, float y, Matrix4f matrix, VertexConsumer buffer, float r, float g, float b, float a, int light) {
            quad(matrix, buffer, x, y, 8.0F / 64.0F, 16.0F / 64.0F, 8.0F / 64.0F, 16.0F / 64.0F, r, g, b, a, light);
            if (this.info.hat()) {
                quad(matrix, buffer, x, y, 40.0F / 64.0F, 48.0F / 64.0F, 8.0F / 64.0F, 16.0F / 64.0F, r, g, b, a, light);
            }
        }
    }

    /** Native GlyphInfo.simple(8): advance 8, bold offset 1, shadow offset 1. */
    static final class ObjectGlyphInfo implements GlyphInfo {
        private final BakedGlyph glyph;

        ObjectGlyphInfo(BakedGlyph glyph) {
            this.glyph = glyph;
        }

        @Override
        public float getAdvance() {
            return 8.0F;
        }

        @Override
        public BakedGlyph bake(Function<SheetGlyphInfo, BakedGlyph> baker) {
            return this.glyph;
        }
    }

    static final class ObjectFontSet extends FontSet {
        private final Function<ResourceLocation, FontSet> fonts;
        private final ObjectTextContents.Info info;
        private final BakedGlyph glyph;
        private final GlyphInfo glyphInfo;

        ObjectFontSet(ResourceLocation id, ObjectTextContents.Info info, Function<ResourceLocation, FontSet> fonts) {
            super(Minecraft.getInstance().getTextureManager(), id);
            this.fonts = fonts;
            this.info = info;
            this.glyph = info instanceof ObjectTextContents.AtlasSprite atlas ? new AtlasGlyph(atlas) : new PlayerGlyph((ObjectTextContents.PlayerSprite) info);
            this.glyphInfo = new ObjectGlyphInfo(this.glyph);
        }

        /** Native: an atlas the client does not have draws from the missing font. */
        @Nullable
        private FontSet missing() {
            if (this.info instanceof ObjectTextContents.AtlasSprite atlas && atlas(atlasTexture(atlas.atlas())) == null) {
                return this.fonts.apply(MISSING_FONT);
            }
            return null;
        }

        @Override
        public GlyphInfo getGlyphInfo(int character, boolean filterFishyGlyphs) {
            FontSet missing = missing();
            return missing != null ? missing.getGlyphInfo(character, filterFishyGlyphs) : this.glyphInfo;
        }

        @Override
        public BakedGlyph getGlyph(int character) {
            FontSet missing = missing();
            return missing != null ? missing.getGlyph(character) : this.glyph;
        }

        @Override
        public BakedGlyph getRandomGlyph(GlyphInfo info) {
            return getGlyph(0xFFFC);
        }

        @Override
        public BakedGlyph whiteGlyph() {
            return this.fonts.apply(Style.DEFAULT_FONT).whiteGlyph();
        }
    }
}
