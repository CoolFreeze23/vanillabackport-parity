package com.coolfreeze23.vbparity.vui.screen.world;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.FocusableTextWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LayoutSettings;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.layouts.SpacerElement;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.Style;

/**
 * Native 26.2 RestrictionsScreen (World Options → Restrictions...): each active chat restriction in bold red with its
 * action button, then the four chat permissions as allowed (green) or denied (red).
 */
public class RestrictionsScreen extends Screen {
    private static final Component TITLE = Component.translatable("restrictions_screen.title");
    private final Screen previousScreen;
    private final NativeChatAbilities chatAbilities;
    private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);

    public RestrictionsScreen(Screen previousScreen, NativeChatAbilities chatAbilities) {
        super(TITLE);
        this.previousScreen = previousScreen;
        this.chatAbilities = chatAbilities;
    }

    @Override
    protected void init() {
        this.layout.addToHeader(new StringWidget(TITLE, this.font), LayoutSettings::alignHorizontallyCenter);
        LinearLayout body = LinearLayout.vertical();
        body.defaultCellSetting().alignHorizontallyCenter();
        for (NativeChatAbilities.Restriction restriction : this.chatAbilities.restrictions()) {
            FocusableTextWidget text = new FocusableTextWidget(250,
                ComponentUtils.mergeStyles(restriction.display().copy(), Style.EMPTY.withBold(true).withColor(ChatFormatting.RED)), this.font, false, 4);
            body.addChild(text);
            restriction.action().ifPresent(action -> body.addChild(
                Button.builder(action.title(), b -> action.runnable().accept(this.minecraft, this.previousScreen)).width(200).build()));
        }
        if (this.chatAbilities.hasAnyRestrictions()) {
            body.addChild(new SpacerElement(10, 10));
        }
        List<Component> permissions = new ArrayList<>();
        permissions.add(status(this.chatAbilities.sendMessages(), "send_messages"));
        permissions.add(status(this.chatAbilities.sendCommands(), "send_commands"));
        permissions.add(status(this.chatAbilities.receiveSystemMessages(), "receive_system_messages"));
        permissions.add(status(this.chatAbilities.receivePlayerMessages(), "receive_player_messages"));
        body.addChild(new FocusableTextWidget(250, CommonComponents.joinLines(permissions), this.font, false, 4));
        this.layout.addToContents(body);
        LinearLayout footer = this.layout.addToFooter(LinearLayout.horizontal().spacing(8));
        footer.addChild(Button.builder(CommonComponents.GUI_DONE, b -> this.onClose()).width(200).build());
        this.layout.visitWidgets(this::addRenderableWidget);
        this.repositionElements();
    }

    private static Component status(boolean allowed, String id) {
        String prefix = "restrictions_screen.permission." + id;
        return allowed
            ? Component.translatable(prefix + ".allowed").withStyle(ChatFormatting.GREEN)
            : Component.translatable(prefix + ".denied").withStyle(ChatFormatting.RED);
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(this.previousScreen);
    }

    @Override
    protected void repositionElements() {
        this.layout.arrangeElements();
    }
}
