package com.coolfreeze23.vbparity.vui.mixin.client.screen;

import com.coolfreeze23.vbparity.vui.screen.NativeScreens;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * CL-18 native SystemToast: title and message both wrap at 200 px, the toast is max(160, widest line) + 30 wide and
 * 20 + (title lines - 1) * 12 + max(message lines, 1) * 12 high, drawn with the 160x64 nine-slice toast/system
 * sprite (native_screens pack) instead of 1.21.1's 160x32 rows.
 */
@Mixin(SystemToast.class)
public abstract class SystemToastNativeMixin {
    @Shadow private Component title;
    @Shadow private List<FormattedCharSequence> messageLines;
    @Shadow private long lastChanged;
    @Shadow private boolean changed;
    @Shadow private boolean forceHide;
    @Shadow @Final private SystemToast.SystemToastId id;

    @Unique
    private List<FormattedCharSequence> vbp$messageLines;

    @Unique
    private static final ResourceLocation VBP_BACKGROUND = ResourceLocation.withDefaultNamespace("toast/system");

    @Unique
    private static List<FormattedCharSequence> vbp$split(@Nullable Component text) {
        return text == null ? List.of() : Minecraft.getInstance().font.split(text, 200);
    }

    @Inject(method = "<init>(Lnet/minecraft/client/gui/components/toasts/SystemToast$SystemToastId;Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/Component;)V",
        at = @At("TAIL"))
    private void vbp$captureMessage(SystemToast.SystemToastId id, Component title, @Nullable Component message, CallbackInfo ci) {
        this.vbp$messageLines = vbp$split(message);
    }

    @Inject(method = "reset", at = @At("TAIL"))
    private void vbp$captureReset(Component title, @Nullable Component message, CallbackInfo ci) {
        this.vbp$messageLines = vbp$split(message);
    }

    @Unique
    private List<FormattedCharSequence> vbp$titleLines() {
        return vbp$split(this.title);
    }

    @Unique
    private List<FormattedCharSequence> vbp$messages() {
        return this.vbp$messageLines != null ? this.vbp$messageLines : this.messageLines;
    }

    @Inject(method = "width", at = @At("HEAD"), cancellable = true)
    private void vbp$width(CallbackInfoReturnable<Integer> cir) {
        if (NativeScreens.on()) {
            Font font = Minecraft.getInstance().font;
            int width = Math.max(160, Stream.concat(this.vbp$titleLines().stream(), this.vbp$messages().stream()).mapToInt(font::width).max().orElse(200));
            cir.setReturnValue(width + 30);
        }
    }

    @Inject(method = "height", at = @At("HEAD"), cancellable = true)
    private void vbp$height(CallbackInfoReturnable<Integer> cir) {
        if (NativeScreens.on()) {
            cir.setReturnValue(20 + (this.vbp$titleLines().size() - 1) * 12 + Math.max(this.vbp$messages().size(), 1) * 12);
        }
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void vbp$render(GuiGraphics graphics, ToastComponent toasts, long timeSinceLastVisible, CallbackInfoReturnable<Toast.Visibility> cir) {
        if (!NativeScreens.on()) {
            return;
        }
        if (this.changed) {
            this.lastChanged = timeSinceLastVisible;
            this.changed = false;
        }
        SystemToast self = (SystemToast) (Object) this;
        Font font = toasts.getMinecraft().font;
        RenderSystem.enableBlend();
        graphics.blitSprite(VBP_BACKGROUND, 0, 0, self.width(), self.height());
        RenderSystem.disableBlend();
        List<FormattedCharSequence> titleLines = this.vbp$titleLines();
        List<FormattedCharSequence> messages = this.vbp$messages();
        if (messages.isEmpty()) {
            vbp$lines(graphics, font, titleLines, 12, -256);
        } else {
            vbp$lines(graphics, font, titleLines, 7, -256);
            vbp$lines(graphics, font, messages, 7 + titleLines.size() * 12, -1);
        }
        double displayTime = this.id.displayTime * toasts.getNotificationDisplayTimeMultiplier();
        long sinceUpdate = timeSinceLastVisible - this.lastChanged;
        cir.setReturnValue(!this.forceHide && sinceUpdate < displayTime ? Toast.Visibility.SHOW : Toast.Visibility.HIDE);
    }

    @Unique
    private static void vbp$lines(GuiGraphics graphics, Font font, List<FormattedCharSequence> lines, int yStart, int color) {
        for (int i = 0; i < lines.size(); i++) {
            graphics.drawString(font, lines.get(i), 18, yStart + i * 12, color, false);
        }
    }
}
