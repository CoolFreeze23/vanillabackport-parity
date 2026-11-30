package com.coolfreeze23.vbparity.vui.mixin.client.screen;

import com.coolfreeze23.vbparity.vui.screen.LineLimited;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.MultilineTextField;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native 26.2 MultilineTextField.setLineLimit: typing or pasting that would make the text wrap to more lines than the
 * limit is refused (overflowsLineLimit: wrapped lines, plus one for a trailing newline). Unlimited unless set (only
 * the native book editor sets it).
 */
@Mixin(MultilineTextField.class)
public abstract class MultilineTextFieldLineLimitMixin implements LineLimited {
    @Shadow
    @Final
    private Font font;
    @Shadow
    @Final
    private int width;
    @Shadow
    private String value;
    @Shadow
    private int cursor;
    @Shadow
    private int selectCursor;

    @Shadow
    protected abstract void onValueChange();

    @Unique
    private int vbp$lineLimit = Integer.MAX_VALUE;
    @Unique
    private String vbp$beforeValue;
    @Unique
    private int vbp$beforeCursor;
    @Unique
    private int vbp$beforeSelect;

    @Override
    public void vbp$setLineLimit(int lineLimit) {
        this.vbp$lineLimit = lineLimit;
    }

    @Inject(method = "insertText", at = @At("HEAD"))
    private void vbp$remember(String text, CallbackInfo ci) {
        this.vbp$beforeValue = this.value;
        this.vbp$beforeCursor = this.cursor;
        this.vbp$beforeSelect = this.selectCursor;
    }

    @Inject(method = "insertText", at = @At("TAIL"))
    private void vbp$refuseOverflow(String text, CallbackInfo ci) {
        if (this.vbp$lineLimit == Integer.MAX_VALUE || this.vbp$beforeValue == null || this.value.equals(this.vbp$beforeValue)) {
            return;
        }
        int lines = this.font.getSplitter().splitLines(this.value, this.width, Style.EMPTY).size() + (this.value.endsWith("\n") ? 1 : 0);
        if (lines > this.vbp$lineLimit) {
            this.value = this.vbp$beforeValue;
            this.cursor = this.vbp$beforeCursor;
            this.selectCursor = this.vbp$beforeSelect;
            this.onValueChange();
        }
    }
}
