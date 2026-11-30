package com.coolfreeze23.vbparity.sweep.env;

import com.mojang.serialization.Codec;
import java.util.Objects;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/** Native 26.2 {@code EnvironmentAttribute}; the id is the native {@code minecraft:environment_attribute} key. */
public final class EnvAttribute<Value> {
    private final ResourceLocation id;
    private final AttributeType<Value> type;
    private final Value defaultValue;
    private final AttributeRange<Value> valueRange;
    private final boolean isSyncable;
    private final boolean isPositional;
    private final boolean isSpatiallyInterpolated;

    private EnvAttribute(ResourceLocation id, AttributeType<Value> type, Value defaultValue, AttributeRange<Value> valueRange,
                         boolean isSyncable, boolean isPositional, boolean isSpatiallyInterpolated) {
        this.id = id;
        this.type = type;
        this.defaultValue = defaultValue;
        this.valueRange = valueRange;
        this.isSyncable = isSyncable;
        this.isPositional = isPositional;
        this.isSpatiallyInterpolated = isSpatiallyInterpolated;
    }

    public static <Value> Builder<Value> builder(AttributeType<Value> type) {
        return new Builder<>(type);
    }

    public ResourceLocation id() {
        return this.id;
    }

    public AttributeType<Value> type() {
        return this.type;
    }

    public Value defaultValue() {
        return this.defaultValue;
    }

    public Codec<Value> valueCodec() {
        return this.type.valueCodec().validate(this.valueRange::validate);
    }

    public Value sanitizeValue(Value value) {
        return this.valueRange.sanitize(value);
    }

    public boolean isSyncable() {
        return this.isSyncable;
    }

    public boolean isPositional() {
        return this.isPositional;
    }

    public boolean isSpatiallyInterpolated() {
        return this.isSpatiallyInterpolated;
    }

    @Override
    public String toString() {
        return this.id.toString();
    }

    public static final class Builder<Value> {
        private final AttributeType<Value> type;
        @Nullable
        private Value defaultValue;
        private AttributeRange<Value> valueRange = AttributeRange.any();
        private boolean isSyncable = false;
        private boolean isPositional = true;
        private boolean isSpatiallyInterpolated = false;

        Builder(AttributeType<Value> type) {
            this.type = type;
        }

        public Builder<Value> defaultValue(Value defaultValue) {
            this.defaultValue = defaultValue;
            return this;
        }

        public Builder<Value> valueRange(AttributeRange<Value> valueRange) {
            this.valueRange = valueRange;
            return this;
        }

        public Builder<Value> syncable() {
            this.isSyncable = true;
            return this;
        }

        public Builder<Value> notPositional() {
            this.isPositional = false;
            return this;
        }

        public Builder<Value> spatiallyInterpolated() {
            this.isSpatiallyInterpolated = true;
            return this;
        }

        EnvAttribute<Value> build(ResourceLocation id) {
            return new EnvAttribute<>(id, this.type, Objects.requireNonNull(this.defaultValue, "Missing default value"), this.valueRange,
                    this.isSyncable, this.isPositional, this.isSpatiallyInterpolated);
        }
    }
}
