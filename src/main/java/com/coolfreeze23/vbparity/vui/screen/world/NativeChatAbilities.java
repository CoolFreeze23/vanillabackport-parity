package com.coolfreeze23.vbparity.vui.screen.world;

import com.coolfreeze23.vbparity.vui.mixin.client.access.MinecraftChatAccessor;
import com.mojang.authlib.minecraft.UserApiService;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.ChatOptionsScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.CommonLinks;
import net.minecraft.world.entity.player.ChatVisiblity;

/**
 * Native 26.2 ChatAbilities / ChatRestriction as computed by Minecraft.computeChatAbilities: the chat visibility option
 * and, on a multiplayer server, the launcher's and the profile's chat flags restrict the four chat permissions.
 */
public record NativeChatAbilities(List<Restriction> restrictions, boolean sendMessages, boolean sendCommands,
                                  boolean receiveSystemMessages, boolean receivePlayerMessages) {
    public record Action(Component title, BiConsumer<Minecraft, Screen> runnable) {
        static final Action GO_TO_ACCOUNT = new Action(Component.translatable("chat_restriction.disabled_by_profile.action"),
            (minecraft, screen) -> ConfirmLinkScreen.confirmLinkNow(screen, CommonLinks.ACCOUNT_SETTINGS, true));
        static final Action GO_TO_CHAT_SETTINGS = new Action(Component.translatable("chat_restriction.chat_disabled_by_options.action"),
            (minecraft, screen) -> minecraft.setScreen(new ChatOptionsScreen(screen, minecraft.options)));
    }

    /** Native ChatRestriction: its text, its action, and which permissions it removes. */
    public enum Restriction {
        CHAT_AND_COMMANDS_DISABLED_BY_OPTIONS("chat_restriction.chat_and_commands_disabled_by_options", Action.GO_TO_CHAT_SETTINGS, true),
        CHAT_DISABLED_BY_OPTIONS("chat_restriction.chat_disabled_by_options", Action.GO_TO_CHAT_SETTINGS, false),
        DISABLED_BY_LAUNCHER("chat_restriction.disabled_by_launcher", null, false),
        DISABLED_BY_PROFILE("chat_restriction.disabled_by_profile", Action.GO_TO_ACCOUNT, false);

        private final String key;
        private final Action action;
        final boolean commandsToo;

        Restriction(String key, Action action, boolean commandsToo) {
            this.key = key;
            this.action = action;
            this.commandsToo = commandsToo;
        }

        public Component display() {
            return Component.translatable(this.key);
        }

        public Optional<Action> action() {
            return Optional.ofNullable(this.action);
        }
    }

    public boolean hasAnyRestrictions() {
        return !this.restrictions.isEmpty();
    }

    public static NativeChatAbilities compute(Minecraft minecraft) {
        List<Restriction> restrictions = new ArrayList<>();
        ChatVisiblity visibility = minecraft.options.chatVisibility().get();
        if (visibility == ChatVisiblity.HIDDEN) {
            restrictions.add(Restriction.CHAT_AND_COMMANDS_DISABLED_BY_OPTIONS);
        } else if (visibility == ChatVisiblity.SYSTEM) {
            restrictions.add(Restriction.CHAT_DISABLED_BY_OPTIONS);
        }
        MinecraftChatAccessor access = (MinecraftChatAccessor) minecraft;
        if (access.vbp$isMultiplayerServer()) {
            if (!access.vbp$allowsChat()) {
                restrictions.add(Restriction.DISABLED_BY_LAUNCHER);
            }
            if (!access.vbp$userProperties().flag(UserApiService.UserFlag.CHAT_ALLOWED)) {
                restrictions.add(Restriction.DISABLED_BY_PROFILE);
            }
        }
        boolean sendMessages = true;
        boolean sendCommands = true;
        boolean receiveSystem = true;
        boolean receivePlayer = true;
        for (Restriction restriction : restrictions) {
            // Native disablePlayerMessages / disableCommands.
            sendMessages = false;
            receivePlayer = false;
            if (restriction.commandsToo) {
                sendCommands = false;
                receiveSystem = false;
            }
        }
        return new NativeChatAbilities(List.copyOf(restrictions), sendMessages, sendCommands, receiveSystem, receivePlayer);
    }
}
