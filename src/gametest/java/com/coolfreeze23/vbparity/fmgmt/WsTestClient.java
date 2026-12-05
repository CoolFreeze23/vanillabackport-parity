package com.coolfreeze23.vbparity.fmgmt;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

/** A small RFC 6455 client for the management server tests (runs off the server thread). */
public final class WsTestClient implements AutoCloseable {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final Socket socket;
    private final InputStream in;
    private final OutputStream out;
    public final String responseHead;
    public final Map<String, String> responseHeaders = new LinkedHashMap<>();
    public final List<JsonObject> notifications = new ArrayList<>();
    private int nextId = 1;

    private WsTestClient(Socket socket, String responseHead) throws IOException {
        this.socket = socket;
        this.in = socket.getInputStream();
        this.out = socket.getOutputStream();
        this.responseHead = responseHead;
        String[] lines = responseHead.split("\r\n");
        for (int i = 1; i < lines.length; i++) {
            int colon = lines[i].indexOf(':');
            if (colon > 0) {
                this.responseHeaders.put(lines[i].substring(0, colon).trim().toLowerCase(Locale.ROOT), lines[i].substring(colon + 1).trim());
            }
        }
    }

    public static Socket socket(int port, boolean tls) throws Exception {
        Socket socket;
        if (tls) {
            SSLContext context = SSLContext.getInstance("TLS");
            context.init(null, new TrustManager[]{new TrustAll()}, RANDOM);
            SSLSocket ssl = (SSLSocket) context.getSocketFactory().createSocket();
            ssl.connect(new InetSocketAddress("localhost", port), 3000);
            ssl.startHandshake();
            socket = ssl;
        } else {
            socket = new Socket();
            socket.connect(new InetSocketAddress("localhost", port), 3000);
        }
        socket.setSoTimeout(5000);
        return socket;
    }

    /** Sends raw bytes and returns everything the server writes until it closes or stays quiet for {@code quietMs}. */
    public static String rawExchange(int port, String request, int quietMs) throws Exception {
        try (Socket socket = socket(port, false)) {
            socket.getOutputStream().write(request.getBytes(StandardCharsets.UTF_8));
            socket.getOutputStream().flush();
            return readUntilQuiet(socket, quietMs);
        }
    }

    public static String readUntilQuiet(Socket socket, int quietMs) throws IOException {
        socket.setSoTimeout(quietMs);
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] chunk = new byte[4096];
        boolean closed = false;
        try {
            while (true) {
                int n = socket.getInputStream().read(chunk);
                if (n < 0) {
                    closed = true;
                    break;
                }
                buffer.write(chunk, 0, n);
            }
        } catch (SocketTimeoutException e) {
            // still open
        } catch (IOException e) {
            closed = true;
        }
        return buffer.toString(StandardCharsets.ISO_8859_1) + (closed ? "<closed>" : "<open>");
    }

    public static String upgradeRequest(String path, Map<String, String> headers) {
        StringBuilder request = new StringBuilder("GET ").append(path).append(" HTTP/1.1\r\nHost: localhost\r\n");
        headers.forEach((k, v) -> request.append(k).append(": ").append(v).append("\r\n"));
        return request.append("\r\n").toString();
    }

    public static Map<String, String> wsHeaders(String key) {
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("Upgrade", "websocket");
        headers.put("Connection", "Upgrade");
        headers.put("Sec-WebSocket-Key", key);
        headers.put("Sec-WebSocket-Version", "13");
        return headers;
    }

    public static Map<String, String> bearer(String secret) {
        Map<String, String> headers = wsHeaders(newKey());
        headers.put("Authorization", "Bearer " + secret);
        return headers;
    }

    public static String newKey() {
        byte[] key = new byte[16];
        RANDOM.nextBytes(key);
        return Base64.getEncoder().encodeToString(key);
    }

    public static WsTestClient open(int port, boolean tls, Map<String, String> headers) throws Exception {
        Socket socket = socket(port, tls);
        socket.getOutputStream().write(upgradeRequest("/", headers).getBytes(StandardCharsets.UTF_8));
        socket.getOutputStream().flush();
        ByteArrayOutputStream head = new ByteArrayOutputStream();
        InputStream in = socket.getInputStream();
        while (true) {
            int b = in.read();
            if (b < 0) {
                throw new IOException("closed during handshake: " + head.toString(StandardCharsets.ISO_8859_1));
            }
            head.write(b);
            String sofar = head.toString(StandardCharsets.ISO_8859_1);
            if (sofar.endsWith("\r\n\r\n")) {
                break;
            }
        }
        String text = head.toString(StandardCharsets.ISO_8859_1);
        if (!text.startsWith("HTTP/1.1 101")) {
            socket.close();
            throw new IOException("handshake refused: " + text);
        }
        return new WsTestClient(socket, text);
    }

    public static WsTestClient open(int port, String secret) throws Exception {
        return open(port, false, bearer(secret));
    }

    // ---- frames ----

    public void sendFrame(int firstByte, byte[] payload, boolean mask) throws IOException {
        ByteArrayOutputStream frame = new ByteArrayOutputStream();
        frame.write(firstByte);
        int maskBit = mask ? 0x80 : 0;
        if (payload.length < 126) {
            frame.write(maskBit | payload.length);
        } else if (payload.length <= 0xFFFF) {
            frame.write(maskBit | 126);
            frame.write(payload.length >> 8);
            frame.write(payload.length);
        } else {
            frame.write(maskBit | 127);
            long len = payload.length;
            for (int i = 7; i >= 0; i--) {
                frame.write((int) (len >> (8 * i)));
            }
        }
        byte[] key = new byte[4];
        if (mask) {
            RANDOM.nextBytes(key);
            frame.write(key, 0, 4);
        }
        for (int i = 0; i < payload.length; i++) {
            frame.write(mask ? payload[i] ^ key[i & 3] : payload[i]);
        }
        this.out.write(frame.toByteArray());
        this.out.flush();
    }

    public void sendText(String text) throws IOException {
        this.sendFrame(0x81, text.getBytes(StandardCharsets.UTF_8), true);
    }

    public record Frame(int opcode, byte[] payload) {
        public String text() {
            return new String(this.payload, StandardCharsets.UTF_8);
        }

        public int closeCode() {
            return this.payload.length >= 2 ? ((this.payload[0] & 0xFF) << 8) | (this.payload[1] & 0xFF) : -1;
        }

        public String closeReason() {
            return this.payload.length > 2 ? new String(this.payload, 2, this.payload.length - 2, StandardCharsets.UTF_8) : "";
        }
    }

    /** Next frame, or null when the server closed the connection. */
    public Frame readFrame(int timeoutMs) throws IOException {
        this.socket.setSoTimeout(timeoutMs);
        int b0 = this.in.read();
        if (b0 < 0) {
            return null;
        }
        int b1 = this.readByte();
        if ((b1 & 0x80) != 0) {
            throw new IOException("server frame is masked");
        }
        if ((b0 & 0x80) == 0) {
            throw new IOException("server frame is not final");
        }
        long len = b1 & 0x7F;
        if (len == 126) {
            len = (this.readByte() << 8) | this.readByte();
        } else if (len == 127) {
            len = 0;
            for (int i = 0; i < 8; i++) {
                len = (len << 8) | this.readByte();
            }
        }
        byte[] payload = this.in.readNBytes((int) len);
        if (payload.length != len) {
            throw new IOException("truncated frame");
        }
        return new Frame(b0 & 0x0F, payload);
    }

    private int readByte() throws IOException {
        int b = this.in.read();
        if (b < 0) {
            throw new IOException("closed mid-frame");
        }
        return b;
    }

    /** Next JSON text message; notifications are kept in {@link #notifications} when {@code keepNotifications}. */
    public JsonElement readJson(int timeoutMs) throws IOException {
        Frame frame = this.readFrame(timeoutMs);
        if (frame == null) {
            throw new IOException("connection closed");
        }
        if (frame.opcode() != 1) {
            throw new IOException("expected a text frame, got opcode " + frame.opcode());
        }
        return JsonParser.parseString(frame.text());
    }

    public JsonObject call(String method, JsonElement params) throws IOException {
        int id = this.nextId++;
        JsonObject request = new JsonObject();
        request.addProperty("jsonrpc", "2.0");
        request.addProperty("id", id);
        request.addProperty("method", method);
        if (params != null) {
            request.add("params", params);
        }
        this.sendText(request.toString());
        return this.awaitResponse(id);
    }

    public JsonObject call(String method) throws IOException {
        return this.call(method, null);
    }

    public JsonObject awaitResponse(int id) throws IOException {
        long deadline = System.currentTimeMillis() + 15000;
        while (System.currentTimeMillis() < deadline) {
            JsonElement message = this.readJson(15000);
            if (message.isJsonObject() && message.getAsJsonObject().has("method") && !message.getAsJsonObject().has("id")) {
                this.notifications.add(message.getAsJsonObject());
                continue;
            }
            if (message.isJsonObject() && message.getAsJsonObject().has("id") && !message.getAsJsonObject().get("id").isJsonNull()
                && message.getAsJsonObject().get("id").getAsInt() == id) {
                return message.getAsJsonObject();
            }
            throw new IOException("unexpected message while waiting for response " + id + ": " + message);
        }
        throw new IOException("no response " + id);
    }

    /** Waits for a notification with this method (already received ones count); removes and returns it. */
    public JsonObject awaitNotification(String method, int timeoutMs) throws IOException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (true) {
            for (JsonObject n : this.notifications) {
                if (method.equals(n.get("method").getAsString())) {
                    this.notifications.remove(n);
                    return n;
                }
            }
            long left = deadline - System.currentTimeMillis();
            if (left <= 0) {
                throw new IOException("no notification " + method + "; got " + this.notifications);
            }
            try {
                JsonElement message = this.readJson((int) Math.max(1, left));
                if (message.isJsonObject() && message.getAsJsonObject().has("method")) {
                    this.notifications.add(message.getAsJsonObject());
                } else {
                    throw new IOException("unexpected message while waiting for " + method + ": " + message);
                }
            } catch (SocketTimeoutException e) {
                throw new IOException("no notification " + method + "; got " + this.notifications);
            }
        }
    }

    /** Reads for {@code ms} and returns the notifications with this method that arrived (already received ones count). */
    public int countNotifications(String method, int ms) throws IOException {
        long deadline = System.currentTimeMillis() + ms;
        while (System.currentTimeMillis() < deadline) {
            try {
                JsonElement message = this.readJson((int) Math.max(1, deadline - System.currentTimeMillis()));
                if (message.isJsonObject()) {
                    this.notifications.add(message.getAsJsonObject());
                }
            } catch (SocketTimeoutException e) {
                break;
            }
        }
        int count = 0;
        for (JsonObject n : new ArrayList<>(this.notifications)) {
            if (method.equals(n.get("method").getAsString())) {
                count++;
                this.notifications.remove(n);
            }
        }
        return count;
    }

    public static JsonArray array(JsonElement... elements) {
        JsonArray array = new JsonArray();
        for (JsonElement e : elements) {
            array.add(e);
        }
        return array;
    }

    public Socket socket() {
        return this.socket;
    }

    @Override
    public void close() {
        try {
            this.socket.close();
        } catch (IOException ignored) {
        }
    }

    private static final class TrustAll implements X509TrustManager {
        @Override
        public void checkClientTrusted(X509Certificate[] chain, String authType) {
        }

        @Override
        public void checkServerTrusted(X509Certificate[] chain, String authType) {
        }

        @Override
        public X509Certificate[] getAcceptedIssuers() {
            return new X509Certificate[0];
        }
    }
}
