package com.coolfreeze23.vbparity.fui.mixin.client;

import com.coolfreeze23.vbparity.fui.FuiSwitches;
import com.coolfreeze23.vbparity.fui.client.ScreenSearch;
import com.coolfreeze23.vbparity.vui.mixin.client.AbstractSelectionListAccessor;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.resources.language.LanguageInfo;
import net.minecraft.client.resources.language.LanguageManager;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * FIN-CLIENTUI-11: native LanguageSelectScreen header: the title and a 200x15 search box (hint "Search...", focused
 * first; header 12 + 9 + 15 px). Typing keeps the languages whose name or region contains the text (lower-case).
 */
@Mixin(LanguageSelectScreen.class)
public abstract class LanguageSelectScreenSearchMixin extends OptionsSubScreen {
    @Unique
    private static final Component VBP_SEARCH_HINT = ScreenSearch.hint("gui.language.search");

    @Shadow
    @Final
    LanguageManager languageManager;

    @Unique
    @Nullable
    private EditBox vbp$search;
    @Unique
    private final List<Object> vbp$allEntries = new ArrayList<>();
    @Unique
    @Nullable
    private Object vbp$entriesOf;

    protected LanguageSelectScreenSearchMixin(Screen lastScreen, Options options, Component title) {
        super(lastScreen, options, title);
    }

    @Override
    protected void addTitle() {
        if (!FuiSwitches.screens()) {
            this.vbp$search = null;
            super.addTitle();
            return;
        }
        LinearLayout header = this.layout.addToHeader(LinearLayout.vertical().spacing(4));
        header.defaultCellSetting().alignHorizontallyCenter();
        header.addChild(new StringWidget(this.title, this.font));
        this.vbp$search = header.addChild(new EditBox(this.font, 0, 0, 200, 15, Component.empty()));
        this.vbp$search.setHint(VBP_SEARCH_HINT);
        this.vbp$search.setResponder(this::vbp$filter);
        this.layout.setHeaderHeight((int) (12.0 + 9.0 + 15.0));
    }

    @Override
    protected void setInitialFocus() {
        if (this.vbp$search != null) {
            this.setInitialFocus(this.vbp$search);
        } else {
            super.setInitialFocus();
        }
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
            LanguageInfo info = this.languageManager.getLanguage(((LanguageEntryAccessor) entry).vbp$code());
            if (filter.isEmpty() || info != null && (info.name().toLowerCase(Locale.ROOT).contains(lower)
                || info.region().toLowerCase(Locale.ROOT).contains(lower))) {
                kept.add(entry);
            }
        }
        ((AbstractSelectionListAccessor) list).vbp$replaceEntries((List) kept);
        list.clampScrollAmount();
    }
}
