package com.coolfreeze23.vbparity.frender.client;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Native ender dragon dissolve (entityCutoutDissolve): a pixel stays while its dragon_exploding mask alpha is at most
 * {@code floor((1 - t) * 255)}, with {@code t = (dragonDeathTime + partialTicks) / 200}. 1.21.1's alpha pass keeps a pixel
 * while the texture alpha is at least the vertex alpha, so it is fed the inverted mask ({@code 255 - a}) and the vertex
 * alpha {@code 255 - floor((1 - t) * 255)}, which keeps exactly the native pixel set.
 */
public final class NativeDragonDeath {
    public static final ResourceLocation INVERTED_MASK =
        ResourceLocation.fromNamespaceAndPath("vbparity", "textures/entity/enderdragon/dragon_exploding_inverted.png");

    private NativeDragonDeath() {
    }

    public static int vertexAlpha(int dragonDeathTime, float partialTicks) {
        float t = (dragonDeathTime + partialTicks) / 200.0F;
        return 255 - Mth.floor((1.0F - t) * 255.0F);
    }

    /** Whether a mask pixel of alpha {@code maskAlpha} (original mask) is still drawn; the native rule. */
    public static boolean nativeKeeps(int maskAlpha, int dragonDeathTime, float partialTicks) {
        float t = (dragonDeathTime + partialTicks) / 200.0F;
        return maskAlpha <= Mth.floor((1.0F - t) * 255.0F);
    }

    /** The rule as 1.21.1's alpha pass applies it to the inverted mask. */
    public static boolean alphaPassKeeps(int maskAlpha, int dragonDeathTime, float partialTicks) {
        return 255 - maskAlpha >= vertexAlpha(dragonDeathTime, partialTicks);
    }
}
