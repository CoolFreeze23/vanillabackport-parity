package com.coolfreeze23.vbparity.fmgmt;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.File;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.Services;
import net.minecraft.server.players.GameProfileCache;

/** Shared set-up for the management server GameTests. */
final class FmgmtTestSupport {
    static final String SECRET = "AbCdEfGhIj0123456789KlMnOpQrSt0123456789";
    static final String ORIGIN = "http://allowed.test";
    static final UUID ALEX_ID = UUID.fromString("6b2c8f0e-1f0d-4b54-9a1e-0a0b0c0d0e01");
    static final UUID STEVE_ID = UUID.fromString("6b2c8f0e-1f0d-4b54-9a1e-0a0b0c0d0e02");
    private static final ExecutorService CLIENTS = Executors.newCachedThreadPool(r -> {
        Thread thread = new Thread(r, "fmgmt test client");
        thread.setDaemon(true);
        return thread;
    });

    private FmgmtTestSupport() {
    }

    static final class TestProps implements ManagementProperties {
        boolean enabled = true;
        String host = "localhost";
        int port;
        String secret = SECRET;
        boolean tls;
        String keystore = "";
        String password = "";
        String origins = ORIGIN;
        int heartbeat;

        @Override
        public boolean vbp$managementServerEnabled() {
            return this.enabled;
        }

        @Override
        public String vbp$managementServerHost() {
            return this.host;
        }

        @Override
        public int vbp$managementServerPort() {
            return this.port;
        }

        @Override
        public String vbp$managementServerSecret() {
            return this.secret;
        }

        @Override
        public boolean vbp$managementServerTlsEnabled() {
            return this.tls;
        }

        @Override
        public String vbp$managementServerTlsKeystore() {
            return this.keystore;
        }

        @Override
        public String vbp$managementServerTlsKeystorePassword() {
            return this.password;
        }

        @Override
        public String vbp$managementServerAllowedOrigins() {
            return this.origins;
        }

        @Override
        public int vbp$statusHeartbeatInterval() {
            return this.heartbeat;
        }
    }

    @FunctionalInterface
    interface Body {
        void run(int port, MinecraftServer server) throws Exception;
    }

    static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    static synchronized int managementPort(MinecraftServer server) {
        ManagementServer running = ManagementHooks.managementServer();
        if (running == null) {
            running = ManagementHooks.start(server, new TestProps());
            check(running != null, "the management server did not start");
        }
        return running.getPort();
    }

    /** The GameTest server has no profile cache; the list methods resolve players through it, as native does. */
    static void ensureProfileCache(MinecraftServer server) throws Exception {
        if (server.getProfileCache() != null) {
            return;
        }
        Field field = MinecraftServer.class.getDeclaredField("services");
        field.setAccessible(true);
        Services old = (Services) field.get(server);
        File file = Files.createTempFile("fmgmt-usercache", ".json").toFile();
        file.deleteOnExit();
        field.set(server, new Services(old.sessionService(), old.servicesKeySet(), old.profileRepository(), new GameProfileCache(null, file)));
    }

    /** Runs {@code body} on a client thread; the test passes when it finishes without an exception. */
    static void async(GameTestHelper helper, Body body) {
        MinecraftServer server = helper.getLevel().getServer();
        int port = managementPort(server);
        try {
            ensureProfileCache(server);
        } catch (Exception e) {
            throw new GameTestAssertException("profile cache: " + e);
        }
        CompletableFuture<Void> done = CompletableFuture.runAsync(() -> {
            try {
                body.run(port, server);
            } catch (Exception e) {
                throw new CompletionException(e);
            }
        }, CLIENTS);
        // The GameTest server may run its ticks faster than real time, so the test waits on the clock instead: it keeps
        // running the server's queued tasks (the management methods run there) until the client is done.
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(90);
        server.managedBlock(() -> done.isDone() || System.nanoTime() > deadline);
        if (!done.isDone()) {
            done.cancel(true);
            throw new GameTestAssertException("the management client did not finish in 90 s");
        }
        try {
            done.join();
        } catch (CompletionException e) {
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            throw new GameTestAssertException(cause.getClass().getSimpleName() + ": " + cause.getMessage());
        }
        helper.succeed();
    }

    static <V> V onServer(MinecraftServer server, Supplier<V> supplier) {
        return server.submit(supplier).join();
    }

    static void expect(boolean condition, String message) throws Exception {
        if (!condition) {
            throw new Exception(message);
        }
    }

    static JsonObject player(UUID id, String name) {
        JsonObject o = new JsonObject();
        o.addProperty("id", id.toString());
        o.addProperty("name", name);
        return o;
    }

    static JsonObject params(String name, JsonElement value) {
        JsonObject o = new JsonObject();
        o.add(name, value);
        return o;
    }

    static JsonElement result(JsonObject response) throws Exception {
        expect(response.has("result"), "expected a result, got " + response);
        return response.get("result");
    }

    static JsonObject error(JsonObject response, int code) throws Exception {
        expect(response.has("error"), "expected error " + code + ", got " + response);
        JsonObject error = response.getAsJsonObject("error");
        expect(error.get("code").getAsInt() == code, "expected error " + code + ", got " + response);
        return error;
    }

    static List<String> names(JsonElement players) {
        List<String> names = new ArrayList<>();
        for (JsonElement e : players.getAsJsonArray()) {
            JsonObject o = e.getAsJsonObject();
            if (o.has("player")) {
                names.add(o.getAsJsonObject("player").get("name").getAsString());
            } else if (o.has("name")) {
                names.add(o.get("name").getAsString());
            } else {
                names.add(o.get("ip").getAsString());
            }
        }
        return names;
    }

    static JsonObject notificationParam(JsonObject notification) {
        return notification.getAsJsonArray("params").get(0).getAsJsonObject();
    }

    static void stopQuietly(ManagementServer server) {
        try {
            server.stop(true);
        } catch (InterruptedException ignored) {
        }
    }
}
