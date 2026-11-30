package com.coolfreeze23.vbparity.vui.head.client;

import com.coolfreeze23.vbparity.vui.head.ProfileHead;
import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.font.GlyphInfo;
import com.mojang.blaze3d.font.SheetGlyphInfo;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.client.gui.font.GlyphRenderTypes;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.component.ResolvableProfile;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import org.joml.Matrix4f;

/**
 * Client side of {@link ProfileHead}: the font {@code vbparity:player_head/<key>} draws every character as the
 * profile's face with its hat layer (native PlayerGlyphProvider.Instance: skin u/v 8,8 and 40,8, 8x8 px, top 1 px above
 * the line like native PlainTextRenderable, advance 8), in the text colour, with the text shadow.
 */
@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PlayerHeadFonts {
    private PlayerHeadFonts() {
    }

    private static final Map<String, ResolvableProfile> PROFILES = new HashMap<>();
    private static final Map<ResourceLocation, FontSet> FONT_SETS = new HashMap<>();

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        ProfileHead.ClientHeads.setHandler(payload -> {
            PROFILES.put(payload.key(), payload.profile());
            if (!payload.profile().isResolved()) {
                // Like a player head item: fill in the skin textures of a name/id-only profile.
                payload.profile().resolve().thenAcceptAsync(resolved -> PROFILES.put(payload.key(), resolved), Minecraft.getInstance());
            }
        });
    }

    public static boolean isHeadFont(ResourceLocation id) {
        return "vbparity".equals(id.getNamespace()) && id.getPath().startsWith(ProfileHead.FONT_PREFIX);
    }

    public static FontSet fontSet(ResourceLocation id, Function<ResourceLocation, FontSet> fonts) {
        return FONT_SETS.computeIfAbsent(id, key -> new HeadFontSet(key, fonts));
    }

    static PlayerSkin skin(String key) {
        ResolvableProfile profile = PROFILES.get(key);
        Minecraft mc = Minecraft.getInstance();
        if (profile == null) {
            return DefaultPlayerSkin.get(net.minecraft.Util.NIL_UUID);
        }
        GameProfile game = profile.gameProfile();
        return mc.getSkinManager().getInsecureSkin(game);
    }

    private static final class HeadFontSet extends FontSet {
        private final Function<ResourceLocation, FontSet> fonts;
        private final HeadGlyph glyph;
        private final GlyphInfo info;

        HeadFontSet(ResourceLocation id, Function<ResourceLocation, FontSet> fonts) {
            super(Minecraft.getInstance().getTextureManager(), id);
            this.fonts = fonts;
            String path = id.getPath().substring(ProfileHead.FONT_PREFIX.length());
            boolean hat = path.startsWith("h/");
            this.glyph = new HeadGlyph(path, hat);
            HeadGlyph baked = this.glyph;
            this.info = new GlyphInfo() {
                @Override
                public float getAdvance() {
                    return 8.0F;
                }

                @Override
                public BakedGlyph bake(Function<SheetGlyphInfo, BakedGlyph> function) {
                    return baked;
                }
            };
        }

        @Override
        public GlyphInfo getGlyphInfo(int character, boolean filterFishyGlyphs) {
            return this.info;
        }

        @Override
        public BakedGlyph getGlyph(int character) {
            return this.glyph;
        }

        @Override
        public BakedGlyph getRandomGlyph(GlyphInfo glyph) {
            return this.glyph;
        }

        @Override
        public BakedGlyph whiteGlyph() {
            return this.fonts.apply(net.minecraft.network.chat.Style.DEFAULT_FONT).whiteGlyph();
        }
    }

    private static final class HeadGlyph extends BakedGlyph {
        private final String key;
        private final boolean hat;

        HeadGlyph(String key, boolean hat) {
            super(GlyphRenderTypes.createForColorTexture(DefaultPlayerSkin.getDefaultTexture()), 0.0F, 1.0F, 0.0F, 1.0F, 0.0F, 8.0F, -1.0F, 7.0F);
            this.key = key;
            this.hat = hat;
        }

        @Override
        public RenderType renderType(Font.DisplayMode displayMode) {
            return GlyphRenderTypes.createForColorTexture(skin(this.key).texture()).select(displayMode);
        }

        @Override
        public void render(boolean italic, float x, float y, Matrix4f matrix, VertexConsumer buffer, float red, float green, float blue, float alpha,
                           int packedLight) {
            float x0 = x;
            float x1 = x + 8.0F;
            float y0 = y - 1.0F;
            float y1 = y + 7.0F;
            quad(matrix, buffer, x0, x1, y0, y1, red, green, blue, alpha, packedLight, 8.0F, 8.0F);
            if (this.hat) {
                quad(matrix, buffer, x0, x1, y0, y1, red, green, blue, alpha, packedLight, 40.0F, 8.0F);
            }
        }

        private static void quad(Matrix4f matrix, VertexConsumer buffer, float x0, float x1, float y0, float y1, float r, float g, float b, float a,
                                 int light, float u, float v) {
            float u0 = u / 64.0F;
            float u1 = (u + 8.0F) / 64.0F;
            float v0 = v / 64.0F;
            float v1 = (v + 8.0F) / 64.0F;
            buffer.addVertex(matrix, x0, y0, 0.0F).setColor(r, g, b, a).setUv(u0, v0).setLight(light);
            buffer.addVertex(matrix, x0, y1, 0.0F).setColor(r, g, b, a).setUv(u0, v1).setLight(light);
            buffer.addVertex(matrix, x1, y1, 0.0F).setColor(r, g, b, a).setUv(u1, v1).setLight(light);
            buffer.addVertex(matrix, x1, y0, 0.0F).setColor(r, g, b, a).setUv(u1, v0).setLight(light);
        }
    }
}
