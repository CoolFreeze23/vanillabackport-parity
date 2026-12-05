package com.coolfreeze23.vbparity.fui.mixin.client;

import com.coolfreeze23.vbparity.fui.FuiSwitches;
import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.EditServerScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * FIN-CLIENTUI-11: native ManageServerScreen. Titled "Add Server" (manageServer.add.title) when the multiplayer screen
 * adds a server and "Edit Server Info" (manageServer.edit.title) when it edits one; the name box hints "Minecraft
 * Server", an empty name is saved as that default, and Done only needs a valid address. The add flow is the one whose
 * server has no address yet (JoinMultiplayerScreen creates it with an empty one; an edited entry always has one).
 */
@Mixin(EditServerScreen.class)
public abstract class EditServerScreenNativeMixin extends Screen {
    @Unique
    private static final Component VBP_ADD_TITLE = Component.translatable("manageServer.add.title");
    @Unique
    private static final Component VBP_EDIT_TITLE = Component.translatable("manageServer.edit.title");
    @Unique
    private static final Component VBP_DEFAULT_SERVER_NAME = Component.translatable("selectServer.defaultName");

    @Shadow
    private Button addButton;
    @Shadow
    @Final
    private BooleanConsumer callback;
    @Shadow
    @Final
    private ServerData serverData;
    @Shadow
    private EditBox ipEdit;
    @Shadow
    private EditBox nameEdit;

    @Unique
    private boolean vbp$adding;

    protected EditServerScreenNativeMixin(Component title) {
        super(title);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void vbp$addOrEdit(Screen lastScreen, BooleanConsumer callback, ServerData serverData, CallbackInfo ci) {
        this.vbp$adding = serverData.ip.isEmpty();
    }

    @Override
    public Component getTitle() {
        if (!FuiSwitches.screens()) {
            return super.getTitle();
        }
        return this.vbp$adding ? VBP_ADD_TITLE : VBP_EDIT_TITLE;
    }

    @ModifyArg(method = "render",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;drawCenteredString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V"),
        index = 1)
    private Component vbp$drawnTitle(Component title) {
        return FuiSwitches.screens() ? this.getTitle() : title;
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void vbp$nameHint(CallbackInfo ci) {
        if (FuiSwitches.screens()) {
            this.nameEdit.setHint(VBP_DEFAULT_SERVER_NAME);
            this.vbp$updateDone();
        }
    }

    @Inject(method = "updateAddButtonStatus", at = @At("HEAD"), cancellable = true)
    private void vbp$doneNeedsAddressOnly(CallbackInfo ci) {
        if (FuiSwitches.screens()) {
            ci.cancel();
            this.vbp$updateDone();
        }
    }

    @Unique
    private void vbp$updateDone() {
        if (this.addButton != null && this.ipEdit != null) {
            this.addButton.active = ServerAddress.isValidAddress(this.ipEdit.getValue());
        }
    }

    @Inject(method = "onAdd", at = @At("HEAD"), cancellable = true)
    private void vbp$defaultName(CallbackInfo ci) {
        if (FuiSwitches.screens()) {
            ci.cancel();
            String name = this.nameEdit.getValue();
            this.serverData.name = name.isEmpty() ? VBP_DEFAULT_SERVER_NAME.getString() : name;
            this.serverData.ip = this.ipEdit.getValue();
            this.callback.accept(true);
        }
    }
}
