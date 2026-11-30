package com.coolfreeze23.vbparity.vui.mixin.client;

import com.coolfreeze23.vbparity.vui.screen.NativeOptionsLists;
import java.util.List;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.OptionsList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The (final) getEntryAtPosition for the options list, with rows placed by their own heights (OptionsListHeightsMixin). */
@Mixin(AbstractSelectionList.class)
public abstract class AbstractSelectionListHeightsMixin<E extends AbstractSelectionList.Entry<E>> {
    @Shadow @Final protected int itemHeight;
    @Shadow protected int headerHeight;

    @Shadow public abstract List<E> children();

    @Shadow public abstract int getRowWidth();

    @Shadow public abstract double getScrollAmount();

    @Inject(method = "getEntryAtPosition", at = @At("HEAD"), cancellable = true)
    private void vbp$variableHeights(double mouseX, double mouseY, CallbackInfoReturnable<E> cir) {
        if (!((Object) this instanceof OptionsList list)) {
            return;
        }
        List<E> entries = this.children();
        boolean variable = false;
        for (E entry : entries) {
            if (entry instanceof NativeOptionsLists.VariableHeight) {
                variable = true;
                break;
            }
        }
        if (!variable) {
            return;
        }
        int half = this.getRowWidth() / 2;
        int center = list.getX() + list.getWidth() / 2;
        int y = (int) Math.floor(mouseY - list.getY()) - this.headerHeight + (int) this.getScrollAmount() - 4;
        if (mouseX < center - half || mouseX > center + half || y < 0) {
            cir.setReturnValue(null);
            return;
        }
        int top = 0;
        for (E entry : entries) {
            int h = NativeOptionsLists.height(entry, this.itemHeight);
            if (y < top + h) {
                cir.setReturnValue(entry);
                return;
            }
            top += h;
        }
        cir.setReturnValue(null);
    }
}
