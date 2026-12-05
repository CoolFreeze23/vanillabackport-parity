package com.coolfreeze23.vbparity.frender.texture;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;

/**
 * The current game's mipmap fields of the {@code texture} .mcmeta section: {@code mipmap_strategy} (default auto) and
 * {@code alpha_cutoff_bias} (default 0). 1.21.1's own texture section reader ignores both. Malformed values fall back
 * to the defaults instead of failing the sprite.
 */
public record TextureMipmapSection(MipmapStrategy strategy, float alphaCutoffBias) {
    public static final TextureMipmapSection DEFAULT = new TextureMipmapSection(MipmapStrategy.AUTO, 0.0F);
    public static final MetadataSectionSerializer<TextureMipmapSection> SERIALIZER = new Serializer();

    private static final class Serializer implements MetadataSectionSerializer<TextureMipmapSection> {
        @Override
        public String getMetadataSectionName() {
            return "texture";
        }

        @Override
        public TextureMipmapSection fromJson(JsonObject json) {
            MipmapStrategy strategy = MipmapStrategy.AUTO;
            float bias = 0.0F;
            try {
                JsonElement s = json.get("mipmap_strategy");
                if (s != null && s.isJsonPrimitive()) {
                    MipmapStrategy parsed = MipmapStrategy.byName(s.getAsString());
                    if (parsed != null) {
                        strategy = parsed;
                    }
                }
                JsonElement b = json.get("alpha_cutoff_bias");
                if (b != null && b.isJsonPrimitive() && b.getAsJsonPrimitive().isNumber()) {
                    bias = b.getAsFloat();
                }
            } catch (RuntimeException ignored) {
                return DEFAULT;
            }
            return new TextureMipmapSection(strategy, bias);
        }
    }
}
