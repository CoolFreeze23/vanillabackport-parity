package com.coolfreeze23.vbparity.fnet.mixin.client;

import com.coolfreeze23.vbparity.fnet.TabHats;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.UUID;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.numbers.NumberFormat;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * FIN-CLIENTUI-03 / FIN-SERVER-34: native tab list. A player without a score in a list objective shows no score (not a
 * yellow 0), and the face's hat layer follows the hat flag the server sends for every listed player, also for players
 * too far away to be loaded.
 */
@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabOverlayFnetMixin {
    @Unique
    private UUID vbp$faceOwner;

    @WrapOperation(method = "render", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/scores/ReadOnlyScoreInfo;safeFormatValue(Lnet/minecraft/world/scores/ReadOnlyScoreInfo;Lnet/minecraft/network/chat/numbers/NumberFormat;)Lnet/minecraft/network/chat/MutableComponent;"))
    private MutableComponent vbp$noScoreNoText(ReadOnlyScoreInfo score, NumberFormat format, Operation<MutableComponent> original) {
        if (score == null && ParityConfig.on(ParityConfig.NATIVE_TAB_LIST)) {
            return Component.empty();
        }
        return original.call(score, format);
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/multiplayer/ClientLevel;getPlayerByUUID(Ljava/util/UUID;)Lnet/minecraft/world/entity/player/Player;"))
    private Player vbp$faceOwner(ClientLevel level, UUID id, Operation<Player> original) {
        this.vbp$faceOwner = id;
        return original.call(level, id);
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/components/PlayerFaceRenderer;draw(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/resources/ResourceLocation;IIIZZ)V"))
    private void vbp$serverHat(GuiGraphics graphics, ResourceLocation skin, int x, int y, int size, boolean hat, boolean upsideDown, Operation<Void> original) {
        boolean shown = this.vbp$faceOwner != null ? TabHats.shown(this.vbp$faceOwner, hat) : hat;
        original.call(graphics, skin, x, y, size, shown, upsideDown);
    }
}
