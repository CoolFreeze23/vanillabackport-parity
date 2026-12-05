package com.coolfreeze23.vbparity.frender.texture;

import java.util.Arrays;
import net.minecraft.util.Mth;
import net.minecraft.Util;
import it.unimi.dsi.fastutil.ints.IntArrayFIFOQueue;

/**
 * The current game's mipmap generation (MipmapGenerator.generateMipLevels with alphaTestCoverage, scaleAlphaToCoverage,
 * darkenedAlphaBlend; TextureUtil.solidify and fillEmptyAreasWithDarkColor; ARGB.meanLinear), on plain ARGB pixel arrays.
 * Also FIN-RENDER-04's stand-in for the unmipped item atlas: item sprites get point-sampled levels.
 */
public final class NativeMipmaps {
    private static final String ITEM_PREFIX = "item/";
    private static final float ALPHA_CUTOFF = 0.5F;
    private static final float STRICT_ALPHA_CUTOFF = 0.3F;
    private static final int[][] DIRECTIONS = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static final short[] SRGB_TO_LINEAR = Util.make(new short[256], lookup -> {
        for (int i = 0; i < lookup.length; i++) {
            float channel = i / 255.0F;
            lookup[i] = (short) Math.round(computeSrgbToLinear(channel) * 1023.0F);
        }
    });
    private static final byte[] LINEAR_TO_SRGB = Util.make(new byte[1024], lookup -> {
        for (int i = 0; i < lookup.length; i++) {
            float channel = i / 1023.0F;
            lookup[i] = (byte) Math.round(computeLinearToSrgb(channel) * 255.0F);
        }
    });

    private NativeMipmaps() {
    }

    /** One mip level: ARGB pixels, row-major. */
    public static final class Image {
        public final int width;
        public final int height;
        public final int[] pixels;

        public Image(int width, int height) {
            this(width, height, new int[width * height]);
        }

        public Image(int width, int height, int[] pixels) {
            this.width = width;
            this.height = height;
            this.pixels = pixels;
        }

        public int get(int x, int y) {
            return this.pixels[x + y * this.width];
        }

        public void set(int x, int y, int argb) {
            this.pixels[x + y * this.width] = argb;
        }
    }

    /** Native Transparency.hasTransparent: some pixel has alpha 0. */
    public static boolean hasTransparent(Image image) {
        for (int pixel : image.pixels) {
            if (alpha(pixel) == 0) {
                return true;
            }
        }
        return false;
    }

    /**
     * Native MipmapGenerator.generateMipLevels. {@code current[0]} is modified in place on the first call (solidify or dark
     * fill), as natively. Levels above {@code maxComputedLevel} are left empty (NeoForge's guard for sprites too small to
     * halve that often).
     */
    public static Image[] generate(String path, Image[] current, int newMipLevel, MipmapStrategy strategy, float alphaCutoffBias,
                                   boolean hasTransparent, int maxComputedLevel) {
        if (strategy == MipmapStrategy.AUTO) {
            strategy = hasTransparent ? MipmapStrategy.CUTOUT : MipmapStrategy.MEAN;
        }

        if (current.length == 1 && !path.startsWith(ITEM_PREFIX)) {
            if (strategy == MipmapStrategy.CUTOUT || strategy == MipmapStrategy.STRICT_CUTOUT) {
                solidify(current[0]);
            } else if (strategy == MipmapStrategy.DARK_CUTOUT) {
                fillEmptyAreasWithDarkColor(current[0]);
            }
        }

        if (newMipLevel + 1 <= current.length) {
            return current;
        }
        Image[] result = new Image[newMipLevel + 1];
        result[0] = current[0];
        boolean isCutoutMip = strategy == MipmapStrategy.CUTOUT || strategy == MipmapStrategy.STRICT_CUTOUT || strategy == MipmapStrategy.DARK_CUTOUT;
        float cutoutRef = strategy == MipmapStrategy.STRICT_CUTOUT ? STRICT_ALPHA_CUTOFF : ALPHA_CUTOFF;
        float originalCoverage = isCutoutMip ? alphaTestCoverage(current[0], cutoutRef, 1.0F) : 0.0F;

        for (int level = 1; level <= newMipLevel; level++) {
            if (level < current.length) {
                result[level] = current[level];
            } else {
                Image last = result[level - 1];
                Image data = new Image(Math.max(1, last.width >> 1), Math.max(1, last.height >> 1));
                result[level] = data;
                if (level > maxComputedLevel) {
                    continue;
                }
                for (int x = 0; x < data.width; x++) {
                    for (int y = 0; y < data.height; y++) {
                        int color1 = last.get(x * 2, y * 2);
                        int color2 = last.get(x * 2 + 1, y * 2);
                        int color3 = last.get(x * 2, y * 2 + 1);
                        int color4 = last.get(x * 2 + 1, y * 2 + 1);
                        data.set(x, y, strategy == MipmapStrategy.DARK_CUTOUT
                            ? darkenedAlphaBlend(color1, color2, color3, color4)
                            : meanLinear(color1, color2, color3, color4));
                    }
                }
            }

            if (isCutoutMip && level <= maxComputedLevel) {
                scaleAlphaToCoverage(result[level], originalCoverage, cutoutRef, alphaCutoffBias);
            }
        }
        return result;
    }

    /**
     * Item sprites: the current game keeps them in the unmipped item atlas, so at a distance they are point-sampled from
     * the full-size image. 1.21.1 stitches them into the mipmapped block atlas; this fills their levels with point
     * samples (the top-left texel of each 2x2 block) instead of averages.
     */
    public static Image[] pointSampled(Image[] current, int newMipLevel, int maxComputedLevel) {
        if (newMipLevel + 1 <= current.length) {
            return current;
        }
        Image[] result = Arrays.copyOf(current, newMipLevel + 1);
        for (int level = current.length; level <= newMipLevel; level++) {
            Image last = result[level - 1];
            Image data = new Image(Math.max(1, last.width >> 1), Math.max(1, last.height >> 1));
            if (level <= maxComputedLevel) {
                for (int x = 0; x < data.width; x++) {
                    for (int y = 0; y < data.height; y++) {
                        data.set(x, y, last.get(Math.min(x * 2, last.width - 1), Math.min(y * 2, last.height - 1)));
                    }
                }
            }
            result[level] = data;
        }
        return result;
    }

    public static float alphaTestCoverage(Image image, float alphaRef, float alphaScale) {
        int width = image.width;
        int height = image.height;
        float coverage = 0.0F;

        for (int y = 0; y < height - 1; y++) {
            for (int x = 0; x < width - 1; x++) {
                float alpha00 = Math.clamp(alphaFloat(image.get(x, y)) * alphaScale, 0.0F, 1.0F);
                float alpha10 = Math.clamp(alphaFloat(image.get(x + 1, y)) * alphaScale, 0.0F, 1.0F);
                float alpha01 = Math.clamp(alphaFloat(image.get(x, y + 1)) * alphaScale, 0.0F, 1.0F);
                float alpha11 = Math.clamp(alphaFloat(image.get(x + 1, y + 1)) * alphaScale, 0.0F, 1.0F);
                float texelCoverage = 0.0F;

                for (int subsampleY = 0; subsampleY < 4; subsampleY++) {
                    float fy = (subsampleY + 0.5F) / 4.0F;

                    for (int subsampleX = 0; subsampleX < 4; subsampleX++) {
                        float fx = (subsampleX + 0.5F) / 4.0F;
                        float alpha = alpha00 * (1.0F - fx) * (1.0F - fy) + alpha10 * fx * (1.0F - fy) + alpha01 * (1.0F - fx) * fy + alpha11 * fx * fy;
                        if (alpha > alphaRef) {
                            texelCoverage++;
                        }
                    }
                }

                coverage += texelCoverage / 16.0F;
            }
        }

        return coverage / ((width - 1) * (height - 1));
    }

    private static void scaleAlphaToCoverage(Image image, float desiredCoverage, float alphaRef, float alphaCutoffBias) {
        float minAlphaScale = 0.0F;
        float maxAlphaScale = 4.0F;
        float alphaScale = 1.0F;
        float bestAlphaScale = 1.0F;
        float bestError = Float.MAX_VALUE;

        for (int i = 0; i < 5; i++) {
            float currentCoverage = alphaTestCoverage(image, alphaRef, alphaScale);
            float error = Math.abs(currentCoverage - desiredCoverage);
            if (error < bestError) {
                bestError = error;
                bestAlphaScale = alphaScale;
            }

            if (currentCoverage < desiredCoverage) {
                minAlphaScale = alphaScale;
            } else {
                if (!(currentCoverage > desiredCoverage)) {
                    break;
                }

                maxAlphaScale = alphaScale;
            }

            alphaScale = (minAlphaScale + maxAlphaScale) * 0.5F;
        }

        for (int y = 0; y < image.height; y++) {
            for (int x = 0; x < image.width; x++) {
                int pixel = image.get(x, y);
                float alpha = alphaFloat(pixel);
                alpha = alpha * bestAlphaScale + alphaCutoffBias + 0.025F;
                alpha = Math.clamp(alpha, 0.0F, 1.0F);
                image.set(x, y, Mth.floor(alpha * 255.0F) << 24 | pixel & 0xFFFFFF);
            }
        }
    }

    /** Native TextureUtil.solidify: transparent pixels take the colour (not the alpha) of the nearest visible pixel. */
    public static void solidify(Image image) {
        int width = image.width;
        int height = image.height;
        int[] nearestColor = new int[width * height];
        int[] distances = new int[width * height];
        Arrays.fill(distances, Integer.MAX_VALUE);
        IntArrayFIFOQueue queue = new IntArrayFIFOQueue();

        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                int color = image.get(x, y);
                if (alpha(color) != 0) {
                    int packed = x + y * width;
                    distances[packed] = 0;
                    nearestColor[packed] = color;
                    queue.enqueue(packed);
                }
            }
        }

        while (!queue.isEmpty()) {
            int packed = queue.dequeueInt();
            int x = packed % width;
            int y = packed / width;

            for (int[] direction : DIRECTIONS) {
                int neighborX = x + direction[0];
                int neighborY = y + direction[1];
                int packedNeighbor = neighborX + neighborY * width;
                if (neighborX >= 0 && neighborY >= 0 && neighborX < width && neighborY < height && distances[packedNeighbor] > distances[packed] + 1) {
                    distances[packedNeighbor] = distances[packed] + 1;
                    nearestColor[packedNeighbor] = nearestColor[packed];
                    queue.enqueue(packedNeighbor);
                }
            }
        }

        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                int color = image.get(x, y);
                if (alpha(color) == 0) {
                    image.set(x, y, nearestColor[x + y * width] & 0xFFFFFF);
                }
            }
        }
    }

    /** Native TextureUtil.fillEmptyAreasWithDarkColor: transparent pixels take 3/4 of the darkest visible colour. */
    public static void fillEmptyAreasWithDarkColor(Image image) {
        int darkestColor = -1;
        int minBrightness = Integer.MAX_VALUE;

        for (int x = 0; x < image.width; x++) {
            for (int y = 0; y < image.height; y++) {
                int color = image.get(x, y);
                if (alpha(color) != 0) {
                    int brightness = red(color) + green(color) + blue(color);
                    if (brightness < minBrightness) {
                        minBrightness = brightness;
                        darkestColor = color;
                    }
                }
            }
        }

        int darkenedColor = color(0, 3 * red(darkestColor) / 4, 3 * green(darkestColor) / 4, 3 * blue(darkestColor) / 4);

        for (int x = 0; x < image.width; x++) {
            for (int y = 0; y < image.height; y++) {
                if (alpha(image.get(x, y)) == 0) {
                    image.set(x, y, darkenedColor);
                }
            }
        }
    }

    private static int darkenedAlphaBlend(int color1, int color2, int color3, int color4) {
        float aTotal = 0.0F;
        float rTotal = 0.0F;
        float gTotal = 0.0F;
        float bTotal = 0.0F;
        int[] colors = {color1, color2, color3, color4};
        for (int c : colors) {
            if (alpha(c) != 0) {
                aTotal += srgbToLinearChannel(alpha(c));
                rTotal += srgbToLinearChannel(red(c));
                gTotal += srgbToLinearChannel(green(c));
                bTotal += srgbToLinearChannel(blue(c));
            }
        }

        aTotal /= 4.0F;
        rTotal /= 4.0F;
        gTotal /= 4.0F;
        bTotal /= 4.0F;
        return color(linearToSrgbChannel(aTotal), linearToSrgbChannel(rTotal), linearToSrgbChannel(gTotal), linearToSrgbChannel(bTotal));
    }

    /** Native ARGB.meanLinear: alpha averaged directly, colour averaged in linear light. */
    public static int meanLinear(int srgb1, int srgb2, int srgb3, int srgb4) {
        return color(
            (alpha(srgb1) + alpha(srgb2) + alpha(srgb3) + alpha(srgb4)) / 4,
            linearChannelMean(red(srgb1), red(srgb2), red(srgb3), red(srgb4)),
            linearChannelMean(green(srgb1), green(srgb2), green(srgb3), green(srgb4)),
            linearChannelMean(blue(srgb1), blue(srgb2), blue(srgb3), blue(srgb4))
        );
    }

    private static int linearChannelMean(int c1, int c2, int c3, int c4) {
        int linear = (SRGB_TO_LINEAR[c1] + SRGB_TO_LINEAR[c2] + SRGB_TO_LINEAR[c3] + SRGB_TO_LINEAR[c4]) / 4;
        return LINEAR_TO_SRGB[linear] & 0xFF;
    }

    private static float computeSrgbToLinear(float x) {
        return x >= 0.04045F ? (float) Math.pow((x + 0.055) / 1.055, 2.4) : x / 12.92F;
    }

    private static float computeLinearToSrgb(float x) {
        return x >= 0.0031308F ? (float) (1.055 * Math.pow(x, 0.4166666666666667) - 0.055) : 12.92F * x;
    }

    private static float srgbToLinearChannel(int srgb) {
        return SRGB_TO_LINEAR[srgb] / 1023.0F;
    }

    private static int linearToSrgbChannel(float linear) {
        return LINEAR_TO_SRGB[(int) Math.floor(linear * 1023.0F)] & 0xFF;
    }

    private static float alphaFloat(int color) {
        return alpha(color) / 255.0F;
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
}
