package com.coolfreeze23.vbparity.lclient.lan;

import com.coolfreeze23.vbparity.lclient.mixin.ServerConnectionListenerAccessor;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vclient.Switch;
import io.netty.channel.ChannelFuture;
import io.netty.channel.local.LocalServerChannel;
import java.util.Iterator;
import java.util.List;
import net.minecraft.server.network.ServerConnectionListener;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

/**
 * Native 26.2 LAN publishing helpers (switch {@code native_multiplayer_options}). 1.21.1 can only open a world to LAN;
 * native can also close it again ({@code IntegratedServer.unpublishServer}), which needs
 * {@code ServerConnectionListener.stopTcpServerListener}: every listening channel except the in-memory one the host
 * player uses is closed and dropped from the list, so the port is free again and a later publish can bind it anew.
 */
public final class NativeLan {
    private static final Logger LOGGER = LogUtils.getLogger();

    private NativeLan() {
    }

    public static boolean on() {
        return Switch.on(ParityConfig.NATIVE_MULTIPLAYER_OPTIONS);
    }

    /** Native ServerConnectionListener.stopTcpServerListener. Returns how many channels were closed. */
    public static int stopTcpServerListener(ServerConnectionListener listener) {
        List<ChannelFuture> channels = ((ServerConnectionListenerAccessor) listener).vbp$channels();
        int closed = 0;
        synchronized (channels) {
            Iterator<ChannelFuture> iterator = channels.iterator();
            while (iterator.hasNext()) {
                ChannelFuture future = iterator.next();
                if (!(future.channel() instanceof LocalServerChannel)) {
                    try {
                        future.channel().close().sync();
                    } catch (InterruptedException e) {
                        LOGGER.error("Interrupted whilst closing TCP listener");
                    }
                    iterator.remove();
                    closed++;
                }
            }
        }
        return closed;
    }
}
