package com.coolfreeze23.vbparity.fformats.format;

import javax.annotation.Nullable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;

/**
 * The current game's list-form custom_model_data read from 1.21.1's single int. The game's own upgrade of old worlds
 * turns {@code custom_model_data: N} into {@code {floats: [N]}}, so the int is float 0 and there are no flags, strings or
 * colours.
 */
public final class ModelData {
    private ModelData() {
    }

    @Nullable
    public static Float floatAt(ItemStack stack, int index) {
        CustomModelData data = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        return data != null && index == 0 ? (float) data.value() : null;
    }

    @Nullable
    public static Boolean flag(ItemStack stack, int index) {
        return null;
    }

    @Nullable
    public static String string(ItemStack stack, int index) {
        return null;
    }

    @Nullable
    public static Integer color(ItemStack stack, int index) {
        return null;
    }
}
