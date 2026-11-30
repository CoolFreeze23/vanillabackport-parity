package com.coolfreeze23.vbparity.vui.mixin.client.sound;

import com.coolfreeze23.vbparity.sweep.env.AmbientSounds;
import com.coolfreeze23.vbparity.sweep.env.EnvAttributes;
import com.coolfreeze23.vbparity.sweep.env.EnvSystem;
import com.coolfreeze23.vbparity.sweep.env.client.EnvClient;
import com.coolfreeze23.vbparity.vui.sound.NativeSound;
import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;
import java.util.Objects;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.BiomeAmbientSoundsHandler;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.AmbientAdditionsSettings;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native 26.2 BiomeAmbientSoundsHandler.tick: the loop, mood and additions come from the minecraft:audio/ambient_sounds
 * attribute at the player's position (environment-attribute system), loops are keyed by their sound (two places with
 * the same loop keep it playing instead of cross-fading), and every listed addition rolls its own chance. Mood maths,
 * the 40-tick loop fade and the random-call order are native's. Without the attribute system 1.21.1's biome-keyed
 * handler runs.
 */
@Mixin(BiomeAmbientSoundsHandler.class)
public abstract class BiomeAmbientSoundsNativeMixin {
    @Shadow @Final private LocalPlayer player;
    @Shadow @Final private SoundManager soundManager;
    @Shadow @Final private RandomSource random;
    @Shadow private float moodiness;

    @Unique
    private final Object2ObjectArrayMap<Holder<SoundEvent>, BiomeAmbientSoundsHandler.LoopSoundInstance> vbp$loopSounds = new Object2ObjectArrayMap<>();
    @Unique
    private Holder<SoundEvent> vbp$previousLoop;

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeTick(CallbackInfo ci) {
        if (!NativeSound.on() || !(this.player.level() instanceof ClientLevel level)) {
            return;
        }
        EnvSystem system = EnvClient.visual(level);
        if (system == null) {
            return;
        }
        ci.cancel();
        this.vbp$loopSounds.values().removeIf(AbstractTickableSoundInstance::isStopped);
        AmbientSounds sounds = system.getValue(EnvAttributes.AMBIENT_SOUNDS, this.player.position());
        Holder<SoundEvent> loop = sounds.loop().orElse(null);
        if (!Objects.equals(loop, this.vbp$previousLoop)) {
            this.vbp$previousLoop = loop;
            this.vbp$loopSounds.values().forEach(BiomeAmbientSoundsHandler.LoopSoundInstance::fadeOut);
            if (loop != null) {
                this.vbp$loopSounds.compute(loop, (key, instance) -> {
                    if (instance == null) {
                        instance = new BiomeAmbientSoundsHandler.LoopSoundInstance(loop.value());
                        this.soundManager.play(instance);
                    }
                    instance.fadeIn();
                    return instance;
                });
            }
        }
        for (AmbientAdditionsSettings additions : sounds.additions()) {
            if (this.random.nextDouble() < additions.getTickChance()) {
                this.soundManager.play(SimpleSoundInstance.forAmbientAddition(additions.getSoundEvent().value()));
            }
        }
        sounds.mood().ifPresent(mood -> {
            int span = mood.getBlockSearchExtent() * 2 + 1;
            BlockPos sample = BlockPos.containing(
                this.player.getX() + this.random.nextInt(span) - mood.getBlockSearchExtent(),
                this.player.getEyeY() + this.random.nextInt(span) - mood.getBlockSearchExtent(),
                this.player.getZ() + this.random.nextInt(span) - mood.getBlockSearchExtent());
            int sky = level.getBrightness(LightLayer.SKY, sample);
            if (sky > 0) {
                this.moodiness -= sky / 15.0F * 0.001F;
            } else {
                this.moodiness = this.moodiness - (float) (level.getBrightness(LightLayer.BLOCK, sample) - 1) / mood.getTickDelay();
            }
            if (this.moodiness >= 1.0F) {
                double x = sample.getX() + 0.5;
                double y = sample.getY() + 0.5;
                double z = sample.getZ() + 0.5;
                double dx = x - this.player.getX();
                double dy = y - this.player.getEyeY();
                double dz = z - this.player.getZ();
                double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
                double sourceDistance = distance + mood.getSoundPositionOffset();
                this.soundManager.play(SimpleSoundInstance.forAmbientMood(mood.getSoundEvent().value(), this.random,
                    this.player.getX() + dx / distance * sourceDistance,
                    this.player.getEyeY() + dy / distance * sourceDistance,
                    this.player.getZ() + dz / distance * sourceDistance));
                this.moodiness = 0.0F;
            } else {
                this.moodiness = Math.max(this.moodiness, 0.0F);
            }
        });
    }
}
