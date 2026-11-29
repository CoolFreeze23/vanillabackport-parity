package com.coolfreeze23.vbparity.vblocks;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

/**
 * VBLK-X01: port of native 26.2 InsideBlockEffectType and InsideBlockEffectApplier.StepBasedCollector. Blocks and fluids
 * the movement path enters queue their effects here; after the whole path is walked they run per step in the fixed
 * type order FREEZE, CLEAR_FREEZE, FIRE_IGNITE, LAVA_IGNITE, EXTINGUISH, each with its before/after callbacks.
 */
public final class InsideEffects {
    /** The collector of the path walk in progress (null outside a walk: blocks then act at once, as in 1.21.1). */
    public static final ThreadLocal<Collector> CURRENT = new ThreadLocal<>();

    private InsideEffects() {
    }

    @Nullable
    public static Collector current() {
        return CURRENT.get();
    }

    public enum Type {
        FREEZE(entity -> {
            entity.setIsInPowderSnow(true);
            if (entity.canFreeze()) {
                entity.setTicksFrozen(Math.min(entity.getTicksRequiredToFreeze(), entity.getTicksFrozen() + 1));
            }
        }),
        CLEAR_FREEZE(entity -> entity.setTicksFrozen(0)),
        FIRE_IGNITE(InsideEffects::fireIgnite),
        LAVA_IGNITE(entity -> {
            if (!entity.fireImmune()) {
                entity.igniteForSeconds(15.0F);
            }
        }),
        EXTINGUISH(entity -> entity.setRemainingFireTicks(Math.min(0, entity.getRemainingFireTicks())));

        private final Consumer<Entity> effect;

        Type(Consumer<Entity> effect) {
            this.effect = effect;
        }
    }

    /** Native BaseFireBlock.fireIgnite. */
    public static void fireIgnite(Entity entity) {
        if (!entity.fireImmune()) {
            if (entity.getRemainingFireTicks() < 0) {
                entity.setRemainingFireTicks(entity.getRemainingFireTicks() + 1);
            } else if (entity instanceof net.minecraft.server.level.ServerPlayer) {
                entity.setRemainingFireTicks(entity.getRemainingFireTicks() + entity.level().getRandom().nextInt(1, 3));
            }
            if (entity.getRemainingFireTicks() >= 0) {
                entity.igniteForSeconds(8.0F);
            }
        }
    }

    /** Native InsideBlockEffectApplier.StepBasedCollector. */
    public static final class Collector {
        private final Set<Type> effectsInStep = EnumSet.noneOf(Type.class);
        private final Map<Type, List<Consumer<Entity>>> before = new EnumMap<>(Type.class);
        private final Map<Type, List<Consumer<Entity>>> after = new EnumMap<>(Type.class);
        private final List<Consumer<Entity>> finalEffects = new ArrayList<>();
        private int lastStep = -1;

        public Collector() {
            for (Type type : Type.values()) {
                this.before.put(type, new ArrayList<>());
                this.after.put(type, new ArrayList<>());
            }
        }

        public void advanceStep(int step) {
            if (this.lastStep != step) {
                this.lastStep = step;
                this.flushStep();
            }
        }

        public void applyAndClear(Entity entity) {
            this.flushStep();
            for (Consumer<Entity> effect : this.finalEffects) {
                if (!entity.isAlive()) {
                    break;
                }
                effect.accept(entity);
            }
            this.finalEffects.clear();
            this.lastStep = -1;
        }

        private void flushStep() {
            for (Type type : Type.values()) {
                List<Consumer<Entity>> beforeEffects = this.before.get(type);
                this.finalEffects.addAll(beforeEffects);
                beforeEffects.clear();
                if (this.effectsInStep.remove(type)) {
                    this.finalEffects.add(type.effect);
                }
                List<Consumer<Entity>> afterEffects = this.after.get(type);
                this.finalEffects.addAll(afterEffects);
                afterEffects.clear();
            }
        }

        public void apply(Type type) {
            this.effectsInStep.add(type);
        }

        public void runBefore(Type type, Consumer<Entity> effect) {
            this.before.get(type).add(effect);
        }

        public void runAfter(Type type, Consumer<Entity> effect) {
            this.after.get(type).add(effect);
        }
    }
}
