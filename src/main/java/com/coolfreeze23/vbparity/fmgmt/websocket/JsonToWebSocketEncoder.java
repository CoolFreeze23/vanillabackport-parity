package com.coolfreeze23.vbparity.fmgmt.websocket;

import com.google.gson.JsonElement;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToMessageEncoder;
import java.util.List;

/** Sends each JSON value as one WebSocket text message. */
public class JsonToWebSocketEncoder extends MessageToMessageEncoder<JsonElement> {
    @Override
    protected void encode(ChannelHandlerContext ctx, JsonElement msg, List<Object> out) {
        out.add(new WebSocketText(msg.toString()));
    }
}
