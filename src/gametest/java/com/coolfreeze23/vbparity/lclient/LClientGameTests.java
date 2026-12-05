package com.coolfreeze23.vbparity.lclient;

import com.coolfreeze23.vbparity.lclient.lan.NativeLan;
import com.coolfreeze23.vbparity.lclient.mixin.ServerConnectionListenerAccessor;
import io.netty.channel.ChannelFuture;
import io.netty.channel.local.LocalServerChannel;
import java.io.IOException;
import java.net.ServerSocket;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.network.ServerConnectionListener;
import net.minecraft.util.HttpUtil;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Server-observable parts of the leftover client round: closing a LAN world again frees its port. */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class LClientGameTests {
    private static final String T = "misc_platform";

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    /** Null when a server socket can bind the port, else the bind error. */
    private static String bindProblem(int port) {
        try (ServerSocket socket = new ServerSocket(port)) {
            return socket.getLocalPort() == port ? null : "bound " + socket.getLocalPort();
        } catch (IOException e) {
            return e.toString();
        }
    }

    /**
     * Native ServerConnectionListener.stopTcpServerListener (used by the Multiplayer Options screen to close a LAN world):
     * the TCP listener of a published world is closed and dropped so its port can be bound again, while the in-memory
     * channel the host plays through stays open.
     */
    @GameTest(template = T)
    public static void lclient_lan_listener_stops(GameTestHelper helper) {
        ServerConnectionListener listener = helper.getLevel().getServer().getConnection();
        check(listener != null, "no connection listener");
        listener.startMemoryChannel();
        int port = HttpUtil.getAvailablePort();
        try {
            listener.startTcpServerListener(null, port);
        } catch (IOException e) {
            throw new GameTestAssertException("could not open a LAN listener on port " + port + ": " + e);
        }
        check(!HttpUtil.isPortAvailable(port), "the listener did not take port " + port);
        int closed = NativeLan.stopTcpServerListener(listener);
        check(closed >= 1, "no TCP listener was closed");
        boolean memoryOpen = false;
        for (ChannelFuture future : ((ServerConnectionListenerAccessor) listener).vbp$channels()) {
            check(future.channel() instanceof LocalServerChannel, "a TCP channel is still listed after closing the LAN world");
            memoryOpen |= future.channel().isOpen();
        }
        check(memoryOpen, "the in-memory channel was closed too");
        // the closed socket is released by the network thread; give it a few ticks
        helper.succeedWhen(() -> {
            String reason = bindProblem(port);
            check(reason == null, "port " + port + " is still taken after closing the LAN world: " + reason);
        });
    }
}
