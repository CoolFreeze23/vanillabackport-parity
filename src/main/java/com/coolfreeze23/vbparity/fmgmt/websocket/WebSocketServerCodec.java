package com.coolfreeze23.vbparity.fmgmt.websocket;

import com.coolfreeze23.vbparity.fmgmt.security.AuthenticationHandler;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufAllocator;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.ByteToMessageDecoder;
import io.netty.handler.codec.CorruptedFrameException;
import io.netty.handler.codec.TooLongFrameException;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.jetbrains.annotations.Nullable;

/**
 * The HTTP upgrade and RFC 6455 framing of the management server. The current game builds this from Netty's
 * {@code HttpServerCodec}, {@code HttpObjectAggregator(65536)}, its {@code AuthenticationHandler},
 * {@code WebSocketServerProtocolHandler("/")} and {@code WebSocketFrameAggregator(65536)}; netty-codec-http is not on the
 * 1.21.1 server classpath, so this decoder reproduces their server-side behaviour on plain netty-codec:
 * <ul>
 * <li>every HTTP request is authenticated first (401 JSON reply and close on failure);</li>
 * <li>a request for any path other than {@code /} gets no reply; a non-GET request for {@code /} gets 403 and close;</li>
 * <li>Sec-WebSocket-Version 13, 8 and 7 are accepted, others get 426 with {@code sec-websocket-version: 13};</li>
 * <li>handshake errors get 400 with the Netty message as body, then close;</li>
 * <li>client frames must be masked, RSV bits clear, control frames final and at most 125 bytes; violations send a close
 * frame (1002, or 1009 for a frame over 65536 bytes) and close the connection;</li>
 * <li>text messages may be fragmented up to 65536 bytes in total, must be valid UTF-8, and come out as
 * {@link WebSocketText}; binary messages and pongs are dropped, pings are answered, close frames are echoed.</li>
 * </ul>
 */
public class WebSocketServerCodec extends ByteToMessageDecoder {
    public static final int OPCODE_CONT = 0x0;
    public static final int OPCODE_TEXT = 0x1;
    public static final int OPCODE_BINARY = 0x2;
    public static final int OPCODE_CLOSE = 0x8;
    public static final int OPCODE_PING = 0x9;
    public static final int OPCODE_PONG = 0xA;
    private static final int MAX_CONTENT_LENGTH = 65536;
    private static final int MAX_FRAME_PAYLOAD_LENGTH = 65536;
    private static final int MAX_HEADER_BYTES = 4096 + 8192;
    private static final int STATUS_PROTOCOL_ERROR = 1002;
    private static final int STATUS_MESSAGE_TOO_BIG = 1009;
    private static final String WEBSOCKET_GUID = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11";
    private final AuthenticationHandler authenticationHandler;
    private boolean upgraded;
    private boolean discarding;
    private int fragmentedFramesCount;
    private int messageOpcode;
    @Nullable
    private ByteArrayOutputStream message;
    private boolean messageTooLong;

    public WebSocketServerCodec(AuthenticationHandler authenticationHandler) {
        this.authenticationHandler = authenticationHandler;
    }

    public boolean isUpgraded() {
        return this.upgraded;
    }

    @Override
    protected void decode(ChannelHandlerContext ctx, ByteBuf in, java.util.List<Object> out) throws Exception {
        if (this.discarding) {
            in.skipBytes(in.readableBytes());
        } else if (!this.upgraded) {
            this.decodeHttp(ctx, in);
        } else {
            this.decodeFrame(ctx, in, out);
        }
    }

    // ---- HTTP ----

    private void decodeHttp(ChannelHandlerContext ctx, ByteBuf in) {
        int headerEnd = indexOfCrlfCrlf(in);
        if (headerEnd < 0) {
            if (in.readableBytes() > MAX_HEADER_BYTES) {
                this.closeNow(ctx, in);
            }
            return;
        }
        String head = in.toString(in.readerIndex(), headerEnd - in.readerIndex(), StandardCharsets.ISO_8859_1);
        String[] lines = head.split("\r\n");
        String[] requestLine = lines[0].trim().split("\\s+");
        if (requestLine.length != 3 || !requestLine[2].startsWith("HTTP/")) {
            this.closeNow(ctx, in);
            return;
        }
        Map<String, String> first = new HashMap<>();
        Map<String, String> joined = new HashMap<>();
        for (int i = 1; i < lines.length; i++) {
            int colon = lines[i].indexOf(':');
            if (colon <= 0) {
                continue;
            }
            String name = lines[i].substring(0, colon).trim().toLowerCase(Locale.ROOT);
            String value = lines[i].substring(colon + 1).trim();
            first.putIfAbsent(name, value);
            joined.merge(name, value, (a, b) -> a + "," + b);
        }
        long contentLength = 0;
        String contentLengthHeader = first.get("content-length");
        if (contentLengthHeader != null) {
            try {
                contentLength = Long.parseLong(contentLengthHeader);
            } catch (NumberFormatException e) {
                this.closeNow(ctx, in);
                return;
            }
        }
        if (contentLength > MAX_CONTENT_LENGTH) {
            in.skipBytes(in.readableBytes());
            this.respondAndClose(ctx, "HTTP/1.1 413 Request Entity Too Large\r\ncontent-length: 0\r\n\r\n", "");
            return;
        }
        int total = headerEnd + 4 - in.readerIndex() + (int) contentLength;
        if (in.readableBytes() < total) {
            return;
        }
        in.skipBytes(total);
        this.handleRequest(ctx, in, requestLine[0], requestLine[1], first, joined);
    }

    private void handleRequest(ChannelHandlerContext ctx, ByteBuf in, String method, String uri, Map<String, String> headers, Map<String, String> joined) {
        AuthenticationHandler.SecurityCheckResult result = this.authenticationHandler.performSecurityChecks(headers);
        if (!result.isAllowed()) {
            in.skipBytes(in.readableBytes());
            String body = AuthenticationHandler.unauthorizedBody(result.reason());
            byte[] content = body.getBytes(StandardCharsets.UTF_8);
            this.respondAndClose(
                ctx,
                "HTTP/1.1 401 Unauthorized\r\ncontent-type: application/json\r\ncontent-length: " + content.length + "\r\nconnection: close\r\n\r\n",
                body
            );
            return;
        }
        if (!"/".equals(uri)) {
            return;
        }
        if (!"GET".equals(method)) {
            in.skipBytes(in.readableBytes());
            this.respondAndClose(ctx, "HTTP/1.1 403 Forbidden\r\n\r\n", "");
            return;
        }
        String version = headers.get("sec-websocket-version");
        if (!"13".equals(version) && !"8".equals(version) && !"7".equals(version)) {
            ByteBuf response = ctx.alloc().buffer();
            response.writeCharSequence("HTTP/1.1 426 Upgrade Required\r\nsec-websocket-version: 13\r\ncontent-length: 0\r\n\r\n", StandardCharsets.ISO_8859_1);
            ctx.writeAndFlush(response);
            return;
        }
        String error = null;
        if (!containsToken(joined.get("upgrade"), "websocket")) {
            error = "not a WebSocket request: a |Upgrade| header must containing the value 'websocket'";
        } else if (!containsToken(joined.get("connection"), "upgrade")) {
            error = "not a WebSocket request: a |Connection| header must includes a token 'Upgrade'";
        } else if (headers.get("sec-websocket-key") == null) {
            error = "not a WebSocket request: missing key";
        }
        if (error != null) {
            in.skipBytes(in.readableBytes());
            this.respondAndClose(ctx, "HTTP/1.1 400 Bad Request\r\n\r\n", error);
            return;
        }
        String accept = acceptKey(headers.get("sec-websocket-key"));
        StringBuilder response = new StringBuilder("HTTP/1.1 101 Switching Protocols\r\nupgrade: websocket\r\nconnection: upgrade\r\nsec-websocket-accept: ")
            .append(accept)
            .append("\r\n");
        if (result.isTokenSentInSecWebsocketProtocol()) {
            response.append("sec-websocket-protocol: ").append(AuthenticationHandler.SUBPROTOCOL_VALUE).append("\r\n");
        }
        response.append("\r\n");
        ByteBuf buf = ctx.alloc().buffer();
        buf.writeCharSequence(response, StandardCharsets.ISO_8859_1);
        this.upgraded = true;
        ctx.writeAndFlush(buf);
    }

    private static boolean containsToken(@Nullable String header, String token) {
        if (header == null) {
            return false;
        }
        for (String part : header.split(",")) {
            if (part.trim().equalsIgnoreCase(token)) {
                return true;
            }
        }
        return false;
    }

    static String acceptKey(String key) {
        try {
            byte[] sha1 = MessageDigest.getInstance("SHA-1").digest((key + WEBSOCKET_GUID).getBytes(StandardCharsets.US_ASCII));
            return Base64.getEncoder().encodeToString(sha1);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static int indexOfCrlfCrlf(ByteBuf in) {
        int start = in.readerIndex();
        int end = in.writerIndex() - 3;
        for (int i = start; i < end; i++) {
            if (in.getByte(i) == '\r' && in.getByte(i + 1) == '\n' && in.getByte(i + 2) == '\r' && in.getByte(i + 3) == '\n') {
                return i;
            }
        }
        return -1;
    }

    private void respondAndClose(ChannelHandlerContext ctx, String head, String body) {
        this.discarding = true;
        ByteBuf buf = ctx.alloc().buffer();
        buf.writeCharSequence(head, StandardCharsets.ISO_8859_1);
        buf.writeBytes(body.getBytes(StandardCharsets.UTF_8));
        ctx.writeAndFlush(buf).addListener(ChannelFutureListener.CLOSE);
    }

    private void closeNow(ChannelHandlerContext ctx, ByteBuf in) {
        this.discarding = true;
        in.skipBytes(in.readableBytes());
        ctx.close();
    }

    // ---- WebSocket frames ----

    private void decodeFrame(ChannelHandlerContext ctx, ByteBuf in, java.util.List<Object> out) {
        if (in.readableBytes() < 2) {
            return;
        }
        int start = in.readerIndex();
        int b0 = in.getUnsignedByte(start);
        int b1 = in.getUnsignedByte(start + 1);
        boolean fin = (b0 & 0x80) != 0;
        int rsv = (b0 & 0x70) >> 4;
        int opcode = b0 & 0x0F;
        boolean masked = (b1 & 0x80) != 0;
        int len1 = b1 & 0x7F;
        if (rsv != 0) {
            this.protocolViolation(ctx, in, STATUS_PROTOCOL_ERROR, "RSV != 0 and no extension negotiated, RSV:" + rsv);
            return;
        }
        if (!masked) {
            this.protocolViolation(ctx, in, STATUS_PROTOCOL_ERROR, "received a frame that is not masked as expected");
            return;
        }
        if (opcode > 7) {
            if (!fin) {
                this.protocolViolation(ctx, in, STATUS_PROTOCOL_ERROR, "fragmented control frame");
                return;
            }
            if (len1 > 125) {
                this.protocolViolation(ctx, in, STATUS_PROTOCOL_ERROR, "control frame with payload length > 125 octets");
                return;
            }
            if (opcode != OPCODE_CLOSE && opcode != OPCODE_PING && opcode != OPCODE_PONG) {
                this.protocolViolation(ctx, in, STATUS_PROTOCOL_ERROR, "control frame using reserved opcode " + opcode);
                return;
            }
            if (opcode == OPCODE_CLOSE && len1 == 1) {
                this.protocolViolation(ctx, in, STATUS_PROTOCOL_ERROR, "received close control frame with payload len 1");
                return;
            }
        } else {
            if (opcode != OPCODE_CONT && opcode != OPCODE_TEXT && opcode != OPCODE_BINARY) {
                this.protocolViolation(ctx, in, STATUS_PROTOCOL_ERROR, "data frame using reserved opcode " + opcode);
                return;
            }
            if (this.fragmentedFramesCount == 0 && opcode == OPCODE_CONT) {
                this.protocolViolation(ctx, in, STATUS_PROTOCOL_ERROR, "received continuation data frame outside fragmented message");
                return;
            }
            if (this.fragmentedFramesCount != 0 && opcode != OPCODE_CONT) {
                this.protocolViolation(ctx, in, STATUS_PROTOCOL_ERROR, "received non-continuation data frame while inside fragmented message");
                return;
            }
        }
        int headerLength = 2;
        long payloadLength;
        if (len1 == 126) {
            if (in.readableBytes() < 4) {
                return;
            }
            payloadLength = in.getUnsignedShort(start + 2);
            headerLength = 4;
            if (payloadLength < 126) {
                this.protocolViolation(ctx, in, STATUS_PROTOCOL_ERROR, "invalid data frame length (not using minimal length encoding)");
                return;
            }
        } else if (len1 == 127) {
            if (in.readableBytes() < 10) {
                return;
            }
            payloadLength = in.getLong(start + 2);
            headerLength = 10;
            if (payloadLength < 65536) {
                this.protocolViolation(ctx, in, STATUS_PROTOCOL_ERROR, "invalid data frame length (not using minimal length encoding)");
                return;
            }
        } else {
            payloadLength = len1;
        }
        if (payloadLength > MAX_FRAME_PAYLOAD_LENGTH) {
            this.protocolViolation(ctx, in, STATUS_MESSAGE_TOO_BIG, "Max frame length of " + MAX_FRAME_PAYLOAD_LENGTH + " has been exceeded.");
            return;
        }
        int frameLength = headerLength + 4 + (int) payloadLength;
        if (in.readableBytes() < frameLength) {
            return;
        }
        byte[] mask = new byte[4];
        in.getBytes(start + headerLength, mask);
        byte[] payload = new byte[(int) payloadLength];
        in.getBytes(start + headerLength + 4, payload);
        in.skipBytes(frameLength);
        for (int i = 0; i < payload.length; i++) {
            payload[i] ^= mask[i & 3];
        }
        if (opcode <= 7) {
            if (fin) {
                this.fragmentedFramesCount = 0;
            } else {
                this.fragmentedFramesCount++;
            }
        }
        switch (opcode) {
            case OPCODE_PING -> {
                ctx.writeAndFlush(frame(ctx.alloc(), OPCODE_PONG, payload));
            }
            case OPCODE_PONG -> {
            }
            case OPCODE_CLOSE -> this.handleClose(ctx, in, payload);
            default -> this.handleData(ctx, in, out, opcode, fin, payload);
        }
    }

    private void handleClose(ChannelHandlerContext ctx, ByteBuf in, byte[] payload) {
        if (payload.length >= 2) {
            int statusCode = (short) (((payload[0] & 0xFF) << 8) | (payload[1] & 0xFF));
            if (!isValidStatusCode(statusCode)) {
                this.protocolViolation(ctx, in, STATUS_PROTOCOL_ERROR, "Invalid close frame getStatus code: " + statusCode);
                return;
            }
            if (payload.length > 2 && !isUtf8(payload, 2, payload.length - 2)) {
                this.protocolViolation(ctx, in, STATUS_PROTOCOL_ERROR, "bytes are not UTF-8");
                return;
            }
        }
        this.discarding = true;
        in.skipBytes(in.readableBytes());
        ctx.writeAndFlush(frame(ctx.alloc(), OPCODE_CLOSE, payload)).addListener(ChannelFutureListener.CLOSE);
    }

    private void handleData(ChannelHandlerContext ctx, ByteBuf in, java.util.List<Object> out, int opcode, boolean fin, byte[] payload) {
        if (opcode != OPCODE_CONT) {
            this.messageOpcode = opcode;
            this.messageTooLong = false;
            this.message = new ByteArrayOutputStream(payload.length);
        }
        if (this.message == null) {
            return;
        }
        if (!this.messageTooLong) {
            if (this.message.size() > MAX_CONTENT_LENGTH - payload.length) {
                this.messageTooLong = true;
                if (!fin) {
                    ctx.fireExceptionCaught(new TooLongFrameException("content length exceeded " + MAX_CONTENT_LENGTH + " bytes."));
                } else {
                    this.message = null;
                    ctx.fireExceptionCaught(new TooLongFrameException("content length exceeded " + MAX_CONTENT_LENGTH + " bytes."));
                    return;
                }
            } else {
                this.message.write(payload, 0, payload.length);
            }
        }
        if (!fin) {
            return;
        }
        ByteArrayOutputStream complete = this.message;
        this.message = null;
        if (this.messageTooLong || complete == null) {
            return;
        }
        if (this.messageOpcode == OPCODE_TEXT) {
            byte[] bytes = complete.toByteArray();
            if (!isUtf8(bytes, 0, bytes.length)) {
                this.discarding = true;
                in.skipBytes(in.readableBytes());
                ctx.writeAndFlush(io.netty.buffer.Unpooled.EMPTY_BUFFER).addListener(ChannelFutureListener.CLOSE);
                throw new CorruptedFrameException("bytes are not UTF-8");
            }
            out.add(new WebSocketText(new String(bytes, StandardCharsets.UTF_8)));
        }
    }

    private void protocolViolation(ChannelHandlerContext ctx, ByteBuf in, int status, String reason) {
        this.discarding = true;
        in.skipBytes(in.readableBytes());
        if (ctx.channel().isActive()) {
            byte[] reasonBytes = reason.getBytes(StandardCharsets.UTF_8);
            byte[] payload = new byte[2 + reasonBytes.length];
            payload[0] = (byte) (status >> 8);
            payload[1] = (byte) status;
            System.arraycopy(reasonBytes, 0, payload, 2, reasonBytes.length);
            ctx.writeAndFlush(frame(ctx.alloc(), OPCODE_CLOSE, payload)).addListener(ChannelFutureListener.CLOSE);
        }
        throw new CorruptedFrameException(reason);
    }

    private static boolean isValidStatusCode(int code) {
        return code < 0 || 1000 <= code && code <= 1003 || 1007 <= code && code <= 1014 || 3000 <= code;
    }

    private static boolean isUtf8(byte[] bytes, int offset, int length) {
        try {
            StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes, offset, length));
            return true;
        } catch (CharacterCodingException e) {
            return false;
        }
    }

    /** One final, unmasked server frame. */
    static ByteBuf frame(ByteBufAllocator alloc, int opcode, byte[] payload) {
        ByteBuf buf = alloc.buffer(payload.length + 10);
        buf.writeByte(0x80 | opcode);
        if (payload.length < 126) {
            buf.writeByte(payload.length);
        } else if (payload.length <= 0xFFFF) {
            buf.writeByte(126);
            buf.writeShort(payload.length);
        } else {
            buf.writeByte(127);
            buf.writeLong(payload.length);
        }
        buf.writeBytes(payload);
        return buf;
    }
}
