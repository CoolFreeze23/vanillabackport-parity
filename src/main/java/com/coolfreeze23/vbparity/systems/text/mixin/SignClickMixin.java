package com.coolfreeze23.vbparity.systems.text.mixin;

import com.coolfreeze23.vbparity.systems.text.NativeClickEvent;
import com.coolfreeze23.vbparity.systems.text.NativeClickHooks;
import com.coolfreeze23.vbparity.systems.text.TextSwitches;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * SYS-28. Native {@code SignBlockEntity.executeClickCommandsIfPresent}: besides run_command, a show_dialog line opens its
 * dialog and a custom line goes to the server's custom-click handler; each counts as an executed click, in line order.
 * Signs without those actions keep the 1.21.1 path.
 */
@Mixin(SignBlockEntity.class)
public abstract class SignClickMixin {
    @Shadow
    public abstract SignText getText(boolean isFrontText);

    @Shadow
    private static CommandSourceStack createCommandSourceStack(Player player, Level level, BlockPos pos) {
        throw new AssertionError();
    }

    @Inject(method = "executeClickCommandsIfPresent", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeClicks(Player player, Level level, BlockPos pos, boolean frontText, CallbackInfoReturnable<Boolean> cir) {
        if (!TextSwitches.text()) {
            return;
        }
        Component[] messages = this.getText(frontText).getMessages(player.isTextFilteringEnabled());
        boolean anyNative = false;
        for (Component message : messages) {
            anyNative |= message.getStyle().getClickEvent() instanceof NativeClickEvent;
        }
        if (!anyNative) {
            return;
        }
        boolean executed = false;
        for (Component message : messages) {
            ClickEvent event = message.getStyle().getClickEvent();
            if (event instanceof NativeClickEvent n) {
                if (n.kind() == NativeClickEvent.Kind.SHOW_DIALOG) {
                    if (player instanceof ServerPlayer serverPlayer) {
                        NativeClickHooks.openDialog(serverPlayer, n.dialog());
                    }
                } else {
                    NativeClickHooks.customClick(level.getServer(), n.id(), n.payload());
                }
                executed = true;
            } else if (event != null && event.getAction() == ClickEvent.Action.RUN_COMMAND) {
                level.getServer().getCommands().performPrefixedCommand(createCommandSourceStack(player, level, pos), event.getValue());
                executed = true;
            }
        }
        cir.setReturnValue(executed);
    }
}
