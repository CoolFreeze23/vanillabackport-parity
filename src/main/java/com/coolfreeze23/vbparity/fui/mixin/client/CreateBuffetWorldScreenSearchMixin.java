package com.coolfreeze23.vbparity.fui.mixin.client;

import com.coolfreeze23.vbparity.fui.FuiSwitches;
import com.coolfreeze23.vbparity.fui.client.ScreenSearch;
import com.coolfreeze23.vbparity.vui.mixin.client.AbstractSelectionListAccessor;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.CreateBuffetWorldScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * FIN-CLIENTUI-11: native CreateBuffetWorldScreen header: the title and a 200x15 search box (hint "Search...") instead
 * of "Please select a biome" (header 13 + 9 + 3 + 15 px, rows 3 apart). Typing keeps the biomes whose name contains the
 * text (lower-case), in the same sorted order.
 */
@Mixin(CreateBuffetWorldScreen.class)
public abstract class CreateBuffetWorldScreenSearchMixin extends Screen {
    @Unique
    private static final Component VBP_SEARCH_HINT = ScreenSearch.hint("createWorld.customize.buffet.search");

    @Shadow
    @Final
    private HeaderAndFooterLayout layout;

    @Unique
    private final List<Object> vbp$allEntries = new ArrayList<>();
    @Unique
    @Nullable
    private Object vbp$entriesOf;

    protected CreateBuffetWorldScreenSearchMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("HEAD"))
    private void vbp$headerHeight(CallbackInfo ci) {
        if (FuiSwitches.screens()) {
            this.layout.setHeaderHeight(13 + 9 + 3 + 15);
        }
    }

    @ModifyArg(method = "init",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/layouts/LinearLayout;spacing(I)Lnet/minecraft/client/gui/layouts/LinearLayout;", ordinal = 0))
    private int vbp$headerSpacing(int spacing) {
        return FuiSwitches.screens() ? 3 : spacing;
    }

    /** The second header row: the search box in place of the "Please select a biome" line. */
    @WrapOperation(method = "init",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/layouts/LinearLayout;addChild(Lnet/minecraft/client/gui/layouts/LayoutElement;)Lnet/minecraft/client/gui/layouts/LayoutElement;",
            ordinal = 1))
    private LayoutElement vbp$searchBox(LinearLayout header, LayoutElement info, Operation<LayoutElement> original) {
        if (!FuiSwitches.screens()) {
            return original.call(header, info);
        }
        EditBox search = new EditBox(this.font, 200, 15, Component.empty());
        search.setHint(VBP_SEARCH_HINT);
        search.setResponder(this::vbp$filter);
        original.call(header, search);
        return info;
    }

    @Unique
    @SuppressWarnings({"unchecked", "rawtypes"})
    private void vbp$filter(String filter) {
        ObjectSelectionList<?> list = ScreenSearch.findList(this);
        if (list == null) {
            return;
        }
        if (this.vbp$entriesOf != list) {
            this.vbp$entriesOf = list;
            this.vbp$allEntries.clear();
            this.vbp$allEntries.addAll(list.children());
        }
        String lower = filter.toLowerCase(Locale.ROOT);
        List<Object> kept = new ArrayList<>();
        for (Object entry : this.vbp$allEntries) {
            if (filter.isEmpty() || ((BuffetEntryAccessor) entry).vbp$name().getString().toLowerCase(Locale.ROOT).contains(lower)) {
                kept.add(entry);
            }
        }
        ((AbstractSelectionListAccessor) list).vbp$replaceEntries((List) kept);
        list.clampScrollAmount();
    }
}
