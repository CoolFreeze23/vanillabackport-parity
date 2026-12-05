package com.coolfreeze23.vbparity.fmgmt.websocket;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToMessageDecoder;
import java.util.List;

/** Parses each text message as JSON; a parse failure reaches the connection as a {@code DecoderException}. */
public class WebSocketToJsonCodec extends MessageToMessageDecoder<WebSocketText> {
    @Override
    protected void decode(ChannelHandlerContext ctx, WebSocketText msg, List<Object> out) {
        String message = msg.text();
        JsonElement parsedMessage = JsonParser.parseString(message);
        out.add(parsedMessage);
    }
}
