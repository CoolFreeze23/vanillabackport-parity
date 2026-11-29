package com.coolfreeze23.vbparity.systems.command.client;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.systems.command.dialog.Dialog;
import com.coolfreeze23.vbparity.systems.command.dialog.DialogClickBridge;
import com.coolfreeze23.vbparity.systems.command.dialog.DialogNetwork;
import com.coolfreeze23.vbparity.systems.text.NativeClickEvent;
import com.coolfreeze23.vbparity.systems.text.NativeClickHooks;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Client clicks on {@code show_dialog} / {@code custom} text events (native {@code Screen.defaultHandleGameClickEvent}). */
@EventBusSubscriber(modid = VBParity.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientDialogClicks {
    private ClientDialogClicks() {
    }

    @SubscribeEvent
    static void onClientSetup(FMLClientSetupEvent event) {
        NativeClickHooks.setClientClickHandler(ClientDialogClicks::click);
    }

    private static void click(NativeClickEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.getConnection() == null) {
            return;
        }
        switch (event.kind()) {
            case SHOW_DIALOG -> {
                if (event.dialog() instanceof CompoundTag inline) {
                    Dialog dialog = DialogNetwork.decode(inline, minecraft.getConnection().registryAccess())
                        .resultOrPartial(error -> VBParity.LOG.warn("Failed to show dialog: {}", error)).orElse(null);
                    if (dialog != null) {
                        ClientDialogs.show(dialog, minecraft.screen);
                    }
                } else if (event.dialog() != null && minecraft.getConnection().hasChannel(DialogClickBridge.OpenDialogRequest.TYPE)) {
                    PacketDistributor.sendToServer(new DialogClickBridge.OpenDialogRequest(event.dialog()));
                }
            }
            case CUSTOM -> {
                if (event.id() != null && minecraft.getConnection().hasChannel(DialogNetwork.CustomClickAction.TYPE)) {
                    PacketDistributor.sendToServer(new DialogNetwork.CustomClickAction(event.id(), event.payload()));
                }
            }
        }
    }
}
