package com.coolfreeze23.vbparity.frender.client;

import net.minecraft.util.Mth;

/** FIN-RENDER-08: native TntRenderer.getSwellAmount / isLit on the smooth fuse {@code getFuse() - partialTicks + 1}. */
public final class NativeTnt {
    private NativeTnt() {
    }

    public static float fuse(int fuseTicks, float partialTicks) {
        return fuseTicks - partialTicks + 1.0F;
    }

    public static boolean isLit(float fuse) {
        return !(fuse < 0.0F) && (int) (fuse / 5.0F) % 2 == 0;
    }

    public static float swellAmount(float fuse) {
        float g = 1.0F - fuse / 10.0F;
        g = Mth.clamp(g, 0.0F, 1.0F);
        g *= g;
        g *= g;
        return g * 0.3F;
    }
}
