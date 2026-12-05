package com.coolfreeze23.vbparity.fmgmt;

import static com.coolfreeze23.vbparity.fmgmt.FmgmtTestSupport.ORIGIN;
import static com.coolfreeze23.vbparity.fmgmt.FmgmtTestSupport.SECRET;
import static com.coolfreeze23.vbparity.fmgmt.FmgmtTestSupport.async;
import static com.coolfreeze23.vbparity.fmgmt.FmgmtTestSupport.check;
import static com.coolfreeze23.vbparity.fmgmt.FmgmtTestSupport.error;
import static com.coolfreeze23.vbparity.fmgmt.FmgmtTestSupport.expect;
import static com.coolfreeze23.vbparity.fmgmt.FmgmtTestSupport.notificationParam;
import static com.coolfreeze23.vbparity.fmgmt.FmgmtTestSupport.params;
import static com.coolfreeze23.vbparity.fmgmt.FmgmtTestSupport.result;
import static com.coolfreeze23.vbparity.fmgmt.FmgmtTestSupport.stopQuietly;

import com.coolfreeze23.vbparity.fmgmt.mixin.SettingsInvoker;
import com.coolfreeze23.vbparity.fmgmt.notifications.NotificationManager;
import com.coolfreeze23.vbparity.fmgmt.security.SecurityConfig;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.TimeUnit;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.dedicated.DedicatedServerProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * FIN-SERVER-21: properties, start-up checks, HTTP upgrade, authentication, WebSocket framing, JSON-RPC errors, discovery
 * and TLS of the current game's management server. Each test has its own batch so connections and notifications of one
 * test never meet another's.
 */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class FmgmtProtocolGameTests {
    private static final String T = "mayhem_small";
    private static final int TIMEOUT = 600;

    @GameTest(template = T, batch = "fmgmt_properties")
    public static void fmgmt_properties_native_keys_and_defaults(GameTestHelper helper) {
        DedicatedServerProperties defaults = new DedicatedServerProperties(new Properties());
        ManagementProperties m = (ManagementProperties) defaults;
        check(!m.vbp$managementServerEnabled(), "management-server-enabled defaults to false");
        check("localhost".equals(m.vbp$managementServerHost()), "management-server-host defaults to localhost");
        check(m.vbp$managementServerPort() == 0, "management-server-port defaults to 0");
        check(SecurityConfig.isValid(m.vbp$managementServerSecret()), "a 40-character secret is generated: " + m.vbp$managementServerSecret());
        check(m.vbp$managementServerTlsEnabled(), "management-server-tls-enabled defaults to true");
        check(m.vbp$managementServerTlsKeystore().isEmpty() && m.vbp$managementServerTlsKeystorePassword().isEmpty(), "keystore and password default to empty");
        check(m.vbp$managementServerAllowedOrigins().isEmpty(), "allowed origins default to empty");
        check(m.vbp$statusHeartbeatInterval() == 0, "status-heartbeat-interval defaults to 0");
        Properties written = ((SettingsInvoker) defaults).vbp$cloneProperties();
        for (String key : List.of(
            "management-server-enabled", "management-server-host", "management-server-port", "management-server-secret",
            "management-server-tls-enabled", "management-server-tls-keystore", "management-server-tls-keystore-password",
            "management-server-allowed-origins", "status-heartbeat-interval"
        )) {
            check(written.containsKey(key), "server.properties gets " + key);
        }
        check(m.vbp$managementServerSecret().equals(written.getProperty("management-server-secret")), "the generated secret is saved");
        Properties custom = new Properties();
        custom.setProperty("management-server-enabled", "true");
        custom.setProperty("management-server-host", "0.0.0.0");
        custom.setProperty("management-server-port", "25585");
        custom.setProperty("management-server-secret", SECRET);
        custom.setProperty("management-server-tls-enabled", "false");
        custom.setProperty("management-server-tls-keystore", "ks.p12");
        custom.setProperty("management-server-tls-keystore-password", "pw");
        custom.setProperty("management-server-allowed-origins", "http://a,http://b");
        custom.setProperty("status-heartbeat-interval", "7");
        ManagementProperties c = (ManagementProperties) new DedicatedServerProperties(custom);
        check(c.vbp$managementServerEnabled() && "0.0.0.0".equals(c.vbp$managementServerHost()) && c.vbp$managementServerPort() == 25585, "custom host/port read");
        check(SECRET.equals(c.vbp$managementServerSecret()) && !c.vbp$managementServerTlsEnabled(), "custom secret/tls read");
        check("ks.p12".equals(c.vbp$managementServerTlsKeystore()) && "pw".equals(c.vbp$managementServerTlsKeystorePassword()), "custom keystore read");
        check("http://a,http://b".equals(c.vbp$managementServerAllowedOrigins()) && c.vbp$statusHeartbeatInterval() == 7, "custom origins/heartbeat read");
        helper.succeed();
    }

    @GameTest(template = T, batch = "fmgmt_create")
    public static void fmgmt_create_checks(GameTestHelper helper) {
        FmgmtTestSupport.TestProps disabled = new FmgmtTestSupport.TestProps();
        disabled.enabled = false;
        check(JsonRpc.create(disabled, new NotificationManager()) == null, "disabled: no management server");
        FmgmtTestSupport.TestProps badSecret = new FmgmtTestSupport.TestProps();
        badSecret.secret = "short";
        String message = null;
        try {
            ManagementServer created = JsonRpc.create(badSecret, new NotificationManager());
            if (created != null) {
                stopQuietly(created);
            }
        } catch (IllegalStateException e) {
            message = e.getMessage();
        }
        check("Invalid management server secret, must be 40 alphanumeric characters".equals(message), "invalid secret refused: " + message);
        FmgmtTestSupport.TestProps noKeystore = new FmgmtTestSupport.TestProps();
        noKeystore.tls = true;
        message = null;
        String cause = null;
        try {
            ManagementServer created = JsonRpc.create(noKeystore, new NotificationManager());
            if (created != null) {
                stopQuietly(created);
            }
        } catch (IllegalStateException e) {
            message = e.getMessage();
            cause = e.getCause() == null ? null : e.getCause().getMessage();
        }
        check("Failed to configure TLS for the server management protocol".equals(message), "TLS without keystore refused: " + message);
        check("TLS is enabled but keystore is not configured".equals(cause), "TLS cause: " + cause);
        helper.succeed();
    }

    @GameTest(template = T, batch = "fmgmt_auth", timeoutTicks = TIMEOUT)
    public static void fmgmt_authentication(GameTestHelper helper) {
        async(helper, (port, server) -> {
            String missing = WsTestClient.rawExchange(port, WsTestClient.upgradeRequest("/", WsTestClient.wsHeaders(WsTestClient.newKey())), 3000);
            expect(missing.startsWith("HTTP/1.1 401 Unauthorized"), "no key: " + missing);
            expect(missing.contains("{\"error\":\"Unauthorized\",\"message\":\"Missing API key\"}") && missing.endsWith("<closed>"), "no key body/close: " + missing);
            expect(missing.toLowerCase().contains("content-type: application/json"), "401 content type: " + missing);
            String wrong = WsTestClient.rawExchange(port, WsTestClient.upgradeRequest("/", WsTestClient.bearer("x" + SECRET.substring(1))), 3000);
            expect(wrong.startsWith("HTTP/1.1 401") && wrong.contains("\"message\":\"Invalid API key\""), "wrong bearer: " + wrong);
            Map<String, String> noOrigin = WsTestClient.wsHeaders(WsTestClient.newKey());
            noOrigin.put("Sec-WebSocket-Protocol", "minecraft-v1," + SECRET);
            String r = WsTestClient.rawExchange(port, WsTestClient.upgradeRequest("/", noOrigin), 3000);
            expect(r.contains("\"message\":\"Origin Not Allowed\""), "subprotocol without origin: " + r);
            Map<String, String> badOrigin = WsTestClient.wsHeaders(WsTestClient.newKey());
            badOrigin.put("Sec-WebSocket-Protocol", "minecraft-v1," + SECRET);
            badOrigin.put("Origin", "http://evil.test");
            r = WsTestClient.rawExchange(port, WsTestClient.upgradeRequest("/", badOrigin), 3000);
            expect(r.contains("\"message\":\"Origin Not Allowed\""), "subprotocol from another origin: " + r);
            Map<String, String> wrongKey = WsTestClient.wsHeaders(WsTestClient.newKey());
            wrongKey.put("Sec-WebSocket-Protocol", "minecraft-v1,nope");
            wrongKey.put("Origin", ORIGIN);
            r = WsTestClient.rawExchange(port, WsTestClient.upgradeRequest("/", wrongKey), 3000);
            expect(r.contains("\"message\":\"Invalid API key\""), "subprotocol with a wrong key: " + r);
            String key = WsTestClient.newKey();
            Map<String, String> bearer = WsTestClient.wsHeaders(key);
            bearer.put("Authorization", "Bearer " + SECRET);
            try (WsTestClient client = WsTestClient.open(port, false, bearer)) {
                String expected = Base64.getEncoder().encodeToString(
                    MessageDigest.getInstance("SHA-1").digest((key + "258EAFA5-E914-47DA-95CA-C5AB0DC85B11").getBytes(StandardCharsets.US_ASCII))
                );
                expect(expected.equals(client.responseHeaders.get("sec-websocket-accept")), "accept key: " + client.responseHead);
                expect("websocket".equals(client.responseHeaders.get("upgrade")) && "upgrade".equals(client.responseHeaders.get("connection")), "101 headers: " + client.responseHead);
                expect(!client.responseHeaders.containsKey("sec-websocket-protocol"), "bearer: no subprotocol in the reply: " + client.responseHead);
                result(client.call("minecraft:server/status"));
            }
            Map<String, String> sub = WsTestClient.wsHeaders(WsTestClient.newKey());
            sub.put("Sec-WebSocket-Protocol", "minecraft-v1," + SECRET);
            sub.put("Origin", ORIGIN);
            try (WsTestClient client = WsTestClient.open(port, false, sub)) {
                expect("minecraft-v1".equals(client.responseHeaders.get("sec-websocket-protocol")), "subprotocol answered: " + client.responseHead);
                result(client.call("minecraft:server/status"));
            }
        });
    }

    @GameTest(template = T, batch = "fmgmt_handshake", timeoutTicks = TIMEOUT)
    public static void fmgmt_handshake_errors(GameTestHelper helper) {
        async(helper, (port, server) -> {
            String other = WsTestClient.rawExchange(port, WsTestClient.upgradeRequest("/other", WsTestClient.bearer(SECRET)), 1500);
            expect("<open>".equals(other), "another path: no reply, connection kept: " + other);
            String r = WsTestClient.rawExchange(port, WsTestClient.upgradeRequest("/", WsTestClient.bearer(SECRET)).replaceFirst("GET", "POST"), 3000);
            expect(r.startsWith("HTTP/1.1 403 Forbidden") && r.endsWith("<closed>"), "POST: " + r);
            Map<String, String> version = WsTestClient.bearer(SECRET);
            version.put("Sec-WebSocket-Version", "99");
            r = WsTestClient.rawExchange(port, WsTestClient.upgradeRequest("/", version), 1500);
            expect(r.startsWith("HTTP/1.1 426 Upgrade Required") && r.toLowerCase().contains("sec-websocket-version: 13"), "version 99: " + r);
            Map<String, String> noUpgrade = WsTestClient.bearer(SECRET);
            noUpgrade.remove("Upgrade");
            r = WsTestClient.rawExchange(port, WsTestClient.upgradeRequest("/", noUpgrade), 3000);
            expect(r.startsWith("HTTP/1.1 400 Bad Request") && r.contains("a |Upgrade| header must containing the value 'websocket'") && r.endsWith("<closed>"), "no upgrade: " + r);
            Map<String, String> noKey = WsTestClient.bearer(SECRET);
            noKey.remove("Sec-WebSocket-Key");
            r = WsTestClient.rawExchange(port, WsTestClient.upgradeRequest("/", noKey), 3000);
            expect(r.contains("not a WebSocket request: missing key"), "no key: " + r);
            Map<String, String> v8 = WsTestClient.bearer(SECRET);
            v8.put("Sec-WebSocket-Version", "8");
            try (WsTestClient client = WsTestClient.open(port, false, v8)) {
                result(client.call("minecraft:server/status"));
            }
        });
    }

    @GameTest(template = T, batch = "fmgmt_jsonrpc", timeoutTicks = TIMEOUT)
    public static void fmgmt_jsonrpc_errors(GameTestHelper helper) {
        async(helper, (port, server) -> {
            try (WsTestClient client = WsTestClient.open(port, SECRET)) {
                client.sendText("{not json");
                JsonObject parse = client.readJson(5000).getAsJsonObject();
                JsonObject e = error(parse, -32700);
                expect("Parse error".equals(e.get("message").getAsString()) && parse.get("id").isJsonNull(), "parse error: " + parse);
                expect(e.get("data").getAsString().startsWith("com.google.gson."), "parse error data: " + parse);
                e = error(client.call("minecraft:nope"), -32601);
                expect("Method not found".equals(e.get("message").getAsString()) && "Method not found: minecraft:nope".equals(e.get("data").getAsString()), "unknown: " + e);
                e = error(client.call("Not A Method"), -32600);
                expect("Failed to parse method value: Not A Method".equals(e.get("data").getAsString()), "unparsable method: " + e);
                e = error(client.call("minecraft:serversettings/autosave/set", params("wrong", new JsonPrimitive(true))), -32602);
                expect(e.get("data").getAsString().contains("expected param [enable] does not exist"), "by-name param missing: " + e);
                e = error(client.call("minecraft:serversettings/autosave/set", WsTestClient.array(new JsonPrimitive(true), new JsonPrimitive(false))), -32602);
                expect("Expected exactly one element in the params array".equals(e.get("data").getAsString()), "array size: " + e);
                e = error(client.call("minecraft:allowlist", WsTestClient.array(new JsonPrimitive(1))), -32602);
                expect("Expected no params, or an empty array".equals(e.get("data").getAsString()), "parameterless: " + e);
                client.sendText("5");
                error(client.readJson(5000).getAsJsonObject(), -32600);
                client.sendText("{\"jsonrpc\":\"2.0\",\"id\":{\"a\":1},\"method\":\"minecraft:allowlist\"}");
                e = error(client.readJson(5000).getAsJsonObject(), -32600);
                expect("Invalid request id - only String, Number and NULL supported".equals(e.get("data").getAsString()), "object id: " + e);
                client.sendText(
                    "[{\"jsonrpc\":\"2.0\",\"id\":\"a\",\"method\":\"minecraft:allowlist\"},{\"jsonrpc\":\"2.0\",\"method\":\"minecraft:allowlist\"},"
                        + "{\"jsonrpc\":\"2.0\",\"id\":7,\"method\":\"minecraft:x\"}]"
                );
                JsonArray batch = client.readJson(5000).getAsJsonArray();
                expect(batch.size() == 2 && "a".equals(batch.get(0).getAsJsonObject().get("id").getAsString()), "batch: " + batch);
                error(batch.get(1).getAsJsonObject(), -32601);
                client.sendText("{\"jsonrpc\":\"2.0\",\"method\":\"minecraft:allowlist\"}");
                result(client.call("minecraft:allowlist"));
                expect(client.notifications.isEmpty(), "a request without an id gets no reply: " + client.notifications);
            }
        });
    }

    @GameTest(template = T, batch = "fmgmt_frames", timeoutTicks = TIMEOUT)
    public static void fmgmt_websocket_frames(GameTestHelper helper) {
        async(helper, (port, server) -> {
            try (WsTestClient client = WsTestClient.open(port, SECRET)) {
                client.sendFrame(0x89, "hi".getBytes(StandardCharsets.UTF_8), true);
                WsTestClient.Frame pong = client.readFrame(5000);
                expect(pong != null && pong.opcode() == 0xA && "hi".equals(pong.text()), "ping answered with pong");
                client.sendFrame(0x8A, new byte[0], true);
                client.sendFrame(0x82, new byte[]{1, 2, 3}, true);
                client.sendFrame(0x01, "{\"jsonrpc\":\"2.0\",\"id\":41,".getBytes(StandardCharsets.UTF_8), true);
                client.sendFrame(0x80, "\"method\":\"minecraft:allowlist\"}".getBytes(StandardCharsets.UTF_8), true);
                result(client.awaitResponse(41));
                client.sendFrame(0x88, new byte[]{0x03, (byte) 0xE8}, true);
                WsTestClient.Frame close = client.readFrame(5000);
                expect(close != null && close.opcode() == 0x8 && close.closeCode() == 1000, "close echoed");
                expect(client.readFrame(5000) == null, "closed after close");
            }
            try (WsTestClient client = WsTestClient.open(port, SECRET)) {
                client.sendFrame(0x81, "{}".getBytes(StandardCharsets.UTF_8), false);
                WsTestClient.Frame close = client.readFrame(5000);
                expect(close != null && close.opcode() == 0x8 && close.closeCode() == 1002, "unmasked frame: protocol error close");
                expect(client.readFrame(5000) == null, "closed after an unmasked frame");
            }
            try (WsTestClient client = WsTestClient.open(port, SECRET)) {
                client.sendFrame(0x81, new byte[70000], true);
                WsTestClient.Frame close = client.readFrame(5000);
                expect(close != null && close.closeCode() == 1009 && "Max frame length of 65536 has been exceeded.".equals(close.closeReason()),
                    "too big: " + (close == null ? null : close.closeReason()));
            }
            try (WsTestClient client = WsTestClient.open(port, SECRET)) {
                client.sendFrame(0x83, new byte[0], true);
                WsTestClient.Frame close = client.readFrame(5000);
                expect(close != null && close.closeCode() == 1002 && "data frame using reserved opcode 3".equals(close.closeReason()), "reserved opcode");
            }
            try (WsTestClient client = WsTestClient.open(port, SECRET)) {
                client.sendFrame(0x81, new byte[]{(byte) 0xC3, (byte) 0x28}, true);
                expect(client.readFrame(5000) == null, "invalid UTF-8 closes the connection");
            }
        });
    }

    @GameTest(template = T, batch = "fmgmt_discover", timeoutTicks = TIMEOUT)
    public static void fmgmt_discover(GameTestHelper helper) {
        async(helper, (port, server) -> {
            try (WsTestClient client = WsTestClient.open(port, SECRET)) {
                JsonObject doc = result(client.call("rpc.discover")).getAsJsonObject();
                expect("1.3.2".equals(doc.get("openrpc").getAsString()), "openrpc version");
                JsonObject info = doc.getAsJsonObject("info");
                expect("Minecraft Server JSON-RPC".equals(info.get("title").getAsString()) && "3.0.0".equals(info.get("version").getAsString()), "info: " + info);
                JsonArray methods = doc.getAsJsonArray("methods");
                expect(methods.size() == 85, "68 methods and 17 notifications, got " + methods.size());
                expect("minecraft:allowlist".equals(methods.get(0).getAsJsonObject().get("name").getAsString()), "first method");
                expect("minecraft:gamerules/update".equals(methods.get(67).getAsJsonObject().get("name").getAsString()), "last method: " + methods.get(67));
                expect("minecraft:notification/server/started".equals(methods.get(68).getAsJsonObject().get("name").getAsString()), "first notification");
                expect("minecraft:notification/server/status".equals(methods.get(84).getAsJsonObject().get("name").getAsString()), "last notification");
                for (JsonElement m : methods) {
                    expect(!m.getAsJsonObject().get("name").getAsString().equals("minecraft:rpc.discover"), "rpc.discover is not listed");
                }
                JsonObject set = methods.get(1).getAsJsonObject();
                expect("minecraft:allowlist/set".equals(set.get("name").getAsString()) && "Set the allowlist".equals(set.get("description").getAsString()), "allowlist/set: " + set);
                JsonObject param = set.getAsJsonArray("params").get(0).getAsJsonObject();
                expect("players".equals(param.get("name").getAsString()) && param.get("required").getAsBoolean(), "param: " + param);
                expect("{\"type\":\"array\",\"items\":{\"$ref\":\"#/components/schemas/player\"}}".equals(param.get("schema").toString()), "param schema: " + param.get("schema"));
                JsonObject schemas = doc.getAsJsonObject("components").getAsJsonObject("schemas");
                for (String name : List.of(
                    "difficulty", "game_type", "player", "version", "server_state", "typed_game_rule", "untyped_game_rule", "message",
                    "system_message", "kick_player", "operator", "incoming_ip_ban", "ip_ban", "user_ban"
                )) {
                    expect(schemas.has(name), "schema " + name);
                }
                expect(schemas.size() == 14, "14 schema components, got " + schemas.keySet());
            }
        });
    }

    @GameTest(template = T, batch = "fmgmt_tls", timeoutTicks = TIMEOUT)
    public static void fmgmt_tls_and_pre_start(GameTestHelper helper) {
        async(helper, (ignored, server) -> {
            Path dir = Files.createTempDirectory("fmgmt-tls");
            Path keystore = dir.resolve("management.p12");
            String keytool = Path.of(System.getProperty("java.home"), "bin", System.getProperty("os.name").startsWith("Windows") ? "keytool.exe" : "keytool").toString();
            Process process = new ProcessBuilder(
                keytool, "-genkeypair", "-alias", "management", "-keyalg", "RSA", "-keysize", "2048", "-validity", "2", "-storetype", "PKCS12",
                "-keystore", keystore.toString(), "-storepass", "changeit", "-keypass", "changeit", "-dname", "CN=localhost"
            ).redirectErrorStream(true).start();
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            expect(process.waitFor(60, TimeUnit.SECONDS) && process.exitValue() == 0 && Files.exists(keystore), "keytool: " + output);
            FmgmtTestSupport.TestProps props = new FmgmtTestSupport.TestProps();
            props.tls = true;
            props.keystore = keystore.toString();
            props.password = "changeit";
            NotificationManager notStarted = new NotificationManager();
            ManagementServer tls = JsonRpc.create(props, notStarted);
            expect(tls != null, "TLS management server created");
            try {
                String plain = WsTestClient.rawExchange(tls.getPort(), WsTestClient.upgradeRequest("/", WsTestClient.bearer(SECRET)), 2000);
                expect(!plain.contains("101 Switching Protocols"), "plain HTTP is not upgraded on a TLS port: " + plain);
                try (WsTestClient client = WsTestClient.open(tls.getPort(), true, WsTestClient.bearer(SECRET))) {
                    JsonObject doc = result(client.call("rpc.discover")).getAsJsonObject();
                    expect("1.3.2".equals(doc.get("openrpc").getAsString()), "discover over TLS before the server is set");
                    JsonObject e = error(client.call("minecraft:server/status"), -32600);
                    expect("Method cannot be dispatched pre server initialization: minecraft:server/status".equals(e.get("data").getAsString()), "pre-start refusal: " + e);
                    expect(tls.scheduleHeartbeat(notStarted, 1), "heartbeat scheduled");
                    JsonObject beat = client.awaitNotification("minecraft:notification/server/status", 5000);
                    expect(!notificationParam(beat).get("started").getAsBoolean(), "pre-start heartbeat says not started: " + beat);
                }
            } finally {
                tls.stop(true);
                Files.deleteIfExists(keystore);
                Files.deleteIfExists(dir);
            }
        });
    }
}
