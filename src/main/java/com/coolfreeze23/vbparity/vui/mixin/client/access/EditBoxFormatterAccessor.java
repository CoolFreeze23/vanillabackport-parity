package com.coolfreeze23.vbparity.vui.mixin.client.access;

import java.util.function.BiFunction;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(EditBox.class)
public interface EditBoxFormatterAccessor {
    @Accessor("formatter")
    BiFunction<String, Integer, FormattedCharSequence> vbp$formatter();
}
