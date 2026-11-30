package com.coolfreeze23.vbparity.vui.mixin.client;

import com.coolfreeze23.vbparity.vui.screen.NativeOptionsLists;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.OptionsList;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Native OptionsList rows have their own heights (section headers are 13 or 31 px, option rows 25 px); 1.21.1's list
 * uses one item height. These overrides place rows by their summed heights. Lists without header rows keep the
 * 1.21.1 geometry exactly (every row is the item height).
 */
@Mixin(OptionsList.class)
public abstract class OptionsListHeightsMixin extends ContainerObjectSelectionList<OptionsList.Entry> {
    private OptionsListHeightsMixin(Minecraft minecraft, int width, int height, int y, int itemHeight) {
        super(minecraft, width, height, y, itemHeight);
    }

    private int vbp$offset(int index) {
        int sum = 0;
        int n = Math.min(index, this.children().size());
        for (int i = 0; i < n; i++) {
            sum += NativeOptionsLists.height(this.children().get(i), this.itemHeight);
        }
        return sum + Math.max(0, index - n) * this.itemHeight;
    }

    @Override
    protected int getRowTop(int index) {
        return this.getY() + 4 - (int) this.getScrollAmount() + this.vbp$offset(index) + this.headerHeight;
    }

    @Override
    protected int getRowBottom(int index) {
        int h = index >= 0 && index < this.children().size()
            ? NativeOptionsLists.height(this.children().get(index), this.itemHeight) : this.itemHeight;
        return this.getRowTop(index) + h;
    }

    @Override
    protected int getMaxPosition() {
        return this.vbp$offset(this.children().size()) + this.headerHeight;
    }

    @Override
    protected void centerScrollOn(OptionsList.Entry entry) {
        int index = this.children().indexOf(entry);
        int h = NativeOptionsLists.height(entry, this.itemHeight);
        this.setScrollAmount(this.vbp$offset(index) + h / 2 - this.height / 2);
    }
}
