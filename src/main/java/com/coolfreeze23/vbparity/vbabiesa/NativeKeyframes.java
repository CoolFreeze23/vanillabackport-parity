package com.coolfreeze23.vbparity.vbabiesa;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * Native 26.2 {@code KeyframeAnimation} baked against a model root, for ported models that cannot be 1.21.1
 * HierarchicalModels (they extend the 1.21.1 model class so the renderer's layers keep working). Same maths as
 * native {@code KeyframeAnimation.Entry.apply} and 1.21.1 {@code KeyframeAnimations.animate}.
 */
public final class NativeKeyframes {
    private record Entry(ModelPart part, AnimationChannel channel) {
    }

    private final AnimationDefinition definition;
    private final List<Entry> entries = new ArrayList<>();
    private final Vector3f scratch = new Vector3f();

    public NativeKeyframes(ModelPart root, AnimationDefinition definition) {
        this.definition = definition;
        for (Map.Entry<String, List<AnimationChannel>> e : definition.boneAnimations().entrySet()) {
            String name = e.getKey();
            ModelPart part = root.getAllParts().filter(p -> p.hasChild(name)).findFirst().map(p -> p.getChild(name))
                .orElseThrow(() -> new IllegalArgumentException("Cannot animate " + name + ", which does not exist in model"));
            for (AnimationChannel channel : e.getValue()) {
                this.entries.add(new Entry(part, channel));
            }
        }
    }

    /** Native {@code KeyframeAnimation.applyWalk}. */
    public void applyWalk(float animationPos, float animationSpeed, float speedFactor, float scaleFactor) {
        long time = (long) (animationPos * 50.0F * speedFactor);
        float scale = Math.min(animationSpeed * scaleFactor, 1.0F);
        this.apply(time, scale);
    }

    public void apply(long millisSinceStart, float targetScale) {
        float seconds = millisSinceStart / 1000.0F;
        if (this.definition.looping()) {
            seconds %= this.definition.lengthInSeconds();
        }
        float s = seconds;
        for (Entry entry : this.entries) {
            Keyframe[] keyframes = entry.channel.keyframes();
            int prev = Math.max(0, Mth.binarySearch(0, keyframes.length, i -> s <= keyframes[i].timestamp()) - 1);
            int next = Math.min(keyframes.length - 1, prev + 1);
            Keyframe previousFrame = keyframes[prev];
            Keyframe nextFrame = keyframes[next];
            float delta = s - previousFrame.timestamp();
            float alpha = next != prev ? Mth.clamp(delta / (nextFrame.timestamp() - previousFrame.timestamp()), 0.0F, 1.0F) : 0.0F;
            nextFrame.interpolation().apply(this.scratch, alpha, keyframes, prev, next, targetScale);
            entry.channel.target().apply(entry.part, this.scratch);
        }
    }
}
