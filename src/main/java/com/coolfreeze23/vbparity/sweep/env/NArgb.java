package com.coolfreeze23.vbparity.sweep.env;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.HexFormat;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * The parts of native 26.2 {@code net.minecraft.util.ARGB} and the colour codecs of {@code ExtraCodecs} that the
 * environment attributes use (1.21.1 only has {@code FastColor}, without the native blend and greyscale maths).
 */
public final class NArgb {
    private NArgb() {
    }

    public static int alpha(int color) {
        return color >>> 24;
    }

    public static int red(int color) {
        return color >> 16 & 0xFF;
    }

    public static int green(int color) {
        return color >> 8 & 0xFF;
    }

    public static int blue(int color) {
        return color & 0xFF;
    }

    public static int color(int alpha, int red, int green, int blue) {
        return (alpha & 0xFF) << 24 | (red & 0xFF) << 16 | (green & 0xFF) << 8 | blue & 0xFF;
    }

    public static int color(int red, int green, int blue) {
        return color(255, red, green, blue);
    }

    public static int color(Vec3 vec) {
        return color(as8BitChannel((float) vec.x()), as8BitChannel((float) vec.y()), as8BitChannel((float) vec.z()));
    }

    public static int color(float alpha, int rgb) {
        return as8BitChannel(alpha) << 24 | rgb & 0xFFFFFF;
    }

    public static int multiply(int lhs, int rhs) {
        if (lhs == -1) {
            return rhs;
        }
        return rhs == -1 ? lhs
                : color(alpha(lhs) * alpha(rhs) / 255, red(lhs) * red(rhs) / 255, green(lhs) * green(rhs) / 255, blue(lhs) * blue(rhs) / 255);
    }

    public static int addRgb(int lhs, int rhs) {
        return color(alpha(lhs), Math.min(red(lhs) + red(rhs), 255), Math.min(green(lhs) + green(rhs), 255), Math.min(blue(lhs) + blue(rhs), 255));
    }

    public static int subtractRgb(int lhs, int rhs) {
        return color(alpha(lhs), Math.max(red(lhs) - red(rhs), 0), Math.max(green(lhs) - green(rhs), 0), Math.max(blue(lhs) - blue(rhs), 0));
    }

    public static int scaleRGB(int color, float scale) {
        return color(alpha(color),
                (int) Math.clamp((long) (int) (red(color) * scale), 0, 255),
                (int) Math.clamp((long) (int) (green(color) * scale), 0, 255),
                (int) Math.clamp((long) (int) (blue(color) * scale), 0, 255));
    }

    public static int greyscale(int color) {
        int grey = (int) (red(color) * 0.3F + green(color) * 0.59F + blue(color) * 0.11F);
        return color(alpha(color), grey, grey, grey);
    }

    public static int alphaBlend(int destination, int source) {
        int destinationAlpha = alpha(destination);
        int sourceAlpha = alpha(source);
        if (sourceAlpha == 255) {
            return source;
        }
        if (sourceAlpha == 0) {
            return destination;
        }
        int alpha = sourceAlpha + destinationAlpha * (255 - sourceAlpha) / 255;
        return color(alpha,
                alphaBlendChannel(alpha, sourceAlpha, red(destination), red(source)),
                alphaBlendChannel(alpha, sourceAlpha, green(destination), green(source)),
                alphaBlendChannel(alpha, sourceAlpha, blue(destination), blue(source)));
    }

    private static int alphaBlendChannel(int resultAlpha, int sourceAlpha, int destination, int source) {
        return (source * sourceAlpha + destination * (resultAlpha - sourceAlpha)) / resultAlpha;
    }

    public static int srgbLerp(float alpha, int p0, int p1) {
        return color(Mth.lerpInt(alpha, alpha(p0), alpha(p1)), Mth.lerpInt(alpha, red(p0), red(p1)),
                Mth.lerpInt(alpha, green(p0), green(p1)), Mth.lerpInt(alpha, blue(p0), blue(p1)));
    }

    public static int opaque(int color) {
        return color | 0xFF000000;
    }

    public static int transparent(int color) {
        return color & 0xFFFFFF;
    }

    public static int white(float alpha) {
        return as8BitChannel(alpha) << 24 | 0xFFFFFF;
    }

    public static int colorFromFloat(float alpha, float red, float green, float blue) {
        return color(as8BitChannel(alpha), as8BitChannel(red), as8BitChannel(green), as8BitChannel(blue));
    }

    public static int as8BitChannel(float value) {
        return Mth.floor(value * 255.0F);
    }

    public static float from8BitChannel(int value) {
        return value / 255.0F;
    }

    public static float alphaFloat(int color) {
        return from8BitChannel(alpha(color));
    }

    public static float redFloat(int color) {
        return from8BitChannel(red(color));
    }

    public static float greenFloat(int color) {
        return from8BitChannel(green(color));
    }

    public static float blueFloat(int color) {
        return from8BitChannel(blue(color));
    }

    public static Vec3 vec(int color) {
        return new Vec3(redFloat(color), greenFloat(color), blueFloat(color));
    }

    // ---- codecs (native ExtraCodecs) ----

    private static Codec<List<Float>> floats(int n) {
        return Codec.FLOAT.listOf().comapFlatMap(
                list -> list.size() == n ? DataResult.success(list) : DataResult.error(() -> "Invalid length " + list.size() + ", expected " + n),
                list -> list);
    }

    /** Native RGB_COLOR_CODEC: an int, or [r, g, b] floats. */
    public static final Codec<Integer> RGB_COLOR_CODEC = Codec.withAlternative(Codec.INT,
            floats(3).xmap(v -> colorFromFloat(1.0F, v.get(0), v.get(1), v.get(2)),
                    c -> List.of(redFloat(c), greenFloat(c), blueFloat(c))));
    /** Native ARGB_COLOR_CODEC: an int, or [r, g, b, a] floats. */
    public static final Codec<Integer> ARGB_COLOR_CODEC = Codec.withAlternative(Codec.INT,
            floats(4).xmap(v -> colorFromFloat(v.get(3), v.get(0), v.get(1), v.get(2)),
                    c -> List.of(redFloat(c), greenFloat(c), blueFloat(c), alphaFloat(c))));
    public static final Codec<Integer> STRING_RGB_COLOR = Codec.withAlternative(hexColor(6).xmap(NArgb::opaque, NArgb::transparent), RGB_COLOR_CODEC);
    public static final Codec<Integer> STRING_ARGB_COLOR = Codec.withAlternative(hexColor(8), ARGB_COLOR_CODEC);

    private static Codec<Integer> hexColor(int expectedDigits) {
        long maxValue = (1L << expectedDigits * 4) - 1L;
        return Codec.STRING.comapFlatMap(string -> {
            if (!string.startsWith("#")) {
                return DataResult.error(() -> "Hex color must begin with #");
            }
            int digits = string.length() - 1;
            if (digits != expectedDigits) {
                return DataResult.error(() -> "Hex color is wrong size, expected " + expectedDigits + " digits but got " + digits);
            }
            try {
                long value = HexFormat.fromHexDigitsToLong(string, 1, string.length());
                return value >= 0L && value <= maxValue ? DataResult.success((int) value) : DataResult.error(() -> "Color value out of range: " + string);
            } catch (NumberFormatException e) {
                return DataResult.error(() -> "Invalid color value: " + string);
            }
        }, value -> "#" + HexFormat.of().toHexDigits(value.intValue(), expectedDigits));
    }
}
