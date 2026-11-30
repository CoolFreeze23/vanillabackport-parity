package com.coolfreeze23.vbparity.vui.mixin.client.screen;

import com.coolfreeze23.vbparity.vui.screen.NativeScreens;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native EffectsInInventory: one nine-slice background per effect (effect_background, or effect_background_ambient for
 * beacon effects) as wide as its text needs (up to the space left minus 7), icon at +7,+7, name at +32,+7 and the
 * duration 9 px below in 0xFF808080; a name that doesn't fit is clipped and the pair shows as a tooltip.
 * NeoForge's per-effect render hooks and shouldRenderEffect filter are kept.
 */
@Mixin(EffectRenderingInventoryScreen.class)
public abstract class EffectsInInventoryMixin<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
    private EffectsInInventoryMixin(T menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Inject(method = "renderEffects", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeEffects(GuiGraphics graphics, int mouseX, int mouseY, CallbackInfo ci) {
        if (!NativeScreens.on()) {
            return;
        }
        ci.cancel();
        int x0 = this.leftPos + this.imageWidth + 2;
        int availableWidth = this.width - x0;
        Collection<MobEffectInstance> active = this.minecraft.player.getActiveEffects();
        if (active.isEmpty() || availableWidth < 32) {
            return;
        }
        int maxWidth = availableWidth >= 120 ? availableWidth - 7 : 32;
        int yStep = 33;
        if (active.size() > 5) {
            yStep = 132 / (active.size() - 1);
        }
        List<MobEffectInstance> sorted = active.stream().filter(net.neoforged.neoforge.client.ClientHooks::shouldRenderEffect).sorted().toList();
        int y0 = this.topPos;
        Font font = this.font;
        for (MobEffectInstance effect : sorted) {
            Component name = vbp$effectName(effect);
            Component duration = MobEffectUtil.formatDuration(effect, 1.0F, this.minecraft.level.tickRateManager().tickrate());
            int nameWidth = 32 + font.width(name) + 7;
            int durationWidth = 32 + font.width(duration) + 7;
            int textureWidth = Math.min(maxWidth, Math.max(nameWidth, durationWidth));
            com.mojang.blaze3d.systems.RenderSystem.enableBlend();
            graphics.blitSprite(effect.isAmbient() ? NativeScreens.EFFECT_BACKGROUND_AMBIENT : NativeScreens.EFFECT_BACKGROUND, x0, y0, textureWidth, 32);
            com.mojang.blaze3d.systems.RenderSystem.disableBlend();
            var renderer = net.neoforged.neoforge.client.extensions.common.IClientMobEffectExtensions.of(effect);
            int maxTextWidth = textureWidth - 32 - 7;
            boolean compact;
            if (maxTextWidth > 0 && !renderer.renderInventoryText(effect, (EffectRenderingInventoryScreen<?>) (Object) this, graphics, x0, y0, 0)) {
                boolean clip = font.width(name) > maxTextWidth;
                // Native ComponentRenderUtils.clipText: cut to the width minus an ellipsis, then the ellipsis.
                FormattedCharSequence text = clip
                    ? net.minecraft.locale.Language.getInstance().getVisualOrder(net.minecraft.network.chat.FormattedText.composite(
                        font.substrByWidth(name, maxTextWidth - font.width(CommonComponents.ELLIPSIS)), CommonComponents.ELLIPSIS))
                    : name.getVisualOrderText();
                graphics.drawString(font, text, x0 + 32, y0 + 7, -1);
                graphics.drawString(font, duration, x0 + 32, y0 + 7 + 9, -8355712);
                compact = clip;
            } else {
                compact = maxTextWidth <= 0;
            }
            if (compact && mouseX >= x0 && mouseX <= x0 + textureWidth && mouseY >= y0 && mouseY <= y0 + yStep) {
                List<Component> lines = net.neoforged.neoforge.client.ClientHooks.getEffectTooltip(
                    (EffectRenderingInventoryScreen<?>) (Object) this, effect, List.of(name, duration));
                graphics.renderTooltip(font, lines, Optional.empty(), mouseX, mouseY);
            }
            if (!renderer.renderInventoryIcon(effect, (EffectRenderingInventoryScreen<?>) (Object) this, graphics, x0 + 7, y0, 0)) {
                TextureAtlasSprite sprite = this.minecraft.getMobEffectTextures().get(effect.getEffect());
                graphics.blit(x0 + 7, y0 + 7, 0, 18, 18, sprite);
            }
            y0 += yStep;
        }
    }

    private static Component vbp$effectName(MobEffectInstance effect) {
        MutableComponent name = effect.getEffect().value().getDisplayName().copy();
        if (effect.getAmplifier() >= 1 && effect.getAmplifier() <= 9) {
            name.append(CommonComponents.SPACE).append(Component.translatable("enchantment.level." + (effect.getAmplifier() + 1)));
        }
        return name;
    }
}
