package com.coolfreeze23.vbparity.vui.sound;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vclient.Switch;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.Musics;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

/**
 * Native 26.2 sound engine behaviour on the 1.21.1 engine (switch native_sound_engine).
 */
public final class NativeSound {
    private NativeSound() {
    }

    public static boolean on() {
        return Switch.on(ParityConfig.NATIVE_SOUND_ENGINE);
    }

    /**
     * Native Minecraft.getSituationalMusic: the camera's BACKGROUND_MUSIC attribute, i.e. the biome's music when it has
     * one (also for creative players), else the dimension's (the overworld's creative music for creative players);
     * underwater music only while actually under water in an ocean or river; the End boss music during the fight.
     */
    public static Music situationalMusic(Minecraft mc) {
        Level level = mc.player.level();
        if (level.dimension() == Level.END && mc.gui.getBossOverlay().shouldPlayMusic()) {
            return Musics.END_BOSS;
        }
        // Native: the camera probe's minecraft:audio/background_music, selected for creative / under water.
        com.coolfreeze23.vbparity.sweep.env.BackgroundMusic attribute = com.coolfreeze23.vbparity.sweep.env.client.EnvClient.probe(
            mc.level, com.coolfreeze23.vbparity.sweep.env.EnvAttributes.BACKGROUND_MUSIC, 1.0F);
        if (attribute != null) {
            boolean isCreative = mc.player.getAbilities().instabuild && mc.player.getAbilities().mayfly;
            return attribute.select(isCreative, mc.player.isUnderWater()).orElse(null);
        }
        // Without the attribute system (switch off / server without it): the same rule from 1.21.1's biome data.
        Holder<Biome> biome = level.getBiome(mc.gameRenderer.getMainCamera().getBlockPosition());
        boolean creative = mc.player.getAbilities().instabuild && mc.player.getAbilities().mayfly;
        if (mc.player.isUnderWater() && biome.is(BiomeTags.PLAYS_UNDERWATER_MUSIC)) {
            return Musics.UNDER_WATER;
        }
        var biomeMusic = biome.value().getBackgroundMusic();
        if (biomeMusic.isPresent()) {
            return biomeMusic.get();
        }
        if (level.dimension() == Level.END) {
            return Musics.END;
        }
        if (level.dimension() == Level.OVERWORLD && creative) {
            return Musics.CREATIVE;
        }
        return Musics.GAME;
    }
}
