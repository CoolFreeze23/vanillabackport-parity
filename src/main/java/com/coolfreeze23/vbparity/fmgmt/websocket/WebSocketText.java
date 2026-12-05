package com.coolfreeze23.vbparity.fmgmt.websocket;

/** A complete WebSocket text message (the role Netty's {@code TextWebSocketFrame} plays in the current game). */
public record WebSocketText(String text) {
}
