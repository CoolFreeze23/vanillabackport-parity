package com.coolfreeze23.vbparity.fui.mixin.client;

import com.coolfreeze23.vbparity.fui.FuiSwitches;
import com.coolfreeze23.vbparity.fui.client.ScreenSearch;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.packs.PackSelectionModel;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import net.minecraft.client.gui.screens.packs.TransferableSelectionList;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * FIN-CLIENTUI-11: native PackSelectionScreen header: title, drag-and-drop line and a 200x15 search box (hint
 * "Search...", focused first; header 4 + 9 + 4 + 9 + 4 + 15 + 4 px, rows 4 apart). Both pack lists keep the packs whose
 * id, title or description contains the text (lower-case).
 */
@Mixin(PackSelectionScreen.class)
public abstract class PackSelectionScreenSearchMixin extends Screen {
    @Unique
    private static final Component VBP_SEARCH_HINT = ScreenSearch.hint("gui.packSelection.search");

    @Shadow
    @Final
    private HeaderAndFooterLayout layout;
    @Shadow
    @Final
    private PackSelectionModel model;
    @Shadow
    private TransferableSelectionList availablePackList;
    @Shadow
    private TransferableSelectionList selectedPackList;

    @Unique
    @Nullable
    private LinearLayout vbp$header;
    @Unique
    @Nullable
    private EditBox vbp$search;

    protected PackSelectionScreenSearchMixin(Component title) {
        super(title);
    }

    @Shadow
    private void updateList(TransferableSelectionList selection, Stream<PackSelectionModel.Entry> models) {
    }

    @WrapOperation(method = "init",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/layouts/LinearLayout;spacing(I)Lnet/minecraft/client/gui/layouts/LinearLayout;", ordinal = 0))
    private LinearLayout vbp$header(LinearLayout layout, int spacing, Operation<LinearLayout> original) {
        if (!FuiSwitches.screens()) {
            this.vbp$header = null;
            this.vbp$search = null;
            return original.call(layout, spacing);
        }
        this.vbp$header = original.call(layout, 4);
        return this.vbp$header;
    }

    @Inject(method = "init", at = @At(value = "NEW", target = "net/minecraft/client/gui/screens/packs/TransferableSelectionList", ordinal = 0))
    private void vbp$searchBox(CallbackInfo ci) {
        if (this.vbp$header == null) {
            return;
        }
        this.layout.setHeaderHeight(4 + 9 + 4 + 9 + 4 + 15 + 4);
        this.vbp$search = this.vbp$header.addChild(new EditBox(this.font, 0, 0, 200, 15, Component.empty()));
        this.vbp$search.setHint(VBP_SEARCH_HINT);
        this.vbp$search.setResponder(this::vbp$filter);
    }

    @Override
    protected void setInitialFocus() {
        if (this.vbp$search != null) {
            this.setInitialFocus(this.vbp$search);
        } else {
            super.setInitialFocus();
        }
    }

    /** Native updateFilteredEntries: refill both lists from the model through the filter. */
    @Unique
    private void vbp$filter(String value) {
        if (this.selectedPackList != null) {
            this.updateList(this.selectedPackList, this.model.getSelected());
        }
        if (this.availablePackList != null) {
            this.updateList(this.availablePackList, this.model.getUnselected());
        }
    }

    /** Native filterEntries on every list refill (populateLists and the search box). */
    @ModifyVariable(method = "updateList", at = @At("HEAD"), argsOnly = true)
    private Stream<PackSelectionModel.Entry> vbp$filtered(Stream<PackSelectionModel.Entry> models) {
        if (this.vbp$search == null || !FuiSwitches.screens()) {
            return models;
        }
        String value = this.vbp$search.getValue();
        if (value.isBlank()) {
            return models;
        }
        String lower = value.toLowerCase(Locale.ROOT);
        return models.filter(entry -> entry.getId().toLowerCase(Locale.ROOT).contains(lower)
            || entry.getTitle().getString().toLowerCase(Locale.ROOT).contains(lower)
            || entry.getDescription().getString().toLowerCase(Locale.ROOT).contains(lower));
    }
}
