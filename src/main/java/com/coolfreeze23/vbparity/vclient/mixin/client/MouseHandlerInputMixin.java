package com.coolfreeze23.vbparity.vclient.mixin.client;

import com.coolfreeze23.vbparity.vclient.NativeFramerate;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** CL-13: mouse buttons, scrolling, movement and dropped files count as input (native MouseHandler). */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerInputMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "onPress", at = @At("HEAD"))
    private void vbp$press(long windowPointer, int button, int action, int modifiers, CallbackInfo ci) {
        if (windowPointer == this.minecraft.getWindow().getWindow()) {
            NativeFramerate.onInputReceived();
        }
    }

    @Inject(method = "onScroll", at = @At("HEAD"))
    private void vbp$scroll(long windowPointer, double xOffset, double yOffset, CallbackInfo ci) {
        if (windowPointer == this.minecraft.getWindow().getWindow()) {
            NativeFramerate.onInputReceived();
        }
    }

    @Inject(method = "onMove", at = @At("HEAD"))
    private void vbp$move(long windowPointer, double xpos, double ypos, CallbackInfo ci) {
        if (windowPointer == this.minecraft.getWindow().getWindow()) {
            NativeFramerate.onInputReceived();
        }
    }

    @Inject(method = "onDrop", at = @At("HEAD"))
    private void vbp$drop(long windowPointer, List<Path> files, int failedFiles, CallbackInfo ci) {
        NativeFramerate.onInputReceived();
    }
}
