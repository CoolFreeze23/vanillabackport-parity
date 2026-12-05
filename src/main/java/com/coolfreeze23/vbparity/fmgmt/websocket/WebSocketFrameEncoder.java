package com.coolfreeze23.vbparity.fmgmt.websocket;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import java.nio.charset.StandardCharsets;

/**
 * Writes outgoing text messages as single unmasked WebSocket text frames. Before the handshake has completed there is no
 * WebSocket to write to, so the write fails, as it does in the current game (its HTTP encoder rejects the frame).
 */
public class WebSocketFrameEncoder extends ChannelOutboundHandlerAdapter {
    private final WebSocketServerCodec codec;

    public WebSocketFrameEncoder(WebSocketServerCodec codec) {
        this.codec = codec;
    }

    @Override
    public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) throws Exception {
        if (msg instanceof WebSocketText text) {
            if (!this.codec.isUpgraded()) {
                promise.tryFailure(new UnsupportedOperationException("unsupported message type: WebSocketText (handshake not complete)"));
                return;
            }
            byte[] payload = text.text().getBytes(StandardCharsets.UTF_8);
            ctx.write(WebSocketServerCodec.frame(ctx.alloc(), WebSocketServerCodec.OPCODE_TEXT, payload), promise);
        } else {
            super.write(ctx, msg, promise);
        }
    }
}
