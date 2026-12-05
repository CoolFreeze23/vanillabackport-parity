package com.coolfreeze23.vbparity.fmgmt;

import com.coolfreeze23.vbparity.fmgmt.api.PlayerDto;
import com.coolfreeze23.vbparity.fmgmt.api.Schema;
import com.coolfreeze23.vbparity.fmgmt.methods.BanlistService;
import com.coolfreeze23.vbparity.fmgmt.methods.GameRulesService;
import com.coolfreeze23.vbparity.fmgmt.methods.IpBanlistService;
import com.coolfreeze23.vbparity.fmgmt.methods.OperatorService;
import com.coolfreeze23.vbparity.fmgmt.methods.ServerStateService;
import java.util.Collections;
import java.util.List;

/** The current game's management notifications, in its registration order. */
public class OutgoingRpcMethods {
    public static final OutgoingRpcMethod<Void, Void> SERVER_STARTED = OutgoingRpcMethod.notification()
        .description("Server started")
        .register("server/started");
    public static final OutgoingRpcMethod<Void, Void> SERVER_SHUTTING_DOWN = OutgoingRpcMethod.notification()
        .description("Server shutting down")
        .register("server/stopping");
    public static final OutgoingRpcMethod<Void, Void> SERVER_SAVE_STARTED = OutgoingRpcMethod.notification()
        .description("Server save started")
        .register("server/saving");
    public static final OutgoingRpcMethod<Void, Void> SERVER_SAVE_COMPLETED = OutgoingRpcMethod.notification()
        .description("Server save completed")
        .register("server/saved");
    public static final OutgoingRpcMethod<Void, Void> SERVER_ACTIVITY_OCCURRED = OutgoingRpcMethod.notification()
        .description("Server activity occurred. Rate limited to 1 notification per 30 seconds")
        .register("server/activity");
    public static final OutgoingRpcMethod<PlayerDto, Void> PLAYER_JOINED = OutgoingRpcMethod.<PlayerDto>notificationWithParams()
        .param("player", Schema.PLAYER_SCHEMA.asRef())
        .description("Player joined")
        .register("players/joined");
    public static final OutgoingRpcMethod<PlayerDto, Void> PLAYER_LEFT = OutgoingRpcMethod.<PlayerDto>notificationWithParams()
        .param("player", Schema.PLAYER_SCHEMA.asRef())
        .description("Player left")
        .register("players/left");
    public static final OutgoingRpcMethod<OperatorService.OperatorDto, Void> PLAYER_OPED = OutgoingRpcMethod.<OperatorService.OperatorDto>notificationWithParams()
        .param("player", Schema.OPERATOR_SCHEMA.asRef())
        .description("Player was oped")
        .register("operators/added");
    public static final OutgoingRpcMethod<OperatorService.OperatorDto, Void> PLAYER_DEOPED = OutgoingRpcMethod.<OperatorService.OperatorDto>notificationWithParams()
        .param("player", Schema.OPERATOR_SCHEMA.asRef())
        .description("Player was deoped")
        .register("operators/removed");
    public static final OutgoingRpcMethod<PlayerDto, Void> PLAYER_ADDED_TO_ALLOWLIST = OutgoingRpcMethod.<PlayerDto>notificationWithParams()
        .param("player", Schema.PLAYER_SCHEMA.asRef())
        .description("Player was added to allowlist")
        .register("allowlist/added");
    public static final OutgoingRpcMethod<PlayerDto, Void> PLAYER_REMOVED_FROM_ALLOWLIST = OutgoingRpcMethod.<PlayerDto>notificationWithParams()
        .param("player", Schema.PLAYER_SCHEMA.asRef())
        .description("Player was removed from allowlist")
        .register("allowlist/removed");
    public static final OutgoingRpcMethod<IpBanlistService.IpBanDto, Void> IP_BANNED = OutgoingRpcMethod.<IpBanlistService.IpBanDto>notificationWithParams()
        .param("player", Schema.IP_BAN_SCHEMA.asRef())
        .description("Ip was added to ip ban list")
        .register("ip_bans/added");
    public static final OutgoingRpcMethod<String, Void> IP_UNBANNED = OutgoingRpcMethod.<String>notificationWithParams()
        .param("player", Schema.STRING_SCHEMA)
        .description("Ip was removed from ip ban list")
        .register("ip_bans/removed");
    public static final OutgoingRpcMethod<BanlistService.UserBanDto, Void> PLAYER_BANNED = OutgoingRpcMethod.<BanlistService.UserBanDto>notificationWithParams()
        .param("player", Schema.PLAYER_BAN_SCHEMA.asRef())
        .description("Player was added to ban list")
        .register("bans/added");
    public static final OutgoingRpcMethod<PlayerDto, Void> PLAYER_UNBANNED = OutgoingRpcMethod.<PlayerDto>notificationWithParams()
        .param("player", Schema.PLAYER_SCHEMA.asRef())
        .description("Player was removed from ban list")
        .register("bans/removed");
    public static final OutgoingRpcMethod<GameRulesService.GameRuleUpdate, Void> GAMERULE_CHANGED = OutgoingRpcMethod.<GameRulesService.GameRuleUpdate>notificationWithParams()
        .param("gamerule", Schema.TYPED_GAME_RULE_SCHEMA.asRef())
        .description("Gamerule was changed")
        .register("gamerules/updated");
    public static final OutgoingRpcMethod<ServerStateService.ServerState, Void> STATUS_HEARTBEAT = OutgoingRpcMethod.<ServerStateService.ServerState>notificationWithParams()
        .allowPreServerInit()
        .param("status", Schema.SERVER_STATE_SCHEMA.asRef())
        .description("Server status heartbeat, including before the server has spun up")
        .register("server/status");

    /** Every notification in registration order. */
    public static List<OutgoingRpcMethod<?, ?>> all() {
        return Collections.unmodifiableList(OutgoingRpcMethod.OutgoingRpcMethodBuilder.REGISTERED);
    }
}
