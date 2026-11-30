package com.coolfreeze23.vbparity.vui.mixin.menu;

import com.coolfreeze23.vbparity.vui.menu.SmithingErrorHolder;
import net.minecraft.world.inventory.SmithingMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** The native hasRecipeError value carried by a smithing menu (see ItemCombinerMenuSmithingErrorMixin). */
@Mixin(SmithingMenu.class)
public abstract class SmithingMenuErrorMixin implements SmithingErrorHolder {
    @Unique
    private boolean vbp$recipeError;
    @Unique
    private boolean vbp$serverRecipeError;

    @Override
    public boolean vbp$hasRecipeError() {
        return this.vbp$recipeError;
    }

    @Override
    public void vbp$setRecipeError(boolean error) {
        this.vbp$recipeError = error;
        this.vbp$serverRecipeError = true;
    }

    @Override
    public boolean vbp$hasServerRecipeError() {
        return this.vbp$serverRecipeError;
    }
}
