package com.coolfreeze23.vbparity.vui.screen;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vclient.Switch;
import net.minecraft.resources.ResourceLocation;

/** CL "container screens": shared constants of the native 26.2 screen ports (switch native_screens). */
public final class NativeScreens {
    private NativeScreens() {
    }

    public static boolean on() {
        return Switch.on(ParityConfig.NATIVE_SCREENS);
    }

    public static final ResourceLocation SLOT_HIGHLIGHT_BACK = ResourceLocation.withDefaultNamespace("container/slot_highlight_back");
    public static final ResourceLocation SLOT_HIGHLIGHT_FRONT = ResourceLocation.withDefaultNamespace("container/slot_highlight_front");
    public static final ResourceLocation EFFECT_BACKGROUND = ResourceLocation.withDefaultNamespace("container/inventory/effect_background");
    public static final ResourceLocation EFFECT_BACKGROUND_AMBIENT = ResourceLocation.withDefaultNamespace("container/inventory/effect_background_ambient");
    public static final ResourceLocation CREATIVE_SCROLLER = ResourceLocation.withDefaultNamespace("container/creative_inventory/scroller");
    public static final ResourceLocation CREATIVE_SCROLLER_DISABLED = ResourceLocation.withDefaultNamespace("container/creative_inventory/scroller_disabled");
    public static final ResourceLocation LOOM_SCROLLER = ResourceLocation.withDefaultNamespace("container/loom/scroller");
    public static final ResourceLocation LOOM_SCROLLER_DISABLED = ResourceLocation.withDefaultNamespace("container/loom/scroller_disabled");
}
