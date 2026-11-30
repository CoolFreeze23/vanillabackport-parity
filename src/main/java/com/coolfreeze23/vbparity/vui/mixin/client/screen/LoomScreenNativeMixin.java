package com.coolfreeze23.vbparity.vui.mixin.client.screen;

import com.coolfreeze23.vbparity.vui.screen.NativeScreens;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.LoomScreen;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.LoomMenu;
import net.minecraft.world.level.block.entity.BannerPattern;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native LoomScreen: hovering a pattern button shows the pattern's name in the dye's colour ("Red Bordure"), and the
 * scroller is drawn disabled unless the list scrolls (more than 4 rows), not merely while patterns are shown.
 */
@Mixin(LoomScreen.class)
public abstract class LoomScreenNativeMixin extends AbstractContainerScreen<LoomMenu> {
    @Shadow private boolean displayPatterns;
    @Shadow private int startRow;

    @Shadow
    private int totalRowCount() {
        throw new AssertionError();
    }

    private LoomScreenNativeMixin(LoomMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @ModifyVariable(method = "renderBg", at = @At("STORE"), ordinal = 0)
    private ResourceLocation vbp$scrollerSprite(ResourceLocation sprite) {
        if (NativeScreens.on() && (NativeScreens.LOOM_SCROLLER.equals(sprite) || NativeScreens.LOOM_SCROLLER_DISABLED.equals(sprite))) {
            return this.displayPatterns && this.totalRowCount() > 4 ? NativeScreens.LOOM_SCROLLER : NativeScreens.LOOM_SCROLLER_DISABLED;
        }
        return sprite;
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void vbp$patternTooltip(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (!NativeScreens.on() || !this.displayPatterns) {
            return;
        }
        int x = this.leftPos + 60;
        int y = this.topPos + 13;
        List<Holder<BannerPattern>> patterns = this.menu.getSelectablePatterns();
        for (int row = 0; row < 4; row++) {
            for (int column = 0; column < 4; column++) {
                int index = (row + this.startRow) * 4 + column;
                if (index >= patterns.size()) {
                    return;
                }
                int posX = x + column * 14;
                int posY = y + row * 14;
                boolean hovered = mouseX >= posX && mouseY >= posY && mouseX < posX + 14 && mouseY < posY + 14;
                if (hovered && index != this.menu.getSelectedBannerPatternIndex()) {
                    ItemStack dye = this.menu.getDyeSlot().getItem();
                    DyeColor color = dye.getItem() instanceof DyeItem dyeItem ? dyeItem.getDyeColor() : DyeColor.WHITE;
                    graphics.renderTooltip(this.font, Component.translatable(patterns.get(index).value().translationKey() + "." + color.getName()),
                        mouseX, mouseY);
                    return;
                }
            }
        }
    }
}
