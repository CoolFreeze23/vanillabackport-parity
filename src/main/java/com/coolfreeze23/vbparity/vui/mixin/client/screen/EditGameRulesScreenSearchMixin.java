package com.coolfreeze23.vbparity.vui.mixin.client.screen;

import com.coolfreeze23.vbparity.vui.mixin.client.AbstractSelectionListAccessor;
import com.coolfreeze23.vbparity.vui.screen.NativeScreens;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.EditGameRulesScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.level.GameRules;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native 26.2 AbstractGameRulesScreen (world creation and the in-world editor): a 200x15 search box under the title
 * (header 12 + 9 + 15 px), focused first; typing keeps the rules whose id, name, category or description contains the
 * text (lower-case), with their category headers, and scrolls back to the top.
 */
@Mixin(EditGameRulesScreen.class)
public abstract class EditGameRulesScreenSearchMixin extends Screen {
    @Unique
    private static final Component VBP_TITLE = Component.translatable("editGamerule.title");
    @Unique
    private static final Component VBP_SEARCH_HINT = Component.translatable("gui.game_rule.search")
        .withStyle(Style.EMPTY.applyFormats(ChatFormatting.GRAY, ChatFormatting.ITALIC));

    @Shadow
    @Final
    HeaderAndFooterLayout layout;
    @Shadow
    @Final
    private Consumer<Optional<GameRules>> exitCallback;
    @Shadow
    @Final
    private GameRules gameRules;
    @Shadow
    @Nullable
    private EditGameRulesScreen.RuleList ruleList;
    @Shadow
    @Nullable
    private Button doneButton;

    @Unique
    @Nullable
    private EditBox vbp$searchBox;
    @Unique
    private final List<Object> vbp$allEntries = new ArrayList<>();

    protected EditGameRulesScreenSearchMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeInit(CallbackInfo ci) {
        if (!NativeScreens.on()) {
            return;
        }
        ci.cancel();
        this.layout.setHeaderHeight((int) (12.0 + 9.0 + 15.0));
        LinearLayout header = this.layout.addToHeader(LinearLayout.vertical().spacing(4));
        header.defaultCellSetting().alignHorizontallyCenter();
        header.addChild(new StringWidget(VBP_TITLE, this.font));
        this.vbp$searchBox = header.addChild(new EditBox(this.font, 200, 15, Component.empty()));
        this.vbp$searchBox.setHint(VBP_SEARCH_HINT);
        this.vbp$searchBox.setResponder(this::vbp$filter);
        this.ruleList = this.layout.addToContents(((EditGameRulesScreen) (Object) this).new RuleList(this.gameRules));
        this.vbp$allEntries.clear();
        this.vbp$allEntries.addAll(this.ruleList.children());
        LinearLayout footer = this.layout.addToFooter(LinearLayout.horizontal().spacing(8));
        this.doneButton = footer.addChild(Button.builder(CommonComponents.GUI_DONE, b -> this.exitCallback.accept(Optional.of(this.gameRules))).build());
        footer.addChild(Button.builder(CommonComponents.GUI_CANCEL, b -> this.onClose()).build());
        this.layout.visitWidgets(this::addRenderableWidget);
        this.repositionElements();
    }

    @Override
    protected void setInitialFocus() {
        if (NativeScreens.on() && this.vbp$searchBox != null) {
            this.setInitialFocus(this.vbp$searchBox);
        } else {
            super.setInitialFocus();
        }
    }

    /** Native RuleList.populateChildren(filter) on the entries the 1.21.1 list built. */
    @Unique
    @SuppressWarnings({"unchecked", "rawtypes"})
    private void vbp$filter(String filter) {
        if (this.ruleList == null) {
            return;
        }
        String lower = filter.toLowerCase(Locale.ROOT);
        List<Object> kept = new ArrayList<>();
        Object category = null;
        String categoryName = "";
        boolean categoryAdded = false;
        for (Object entry : this.vbp$allEntries) {
            if (entry instanceof EditGameRulesScreen.CategoryRuleEntry header) {
                category = header;
                categoryName = ((com.coolfreeze23.vbparity.vui.mixin.client.access.CategoryRuleEntryAccessor) header).vbp$label().getString();
                categoryAdded = false;
            } else if (entry instanceof EditGameRulesScreen.GameRuleEntry rule && vbp$matches(rule, categoryName, lower)) {
                if (!categoryAdded && category != null) {
                    kept.add(category);
                    categoryAdded = true;
                }
                kept.add(rule);
            }
        }
        ((AbstractSelectionListAccessor) this.ruleList).vbp$replaceEntries((List) kept);
        this.ruleList.setScrollAmount(0.0);
        this.repositionElements();
    }

    /** Native matchesFilter: id (first tooltip line), name, category or description (tooltip lines between). */
    @Unique
    private static boolean vbp$matches(EditGameRulesScreen.GameRuleEntry rule, String categoryName, String lower) {
        if (lower.isEmpty() || categoryName.toLowerCase(Locale.ROOT).contains(lower)) {
            return true;
        }
        List<FormattedCharSequence> tooltip = ((com.coolfreeze23.vbparity.vui.mixin.client.access.RuleEntryAccessor) rule).vbp$tooltip();
        StringBuilder name = new StringBuilder();
        for (FormattedCharSequence line : ((com.coolfreeze23.vbparity.vui.mixin.client.access.GameRuleEntryAccessor) rule).vbp$label()) {
            name.append(vbp$text(line));
        }
        if (name.toString().toLowerCase(Locale.ROOT).contains(lower)) {
            return true;
        }
        if (tooltip != null) {
            // [id, description lines..., default value]
            for (int i = 0; i < tooltip.size() - 1; i++) {
                if (vbp$text(tooltip.get(i)).toLowerCase(Locale.ROOT).contains(lower)) {
                    return true;
                }
            }
        }
        return false;
    }

    @Unique
    private static String vbp$text(FormattedCharSequence sequence) {
        StringBuilder out = new StringBuilder();
        sequence.accept((index, style, codePoint) -> {
            out.appendCodePoint(codePoint);
            return true;
        });
        return out.toString();
    }
}
