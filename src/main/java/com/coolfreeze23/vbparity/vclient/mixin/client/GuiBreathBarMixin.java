package com.coolfreeze23.vbparity.vclient.mixin.client;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vclient.VClientContent;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * CL-01: the native breath bar (Hud.extractAirBubbles). Ten slots, spent ones drawn with {@code hud/air_empty}, the
 * popping bubble only under water with the {@code ui.hud.bubble_pop} warning (louder and higher as bubbles run out,
 * once per bubble), and a 0/1 px wobble on every other tick when all ten are empty. NeoForge's {@code rightHeight}
 * bookkeeping is kept, so the bar still sits above the vehicle hearts like native {@code getAirBubbleYLine}.
 */
@Mixin(Gui.class)
public abstract class GuiBreathBarMixin {
    @Unique
    private static final ResourceLocation VBP_AIR = ResourceLocation.withDefaultNamespace("hud/air");
    @Unique
    private static final ResourceLocation VBP_AIR_POPPING = ResourceLocation.withDefaultNamespace("hud/air_bursting");
    @Unique
    private static final ResourceLocation VBP_AIR_EMPTY = ResourceLocation.withDefaultNamespace("hud/air_empty");

    @Shadow
    @Final
    private Minecraft minecraft;
    @Shadow
    @Final
    private RandomSource random;
    @Shadow
    private int tickCount;
    @Shadow
    public int rightHeight;
    @Unique
    private int vbp$lastBubblePopSoundPlayed;

    @Shadow
    protected abstract Player getCameraPlayer();

    @Inject(method = "renderAirLevel", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeAirBubbles(GuiGraphics graphics, CallbackInfo ci) {
        if (!ParityConfig.NATIVE_BREATH_BAR.get()) {
            return;
        }
        ci.cancel();
        Player player = this.getCameraPlayer();
        if (player == null) {
            return;
        }
        int xRight = graphics.guiWidth() / 2 + 91;
        this.minecraft.getProfiler().push("air");
        int max = player.getMaxAirSupply();
        int current = Mth.clamp(player.getAirSupply(), 0, max);
        boolean underWater = player.isEyeInFluid(FluidTags.WATER);
        if (underWater || current < max) {
            int y = graphics.guiHeight() - this.rightHeight;
            int full = vbp$bubble(current, max, -2);
            int popping = vbp$bubble(current, max, 0);
            int empty = 10 - vbp$bubble(current, max, current != 0 && underWater ? 1 : 0);
            boolean isPopping = full != popping;
            if (!underWater) {
                this.vbp$lastBubblePopSoundPlayed = 0;
            }
            RenderSystem.enableBlend();
            for (int bubble = 1; bubble <= 10; bubble++) {
                int x = xRight - (bubble - 1) * 8 - 9;
                if (bubble <= full) {
                    graphics.blitSprite(VBP_AIR, x, y, 9, 9);
                } else if (isPopping && bubble == popping && underWater) {
                    graphics.blitSprite(VBP_AIR_POPPING, x, y, 9, 9);
                    if (this.vbp$lastBubblePopSoundPlayed != bubble) {
                        float volume = 0.5F + 0.1F * Math.max(0, empty - 3 + 1);
                        float pitch = 1.0F + 0.1F * Math.max(0, empty - 5 + 1);
                        player.playSound(VClientContent.sound(VClientContent.BUBBLE_POP), volume, pitch);
                        this.vbp$lastBubblePopSoundPlayed = bubble;
                    }
                } else if (bubble > 10 - empty) {
                    int wobble = empty == 10 && this.tickCount % 2 == 0 ? this.random.nextInt(2) : 0;
                    graphics.blitSprite(VBP_AIR_EMPTY, x, y + wobble, 9, 9);
                }
            }
            RenderSystem.disableBlend();
            this.rightHeight += 10;
        }
        this.minecraft.getProfiler().pop();
    }

    @Unique
    private static int vbp$bubble(int current, int max, int tickOffset) {
        return Mth.ceil((float) ((current + tickOffset) * 10) / max);
    }
}
