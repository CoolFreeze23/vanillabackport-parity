package com.coolfreeze23.vbparity.fmgmt;

import com.coolfreeze23.vbparity.fmgmt.internalapi.MinecraftApi;
import com.coolfreeze23.vbparity.fmgmt.notifications.NotificationManager;
import com.coolfreeze23.vbparity.fmgmt.security.AuthenticationHandler;
import com.coolfreeze23.vbparity.fmgmt.websocket.JsonToWebSocketEncoder;
import com.coolfreeze23.vbparity.fmgmt.websocket.WebSocketFrameEncoder;
import com.coolfreeze23.vbparity.fmgmt.websocket.WebSocketServerCodec;
import com.coolfreeze23.vbparity.fmgmt.websocket.WebSocketToJsonCodec;
import com.google.common.collect.Sets;
import com.google.common.net.HostAndPort;
import com.google.common.util.concurrent.ThreadFactoryBuilder;
import com.mojang.logging.LogUtils;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelException;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.logging.LogLevel;
import io.netty.handler.logging.LoggingHandler;
import io.netty.handler.ssl.SslContext;
import java.net.InetSocketAddress;
import java.util.Set;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/** The management server's listening socket and its connections (the current game's {@code ManagementServer}). */
public class ManagementServer {
    private static final Logger LOGGER = LogUtils.getLogger();
    private final HostAndPort hostAndPort;
    private final AuthenticationHandler authenticationHandler;
    @Nullable
    private Channel serverChannel;
    private final EventLoopGroup eventLoopGroup;
    @Nullable
    private ScheduledFuture<?> heartbeat;
    private final Set<Connection> connections = Sets.newIdentityHashSet();

    public ManagementServer(HostAndPort hostAndPort, AuthenticationHandler authenticationHandler) {
        this.hostAndPort = hostAndPort;
        this.authenticationHandler = authenticationHandler;
        this.eventLoopGroup = new NioEventLoopGroup(0, new ThreadFactoryBuilder().setNameFormat("Management server IO #%d").setDaemon(true).build());
    }

    public boolean scheduleHeartbeat(NotificationManager notificationManager, long period) {
        if (this.heartbeat != null && !this.heartbeat.cancel(true)) {
            LOGGER.warn("The existing heartbeat was not canceled and the new heartbeat of {} seconds has not been applied.", period);
            return false;
        }
        if (period > 0L) {
            this.heartbeat = this.eventLoopGroup.scheduleAtFixedRate(notificationManager::statusHeartbeat, period, period, TimeUnit.SECONDS);
        }
        return true;
    }

    public void onConnected(Connection connection) {
        synchronized (this.connections) {
            this.connections.add(connection);
        }
    }

    public void onDisconnected(Connection connection) {
        synchronized (this.connections) {
            this.connections.remove(connection);
        }
    }

    public void startWithoutTls(MinecraftApi minecraftApi) {
        this.start(minecraftApi, null);
    }

    public void startWithTls(MinecraftApi minecraftApi, SslContext sslContext) {
        this.start(minecraftApi, sslContext);
    }

    private void start(MinecraftApi minecraftApi, @Nullable SslContext sslContext) {
        JsonRpcLogger jsonrpcLogger = new JsonRpcLogger();
        ChannelFuture channel = new ServerBootstrap()
            .handler(new LoggingHandler(LogLevel.DEBUG))
            .channel(NioServerSocketChannel.class)
            .childHandler(new ChannelInitializer<Channel>() {
                @Override
                protected void initChannel(Channel channel) {
                    try {
                        channel.config().setOption(ChannelOption.TCP_NODELAY, true);
                    } catch (ChannelException ignored) {
                    }
                    ChannelPipeline pipeline = channel.pipeline();
                    if (sslContext != null) {
                        pipeline.addLast(sslContext.newHandler(channel.alloc()));
                    }
                    WebSocketServerCodec codec = new WebSocketServerCodec(ManagementServer.this.authenticationHandler);
                    pipeline.addLast(codec)
                        .addLast(new WebSocketFrameEncoder(codec))
                        .addLast(new WebSocketToJsonCodec())
                        .addLast(new JsonToWebSocketEncoder())
                        .addLast(new Connection(channel, ManagementServer.this, minecraftApi, jsonrpcLogger));
                }
            })
            .group(this.eventLoopGroup)
            .localAddress(this.hostAndPort.getHost(), this.hostAndPort.getPort())
            .bind();
        this.serverChannel = channel.channel();
        channel.syncUninterruptibly();
        LOGGER.info("Json-RPC Management connection listening on {}:{}", this.hostAndPort.getHost(), this.getPort());
    }

    public void stop(boolean closeNioEventLoopGroup) throws InterruptedException {
        if (this.serverChannel != null) {
            this.serverChannel.close().sync();
            this.serverChannel = null;
        }
        this.connections.clear();
        if (closeNioEventLoopGroup) {
            this.eventLoopGroup.shutdownGracefully().sync();
        }
    }

    public void tick() {
        this.forEachConnection(Connection::tick);
    }

    public int getPort() {
        return this.serverChannel != null ? ((InetSocketAddress) this.serverChannel.localAddress()).getPort() : this.hostAndPort.getPort();
    }

    void forEachConnection(Consumer<Connection> action) {
        synchronized (this.connections) {
            this.connections.forEach(action);
        }
    }
}
