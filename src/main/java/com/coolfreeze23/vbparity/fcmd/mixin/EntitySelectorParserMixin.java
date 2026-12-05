package com.coolfreeze23.vbparity.fcmd.mixin;

import com.coolfreeze23.vbparity.fcmd.SelectorParserState;
import com.coolfreeze23.vbparity.fcmd.TypeOptionState;
import net.minecraft.commands.arguments.selector.EntitySelectorParser;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** FIN-SERVER-02: per-parse state of the native "type" option. */
@Mixin(EntitySelectorParser.class)
public abstract class EntitySelectorParserMixin implements SelectorParserState {
    @Unique
    private TypeOptionState vbp$typeOption;

    @Override
    public TypeOptionState vbp$typeOption() {
        if (this.vbp$typeOption == null) {
            this.vbp$typeOption = new TypeOptionState();
        }
        return this.vbp$typeOption;
    }
}
