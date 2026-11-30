package com.coolfreeze23.vbparity.vui.menu;

/** Native SmithingMenu.hasRecipeError, on 1.21.1 smithing menus (server: computed; client: received). */
public interface SmithingErrorHolder {
    boolean vbp$hasRecipeError();

    void vbp$setRecipeError(boolean error);

    /** Client: the server sent the flag for this menu (an add-on server). */
    boolean vbp$hasServerRecipeError();
}
