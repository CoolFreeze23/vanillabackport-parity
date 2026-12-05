package com.coolfreeze23.vbparity.fnet.client;

import com.coolfreeze23.vbparity.fnet.CodeOfConduct;
import java.lang.ref.WeakReference;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.Nullable;

/** FIN-CLIENTUI-12: native {@code ClientConfigurationPacketListenerImpl.handleCodeOfConduct}. */
public final class ClientCodeOfConduct {
    private static final Component DISCONNECTED_MESSAGE = Component.translatable("multiplayer.disconnect.code_of_conduct");
    /** Native {@code seenCodeOfConduct}: the connection that already got one. */
    private static WeakReference<Connection> seenOn = new WeakReference<>(null);

    private ClientCodeOfConduct() {
    }

    /** Implemented by {@code ServerData}. */
    public interface Accepted {
        int vbp$acceptedCodeOfConduct();

        void vbp$setAcceptedCodeOfConduct(int hash);
    }

    public static boolean hasAccepted(@Nullable ServerData serverData, String text) {
        return serverData instanceof Accepted accepted && accepted.vbp$acceptedCodeOfConduct() == text.hashCode();
    }

    public static void accept(ServerData serverData, String text) {
        ((Accepted) serverData).vbp$setAcceptedCodeOfConduct(text.hashCode());
    }

    public static void clear(ServerData serverData) {
        ((Accepted) serverData).vbp$setAcceptedCodeOfConduct(0);
    }

    public static void receive(String text, IPayloadContext context) {
        Connection connection = context.connection();
        if (seenOn.get() == connection) {
            context.disconnect(Component.literal("Server sent duplicate Code of Conduct"));
            return;
        }
        seenOn = new WeakReference<>(connection);
        if (!CodeOfConduct.on()) {
            // the player turned the switch off: keep 1.21.1, which has no Code of Conduct; the server needs an answer
            context.reply(CodeOfConduct.Accept.INSTANCE);
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ServerData serverData = minecraft.getCurrentServer();
        if (hasAccepted(serverData, text)) {
            context.reply(CodeOfConduct.Accept.INSTANCE);
            return;
        }
        Screen lastScreen = minecraft.screen;
        minecraft.setScreen(new CodeOfConductScreen(serverData, lastScreen, text, accepted -> {
            if (accepted) {
                connection.send(new net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket(CodeOfConduct.Accept.INSTANCE));
                minecraft.setScreen(lastScreen);
            } else {
                connection.disconnect(DISCONNECTED_MESSAGE);
            }
        }));
    }
}
