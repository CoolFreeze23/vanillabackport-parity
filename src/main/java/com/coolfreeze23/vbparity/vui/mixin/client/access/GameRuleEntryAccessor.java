package com.coolfreeze23.vbparity.vui.mixin.client.access;

import java.util.List;
import net.minecraft.client.gui.screens.worldselection.EditGameRulesScreen;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(EditGameRulesScreen.GameRuleEntry.class)
public interface GameRuleEntryAccessor {
    @Accessor("label")
    List<FormattedCharSequence> vbp$label();
}
