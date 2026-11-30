package com.coolfreeze23.vbparity.vui;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vclient.Switch;
import net.minecraft.Util;
import net.minecraft.util.Mth;

/**
 * CL-13 native chunk-section fade-in (26.2 SectionRenderDispatcher.RenderSection.getVisibility / LevelRenderer
 * compileSections): a section that gets its first mesh after being (re)assigned fades in from the fog colour over
 * "Chunk Fade" seconds (default 0.75), unless it is within sqrt(768) blocks of the camera. While its visibility is
 * below 0.3 its entities and block entities are not drawn.
 */
public final class ChunkFade {
    private ChunkFade() {
    }

    public static boolean on() {
        return Switch.on(ParityConfig.NATIVE_CHUNK_FADE);
    }

    /** Fade duration for the sections compiled now (native reads the option once per compile pass). */
    public static long fadeDurationMillis() {
        return on() ? Mth.floor(NativeOptions.CHUNK_SECTION_FADE_IN_TIME.get() * 1000.0) : 0L;
    }

    /** Per-section state added to RenderSection. */
    public interface Section {
        long vbp$uploadedTime();

        long vbp$fadeDuration();

        void vbp$setFadeDuration(long millis);

        default float vbp$visibility(long now) {
            long elapsed = now - this.vbp$uploadedTime();
            long duration = this.vbp$fadeDuration();
            return elapsed >= duration ? 1.0F : (float) elapsed / (float) duration;
        }

        default float vbp$visibility() {
            return this.vbp$visibility(Util.getMillis());
        }
    }
}
