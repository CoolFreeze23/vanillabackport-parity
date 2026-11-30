package com.coolfreeze23.vbparity.vui.mixin.client.screen;

import com.coolfreeze23.vbparity.vui.screen.NativeScreens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.gui.screens.inventory.SignEditScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native 26.2 SignEditScreen: the sign is the flat GUI texture {@code textures/gui/signs/<wood>.png} (24x26, scaled
 * 3.9 around the text, 27 px below it) instead of the 3D sign model; a wall sign shows only the board (the top 12 px,
 * no post) and its text stays at the same height as a standing sign's. A wood type without that texture keeps the
 * 1.21.1 model.
 */
@Mixin(SignEditScreen.class)
public abstract class SignEditScreenNativeMixin extends AbstractSignEditScreen {
    @Unique
    private ResourceLocation vbp$texture;

    protected SignEditScreenNativeMixin(SignBlockEntity sign, boolean isFrontText, boolean shouldFilter, Component title) {
        super(sign, isFrontText, shouldFilter, title);
    }

    @Unique
    private boolean vbp$flat() {
        if (!NativeScreens.on()) {
            return false;
        }
        if (this.vbp$texture == null) {
            this.vbp$texture = ResourceLocation.parse(this.woodType.name() + ".png").withPrefix("textures/gui/signs/");
        }
        return Minecraft.getInstance().getResourceManager().getResource(this.vbp$texture).isPresent();
    }

    @Inject(method = "offsetSign", at = @At("HEAD"), cancellable = true)
    private void vbp$sameHeight(GuiGraphics graphics, BlockState state, CallbackInfo ci) {
        if (this.vbp$flat()) {
            ci.cancel();
            graphics.pose().translate(this.width / 2.0F, 90.0F, 50.0F);
        }
    }

    @Inject(method = "renderSignBackground", at = @At("HEAD"), cancellable = true)
    private void vbp$flatSign(GuiGraphics graphics, BlockState state, CallbackInfo ci) {
        if (!this.vbp$flat()) {
            return;
        }
        ci.cancel();
        boolean wall = !(state.getBlock() instanceof StandingSignBlock);
        int displayedHeight = wall ? 12 : 26;
        graphics.pose().translate(0.0F, 27.0F, 0.0F);
        graphics.pose().scale(3.9F, 3.9F, 1.0F);
        graphics.blit(this.vbp$texture, -12, -13, 0.0F, 0.0F, 24, displayedHeight, 24, 26);
    }
}
