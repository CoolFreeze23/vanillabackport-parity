package com.coolfreeze23.vbparity.vui.options;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.OptionInstance;
import net.minecraft.util.Mth;

/** Native OptionInstance.SliderableEnum: an enum shown as a slider (the graphics preset). */
public record SliderableEnum<T>(List<T> values, Codec<T> codec) implements OptionInstance.SliderableValueSet<T> {
    @Override
    public double toSliderValue(T value) {
        if (value == this.values.getFirst()) {
            return 0.0;
        }
        return value == this.values.getLast() ? 1.0 : Mth.map(this.values.indexOf(value), 0.0, this.values.size() - 1, 0.0, 1.0);
    }

    @Override
    public T fromSliderValue(double slider) {
        if (slider >= 1.0) {
            slider = 0.99999F;
        }
        int index = Mth.floor(Mth.map(slider, 0.0, 1.0, 0.0, this.values.size()));
        return this.values.get(Mth.clamp(index, 0, this.values.size() - 1));
    }

    @Override
    public Optional<T> validateValue(T value) {
        return this.values.indexOf(value) > -1 ? Optional.of(value) : Optional.empty();
    }
}
