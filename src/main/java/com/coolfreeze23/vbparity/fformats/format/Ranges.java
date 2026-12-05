package com.coolfreeze23.vbparity.fformats.format;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Port of the current game's RangeSelectItemModelProperties (the "property" of a minecraft:range_dispatch item model). */
public final class Ranges {
    public interface RangeProperty {
        float get(Ctx ctx);

        MapCodec<? extends RangeProperty> type();
    }

    private static final FfCodecs.IdMapper<MapCodec<? extends RangeProperty>> IDS = new FfCodecs.IdMapper<>();
    public static final MapCodec<RangeProperty> MAP_CODEC;

    private Ranges() {
    }

    public record BundleFullness() implements RangeProperty {
        static final MapCodec<BundleFullness> CODEC = MapCodec.unit(new BundleFullness());

        @Override
        public float get(Ctx ctx) {
            return BundleItem.getFullnessDisplay(ctx.stack);
        }

        @Override
        public MapCodec<BundleFullness> type() {
            return CODEC;
        }
    }

    public record Cooldown() implements RangeProperty {
        static final MapCodec<Cooldown> CODEC = MapCodec.unit(new Cooldown());

        @Override
        public float get(Ctx ctx) {
            return ctx.living instanceof Player player ? player.getCooldowns().getCooldownPercent(ctx.stack.getItem(), 0.0F) : 0.0F;
        }

        @Override
        public MapCodec<Cooldown> type() {
            return CODEC;
        }
    }

    public record Count(boolean normalize) implements RangeProperty {
        static final MapCodec<Count> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.BOOL.optionalFieldOf("normalize", true).forGetter(Count::normalize)).apply(i, Count::new));

        @Override
        public float get(Ctx ctx) {
            float count = ctx.stack.getCount();
            float max = ctx.stack.getMaxStackSize();
            return this.normalize ? Mth.clamp(count / max, 0.0F, 1.0F) : Mth.clamp(count, 0.0F, max);
        }

        @Override
        public MapCodec<Count> type() {
            return CODEC;
        }
    }

    public record CrossbowPull() implements RangeProperty {
        static final MapCodec<CrossbowPull> CODEC = MapCodec.unit(new CrossbowPull());

        @Override
        public float get(Ctx ctx) {
            LivingEntity entity = ctx.living;
            if (entity == null || CrossbowItem.isCharged(ctx.stack)) {
                return 0.0F;
            }
            int charge = CrossbowItem.getChargeDuration(ctx.stack, entity);
            return (float) UseDuration.useDuration(ctx.stack, entity) / charge;
        }

        @Override
        public MapCodec<CrossbowPull> type() {
            return CODEC;
        }
    }

    public record CustomModelDataFloat(int index) implements RangeProperty {
        static final MapCodec<CustomModelDataFloat> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("index", 0).forGetter(CustomModelDataFloat::index)).apply(i, CustomModelDataFloat::new));

        @Override
        public float get(Ctx ctx) {
            Float value = ModelData.floatAt(ctx.stack, this.index);
            return value != null ? value : 0.0F;
        }

        @Override
        public MapCodec<CustomModelDataFloat> type() {
            return CODEC;
        }
    }

    public record Damage(boolean normalize) implements RangeProperty {
        static final MapCodec<Damage> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.BOOL.optionalFieldOf("normalize", true).forGetter(Damage::normalize)).apply(i, Damage::new));

        @Override
        public float get(Ctx ctx) {
            float damage = ctx.stack.getDamageValue();
            float max = ctx.stack.getMaxDamage();
            return this.normalize ? Mth.clamp(damage / max, 0.0F, 1.0F) : Mth.clamp(damage, 0.0F, max);
        }

        @Override
        public MapCodec<Damage> type() {
            return CODEC;
        }
    }

    public record UseCycle(float period) implements RangeProperty {
        static final MapCodec<UseCycle> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("period", 1.0F).forGetter(UseCycle::period)).apply(i, UseCycle::new));

        @Override
        public float get(Ctx ctx) {
            LivingEntity entity = ctx.living;
            return entity != null && entity.getUseItem() == ctx.stack ? entity.getUseItemRemainingTicks() % this.period : 0.0F;
        }

        @Override
        public MapCodec<UseCycle> type() {
            return CODEC;
        }
    }

    public record UseDuration(boolean remaining) implements RangeProperty {
        static final MapCodec<UseDuration> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.BOOL.optionalFieldOf("remaining", false).forGetter(UseDuration::remaining)).apply(i, UseDuration::new));

        @Override
        public float get(Ctx ctx) {
            LivingEntity entity = ctx.living;
            if (entity != null && entity.getUseItem() == ctx.stack) {
                return this.remaining ? entity.getUseItemRemainingTicks() : useDuration(ctx.stack, entity);
            }
            return 0.0F;
        }

        static int useDuration(ItemStack stack, LivingEntity owner) {
            return stack.getUseDuration(owner) - owner.getUseItemRemainingTicks();
        }

        @Override
        public MapCodec<UseDuration> type() {
            return CODEC;
        }
    }

    /** Native NeedleDirectionHelper.Wobbler. */
    public static final class Wobbler {
        private final boolean wobble;
        private final float factor;
        private float rotation;
        private float deltaRotation;
        private long lastUpdateTick;

        Wobbler(boolean wobble, float factor) {
            this.wobble = wobble;
            this.factor = factor;
        }

        float rotation() {
            return this.rotation;
        }

        boolean shouldUpdate(long tick) {
            return !this.wobble || this.lastUpdateTick != tick;
        }

        void update(long tick, float target) {
            if (!this.wobble) {
                this.rotation = target;
                return;
            }
            this.lastUpdateTick = tick;
            float delta = Mth.positiveModulo(target - this.rotation + 0.5F, 1.0F) - 0.5F;
            this.deltaRotation += delta * 0.1F;
            this.deltaRotation = this.deltaRotation * this.factor;
            this.rotation = Mth.positiveModulo(this.rotation + this.deltaRotation, 1.0F);
        }
    }

    /** Native NeedleDirectionHelper.get: 0 without an owner or a level. */
    @Nullable
    static Level levelOf(Ctx ctx) {
        if (ctx.owner == null) {
            return null;
        }
        return ctx.level != null ? ctx.level : (ctx.owner.level().isClientSide() ? ctx.owner.level() : null);
    }

    public enum CompassTarget implements StringRepresentable {
        NONE("none"),
        LODESTONE("lodestone"),
        SPAWN("spawn"),
        RECOVERY("recovery");

        public static final Codec<CompassTarget> CODEC = StringRepresentable.fromEnum(CompassTarget::values);
        private final String name;

        CompassTarget(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }

        @Nullable
        GlobalPos get(Level level, ItemStack stack, @Nullable Entity owner) {
            if (this == LODESTONE) {
                LodestoneTracker tracker = stack.get(DataComponents.LODESTONE_TRACKER);
                return tracker != null ? tracker.target().orElse(null) : null;
            }
            if (this == SPAWN) {
                return GlobalPos.of(Level.OVERWORLD, level.getSharedSpawnPos());
            }
            if (this == RECOVERY) {
                return owner instanceof Player player ? player.getLastDeathLocation().orElse(null) : null;
            }
            return null;
        }
    }

    /** Native CompassAngle / CompassAngleState. */
    public static final class Compass implements RangeProperty {
        static final MapCodec<Compass> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.BOOL.optionalFieldOf("wobble", true).forGetter(c -> c.wobble),
            CompassTarget.CODEC.fieldOf("target").forGetter(c -> c.target)).apply(i, Compass::new));
        private final boolean wobble;
        private final CompassTarget target;
        private final Wobbler wobbler;
        private final Wobbler noTargetWobbler;
        private final RandomSource random = RandomSource.create();

        public Compass(boolean wobble, CompassTarget target) {
            this.wobble = wobble;
            this.target = target;
            this.wobbler = new Wobbler(wobble, 0.8F);
            this.noTargetWobbler = new Wobbler(wobble, 0.8F);
        }

        @Override
        public float get(Ctx ctx) {
            Level level = levelOf(ctx);
            if (level == null) {
                return 0.0F;
            }
            Entity owner = ctx.owner;
            GlobalPos targetPos = this.target.get(level, ctx.stack, owner);
            long gameTime = level.getGameTime();
            return !valid(owner, targetPos) ? this.spinning(ctx.seed, gameTime) : this.towards(ctx, owner, gameTime, targetPos.pos());
        }

        private float spinning(int seed, long gameTime) {
            if (this.noTargetWobbler.shouldUpdate(gameTime)) {
                this.noTargetWobbler.update(gameTime, this.random.nextFloat());
            }
            float targetRotation = this.noTargetWobbler.rotation() + seed * 1327217883 / 2.1474836E9F;
            return Mth.positiveModulo(targetRotation, 1.0F);
        }

        private float towards(Ctx ctx, Entity owner, long gameTime, BlockPos pos) {
            Vec3 target = Vec3.atCenterOf(pos);
            Vec3 at = owner.position();
            float angleToTarget = (float) (Math.atan2(target.z() - at.z(), target.x() - at.x()) / (float) (Math.PI * 2));
            float ownerY = Mth.positiveModulo(owner.getVisualRotationYInDegrees() / 360.0F, 1.0F);
            float targetRotation;
            if (ClientBridge.get().isLocalPlayer(ctx.living) && owner.level().tickRateManager().runsNormally()) {
                if (this.wobbler.shouldUpdate(gameTime)) {
                    this.wobbler.update(gameTime, 0.5F - (ownerY - 0.25F));
                }
                targetRotation = angleToTarget + this.wobbler.rotation();
            } else {
                targetRotation = 0.5F - (ownerY - 0.25F - angleToTarget);
            }
            return Mth.positiveModulo(targetRotation, 1.0F);
        }

        private static boolean valid(Entity owner, @Nullable GlobalPos pos) {
            return pos != null && pos.dimension() == owner.level().dimension() && !(pos.pos().distToCenterSqr(owner.position()) < 1.0E-5F);
        }

        @Override
        public MapCodec<Compass> type() {
            return CODEC;
        }
    }

    public enum TimeSource implements StringRepresentable {
        RANDOM("random"),
        DAYTIME("daytime"),
        MOON_PHASE("moon_phase");

        public static final Codec<TimeSource> CODEC = StringRepresentable.fromEnum(TimeSource::values);
        private final String name;

        TimeSource(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }

        float get(Level level, RandomSource random) {
            if (this == RANDOM) {
                return random.nextFloat();
            }
            if (this == DAYTIME) {
                // native SUN_ANGLE / 360: the sun's position in its day cycle (0 at noon)
                return level.getTimeOfDay(1.0F);
            }
            return (float) level.getMoonPhase() / 8.0F;
        }
    }

    /** Native Time (clock needle). */
    public static final class Time implements RangeProperty {
        static final MapCodec<Time> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.BOOL.optionalFieldOf("wobble", true).forGetter(t -> t.wobble),
            TimeSource.CODEC.fieldOf("source").forGetter(t -> t.source)).apply(i, Time::new));
        private final boolean wobble;
        private final TimeSource source;
        private final RandomSource random = RandomSource.create();
        private final Wobbler wobbler;

        public Time(boolean wobble, TimeSource source) {
            this.wobble = wobble;
            this.source = source;
            this.wobbler = new Wobbler(wobble, 0.9F);
        }

        @Override
        public float get(Ctx ctx) {
            Level level = levelOf(ctx);
            if (level == null) {
                return 0.0F;
            }
            float target = this.source.get(level, this.random);
            long gameTime = level.getGameTime();
            if (this.wobbler.shouldUpdate(gameTime)) {
                this.wobbler.update(gameTime, target);
            }
            return this.wobbler.rotation();
        }

        @Override
        public MapCodec<Time> type() {
            return CODEC;
        }
    }

    static {
        IDS.put("custom_model_data", CustomModelDataFloat.CODEC)
            .put("bundle/fullness", BundleFullness.CODEC)
            .put("damage", Damage.CODEC)
            .put("cooldown", Cooldown.CODEC)
            .put("time", Time.CODEC)
            .put("compass", Compass.CODEC)
            .put("crossbow/pull", CrossbowPull.CODEC)
            .put("use_cycle", UseCycle.CODEC)
            .put("use_duration", UseDuration.CODEC)
            .put("count", Count.CODEC);
        MAP_CODEC = IDS.codec().dispatchMap("property", RangeProperty::type, c -> c);
    }
}
