package com.coolfreeze23.vbparity.vui.sound;

import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.jetbrains.annotations.Nullable;

/**
 * Native SoundPreviewHandler: moving a category slider while no world is loaded plays that category's sample (in the
 * UI category, at the slider's value), one at a time; moving another category's slider stops the last sample.
 */
public final class SoundPreviews {
    private SoundPreviews() {
    }

    @Nullable
    private static SoundInstance activePreview;
    @Nullable
    private static SoundSource previousCategory;

    public static void preview(SoundManager soundManager, SoundSource category, float volume) {
        if (previousCategory != category) {
            previousCategory = category;
            if (activePreview != null) {
                soundManager.stop(activePreview);
            }
        }
        if (activePreview == null || !soundManager.isActive(activePreview)) {
            SoundEvent sound = sample(category);
            if (sound != null) {
                activePreview = SimpleSoundInstance.forUI(sound, 1.0F, volume);
                soundManager.play(activePreview);
            }
        }
    }

    @Nullable
    static SoundEvent sample(SoundSource category) {
        if (category == UiSounds.UI) {
            return SoundEvents.UI_BUTTON_CLICK.value();
        }
        return switch (category.name()) {
            case "RECORDS" -> SoundEvents.NOTE_BLOCK_GUITAR.value();
            case "WEATHER" -> SoundEvents.LIGHTNING_BOLT_THUNDER;
            case "BLOCKS" -> SoundEvents.GRASS_PLACE;
            case "HOSTILE" -> SoundEvents.ZOMBIE_AMBIENT;
            // Native: the classic cow sound variant's ambient sound (entity.cow.ambient).
            case "NEUTRAL" -> SoundEvents.COW_AMBIENT;
            case "PLAYERS" -> SoundEvents.GENERIC_EAT;
            case "AMBIENT" -> SoundEvents.AMBIENT_CAVE.value();
            default -> null;
        };
    }
}
