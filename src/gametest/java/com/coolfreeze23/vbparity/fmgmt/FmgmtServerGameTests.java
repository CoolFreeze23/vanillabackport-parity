package com.coolfreeze23.vbparity.fmgmt;

import static com.coolfreeze23.vbparity.fmgmt.FmgmtTestSupport.ALEX_ID;
import static com.coolfreeze23.vbparity.fmgmt.FmgmtTestSupport.SECRET;
import static com.coolfreeze23.vbparity.fmgmt.FmgmtTestSupport.STEVE_ID;
import static com.coolfreeze23.vbparity.fmgmt.FmgmtTestSupport.async;
import static com.coolfreeze23.vbparity.fmgmt.FmgmtTestSupport.error;
import static com.coolfreeze23.vbparity.fmgmt.FmgmtTestSupport.expect;
import static com.coolfreeze23.vbparity.fmgmt.FmgmtTestSupport.names;
import static com.coolfreeze23.vbparity.fmgmt.FmgmtTestSupport.notificationParam;
import static com.coolfreeze23.vbparity.fmgmt.FmgmtTestSupport.onServer;
import static com.coolfreeze23.vbparity.fmgmt.FmgmtTestSupport.params;
import static com.coolfreeze23.vbparity.fmgmt.FmgmtTestSupport.player;
import static com.coolfreeze23.vbparity.fmgmt.FmgmtTestSupport.result;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.authlib.GameProfile;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.players.ServerOpListEntry;
import net.minecraft.server.players.UserWhiteListEntry;
import net.minecraft.world.level.GameRules;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * FIN-SERVER-21: the management methods and notifications for the allowlist, operators, bans, IP bans, game rules and
 * server state, against the GameTest server. Every test empties the lists and restores the rule it used.
 */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class FmgmtServerGameTests {
    private static final String T = "mayhem_small";
    private static final int TIMEOUT = 600;

    @GameTest(template = T, batch = "fmgmt_allowlist", timeoutTicks = TIMEOUT)
    public static void fmgmt_allowlist(GameTestHelper helper) {
        async(helper, (port, server) -> {
            onServer(server, () -> {
                server.getProfileCache().add(new GameProfile(ALEX_ID, "FmgmtAlex"));
                server.getProfileCache().add(new GameProfile(STEVE_ID, "FmgmtSteve"));
                return null;
            });
            try (WsTestClient client = WsTestClient.open(port, SECRET)) {
                try {
                    JsonElement list = result(client.call("minecraft:allowlist/add", params("add", WsTestClient.array(player(ALEX_ID, "FmgmtAlex")))));
                    expect(names(list).contains("FmgmtAlex"), "added: " + list);
                    expect(onServer(server, () -> server.getPlayerList().getWhiteList().isWhiteListed(new GameProfile(ALEX_ID, "FmgmtAlex"))), "really on the allowlist");
                    JsonObject added = client.awaitNotification("minecraft:notification/allowlist/added", 5000);
                    expect(ALEX_ID.toString().equals(notificationParam(added).get("id").getAsString()), "added notification: " + added);
                    list = result(client.call("minecraft:allowlist/set", params("players", WsTestClient.array(player(STEVE_ID, "FmgmtSteve")))));
                    expect(names(list).contains("FmgmtSteve") && !names(list).contains("FmgmtAlex"), "set: " + list);
                    client.awaitNotification("minecraft:notification/allowlist/removed", 5000);
                    client.awaitNotification("minecraft:notification/allowlist/added", 5000);
                    list = result(client.call("minecraft:allowlist/remove", params("remove", WsTestClient.array(player(STEVE_ID, "FmgmtSteve")))));
                    expect(!names(list).contains("FmgmtSteve"), "removed: " + list);
                    client.awaitNotification("minecraft:notification/allowlist/removed", 5000);
                    // A change made in game (as /whitelist add does) reaches management clients too.
                    onServer(server, () -> {
                        server.getPlayerList().getWhiteList().add(new UserWhiteListEntry(new GameProfile(ALEX_ID, "FmgmtAlex")));
                        return null;
                    });
                    client.awaitNotification("minecraft:notification/allowlist/added", 5000);
                    list = result(client.call("minecraft:allowlist/clear"));
                    expect(list.getAsJsonArray().isEmpty(), "cleared: " + list);
                    client.awaitNotification("minecraft:notification/allowlist/removed", 5000);
                } finally {
                    client.call("minecraft:allowlist/clear");
                }
            }
        });
    }

    @GameTest(template = T, batch = "fmgmt_operators", timeoutTicks = TIMEOUT)
    public static void fmgmt_operators(GameTestHelper helper) {
        async(helper, (port, server) -> {
            onServer(server, () -> {
                server.getProfileCache().add(new GameProfile(ALEX_ID, "FmgmtAlex"));
                return null;
            });
            try (WsTestClient client = WsTestClient.open(port, SECRET)) {
                try {
                    JsonObject op = new JsonObject();
                    op.add("player", player(ALEX_ID, "FmgmtAlex"));
                    op.addProperty("permissionLevel", 3);
                    op.addProperty("bypassesPlayerLimit", true);
                    JsonElement list = result(client.call("minecraft:operators/add", params("add", WsTestClient.array(op))));
                    JsonObject entry = list.getAsJsonArray().get(0).getAsJsonObject();
                    expect(entry.get("permissionLevel").getAsInt() == 3 && entry.get("bypassesPlayerLimit").getAsBoolean(), "op entry: " + entry);
                    expect(onServer(server, () -> {
                        ServerOpListEntry stored = server.getPlayerList().getOps().get(new GameProfile(ALEX_ID, "FmgmtAlex"));
                        return stored != null && stored.getLevel() == 3 && stored.getBypassesPlayerLimit();
                    }), "level 3 with bypass in the operator list");
                    JsonObject added = client.awaitNotification("minecraft:notification/operators/added", 5000);
                    expect(notificationParam(added).get("permissionLevel").getAsInt() == 3, "oped notification: " + added);
                    list = result(client.call("minecraft:operators/remove", params("remove", WsTestClient.array(player(ALEX_ID, "FmgmtAlex")))));
                    expect(list.getAsJsonArray().isEmpty(), "deoped: " + list);
                    JsonObject removed = client.awaitNotification("minecraft:notification/operators/removed", 5000);
                    expect(notificationParam(removed).get("permissionLevel").getAsInt() == 3, "deoped notification carries the entry: " + removed);
                } finally {
                    client.call("minecraft:operators/clear");
                }
            }
        });
    }

    @GameTest(template = T, batch = "fmgmt_bans", timeoutTicks = TIMEOUT)
    public static void fmgmt_bans(GameTestHelper helper) {
        async(helper, (port, server) -> {
            onServer(server, () -> {
                server.getProfileCache().add(new GameProfile(STEVE_ID, "FmgmtSteve"));
                return null;
            });
            try (WsTestClient client = WsTestClient.open(port, SECRET)) {
                try {
                    JsonObject ban = new JsonObject();
                    ban.add("player", player(STEVE_ID, "FmgmtSteve"));
                    ban.addProperty("reason", "griefing");
                    JsonElement list = result(client.call("minecraft:bans/add", params("add", WsTestClient.array(ban))));
                    JsonObject entry = list.getAsJsonArray().get(0).getAsJsonObject();
                    expect("griefing".equals(entry.get("reason").getAsString()) && "Management server".equals(entry.get("source").getAsString()), "ban entry: " + entry);
                    client.awaitNotification("minecraft:notification/bans/added", 5000);
                    result(client.call("minecraft:bans/add", params("add", WsTestClient.array(ban))));
                    expect(client.countNotifications("minecraft:notification/bans/added", 1500) == 0, "an identical ban is not announced again");
                    list = result(client.call("minecraft:bans/remove", params("remove", WsTestClient.array(player(STEVE_ID, "FmgmtSteve")))));
                    expect(list.getAsJsonArray().isEmpty(), "unbanned: " + list);
                    client.awaitNotification("minecraft:notification/bans/removed", 5000);
                    JsonObject ipBan = new JsonObject();
                    ipBan.addProperty("ip", "10.20.30.40");
                    ipBan.addProperty("reason", "spam");
                    list = result(client.call("minecraft:ip_bans/add", params("add", WsTestClient.array(ipBan))));
                    expect(names(list).contains("10.20.30.40"), "ip banned: " + list);
                    expect(onServer(server, () -> server.getPlayerList().getIpBans().isBanned("10.20.30.40")), "really ip banned");
                    JsonObject ipAdded = client.awaitNotification("minecraft:notification/ip_bans/added", 5000);
                    expect("10.20.30.40".equals(notificationParam(ipAdded).get("ip").getAsString()), "ip notification: " + ipAdded);
                    list = result(client.call("minecraft:ip_bans/remove", params("ip", WsTestClient.array(new JsonPrimitive("10.20.30.40")))));
                    expect(list.getAsJsonArray().isEmpty(), "ip unbanned: " + list);
                    JsonObject ipRemoved = client.awaitNotification("minecraft:notification/ip_bans/removed", 5000);
                    expect("10.20.30.40".equals(ipRemoved.getAsJsonArray("params").get(0).getAsString()), "ip removed notification: " + ipRemoved);
                } finally {
                    client.call("minecraft:bans/clear");
                    client.call("minecraft:ip_bans/clear");
                }
            }
        });
    }

    @GameTest(template = T, batch = "fmgmt_gamerules", timeoutTicks = TIMEOUT)
    public static void fmgmt_gamerules(GameTestHelper helper) {
        async(helper, (port, server) -> {
            boolean before = onServer(server, () -> server.getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY));
            try (WsTestClient client = WsTestClient.open(port, SECRET)) {
                try {
                    JsonArray rules = result(client.call("minecraft:gamerules")).getAsJsonArray();
                    JsonObject keep = null;
                    for (JsonElement r : rules) {
                        if ("minecraft:keep_inventory".equals(r.getAsJsonObject().get("key").getAsString())) {
                            keep = r.getAsJsonObject();
                        }
                    }
                    expect(keep != null && "boolean".equals(keep.get("type").getAsString()) && keep.get("value").getAsBoolean() == before, "keep_inventory listed: " + keep);
                    JsonObject update = new JsonObject();
                    update.addProperty("key", "minecraft:keep_inventory");
                    update.addProperty("value", !before);
                    JsonObject updated = result(client.call("minecraft:gamerules/update", params("gamerule", update))).getAsJsonObject();
                    expect(updated.get("value").getAsBoolean() == !before && "boolean".equals(updated.get("type").getAsString()), "updated: " + updated);
                    expect(onServer(server, () -> server.getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) == !before, "the rule really changed");
                    JsonObject note = client.awaitNotification("minecraft:notification/gamerules/updated", 5000);
                    expect("minecraft:keep_inventory".equals(notificationParam(note).get("key").getAsString()), "rule notification: " + note);
                    JsonObject wrongType = new JsonObject();
                    wrongType.addProperty("key", "minecraft:keep_inventory");
                    wrongType.addProperty("value", 5);
                    error(client.call("minecraft:gamerules/update", params("gamerule", wrongType)), -32602);
                    JsonObject unknown = new JsonObject();
                    unknown.addProperty("key", "minecraft:no_such_rule");
                    unknown.addProperty("value", true);
                    JsonObject e = error(client.call("minecraft:gamerules/update", params("gamerule", unknown)), -32602);
                    expect(e.get("data").getAsString().contains("Unknown registry key in ResourceKey[minecraft:root / minecraft:game_rule]: minecraft:no_such_rule"), "unknown rule: " + e);
                    // A change made in game (as /gamerule does) is announced too.
                    onServer(server, () -> {
                        server.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(before, server);
                        return null;
                    });
                    JsonObject back = client.awaitNotification("minecraft:notification/gamerules/updated", 5000);
                    expect(notificationParam(back).get("value").getAsBoolean() == before, "in-game change announced: " + back);
                } finally {
                    onServer(server, () -> {
                        server.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(before, server);
                        return null;
                    });
                }
            }
        });
    }

    @GameTest(template = T, batch = "fmgmt_state", timeoutTicks = TIMEOUT)
    public static void fmgmt_server_state(GameTestHelper helper) {
        async(helper, (port, server) -> {
            try (WsTestClient client = WsTestClient.open(port, SECRET)) {
                JsonObject status = result(client.call("minecraft:server/status")).getAsJsonObject();
                expect(status.get("started").getAsBoolean(), "started: " + status);
                expect(status.getAsJsonObject("version").get("protocol").getAsInt() == 767, "version: " + status);
                expect(result(client.call("minecraft:players")).getAsJsonArray().isEmpty(), "no players");
                JsonObject kick = new JsonObject();
                kick.add("player", player(ALEX_ID, "FmgmtAlex"));
                expect(result(client.call("minecraft:players/kick", params("kick", WsTestClient.array(kick)))).getAsJsonArray().isEmpty(), "nobody to kick");
                JsonObject message = new JsonObject();
                JsonObject text = new JsonObject();
                text.addProperty("literal", "Hello from the management API");
                message.add("message", text);
                message.addProperty("overlay", false);
                expect(result(client.call("minecraft:server/system_message", params("message", message))).getAsBoolean(), "system message sent");
                expect(result(client.call("minecraft:server/save", params("flush", new JsonPrimitive(false)))).getAsBoolean(), "save");
                client.awaitNotification("minecraft:notification/server/saving", 10000);
                client.awaitNotification("minecraft:notification/server/saved", 10000);
            }
        });
    }
}
