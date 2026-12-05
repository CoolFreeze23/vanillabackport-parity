package com.coolfreeze23.vbparity.fmgmt.internalapi;

import com.coolfreeze23.vbparity.fmgmt.JsonRpcLogger;
import com.coolfreeze23.vbparity.fmgmt.methods.ClientInfo;
import com.coolfreeze23.vbparity.fmgmt.methods.GameRulesService;
import com.coolfreeze23.vbparity.fmgmt.notifications.NotificationManager;
import com.coolfreeze23.vbparity.fmgmt.rules.RpcGameRules;
import com.mojang.logging.LogUtils;
import java.util.List;
import java.util.Objects;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.GameRules;
import org.slf4j.Logger;

public class MinecraftGameRuleService {
    private static final Logger LOGGER = LogUtils.getLogger();
    private final NotificationManager notificationManager;
    private final JsonRpcLogger jsonrpcLogger;

    public MinecraftGameRuleService(NotificationManager notificationManager, JsonRpcLogger jsonrpcLogger) {
        this.notificationManager = notificationManager;
        this.jsonrpcLogger = jsonrpcLogger;
    }

    private MinecraftServer server() {
        return Objects.requireNonNull(this.notificationManager.server());
    }

    public GameRulesService.GameRuleUpdate updateGameRule(GameRulesService.GameRuleUpdate update, ClientInfo clientInfo) {
        RpcGameRules.Rule gameRule = update.gameRule();
        MinecraftServer server = this.server();
        GameRules gameRules = server.getGameRules();
        RpcGameRules.Bound bound = RpcGameRules.bind(gameRule);
        Object newValue = update.value();
        if (bound == null) {
            // Native GameRules.set on a rule the world does not have (feature-disabled): a warning, nothing changes.
            LOGGER.warn("Tried to set invalid game rule '{}' to value '{}'", gameRule.id(), newValue);
            this.jsonrpcLogger.log(clientInfo, "Game rule '{}' updated from '{}' to '{}'", gameRule.path(), "null", String.valueOf(newValue));
            return update;
        }
        Object oldValue = RpcGameRules.read(gameRules, bound);
        RpcGameRules.write(gameRules, bound, newValue, server);
        this.jsonrpcLogger.log(clientInfo, "Game rule '{}' updated from '{}' to '{}'", gameRule.path(), String.valueOf(oldValue), String.valueOf(newValue));
        return update;
    }

    public GameRulesService.GameRuleUpdate getTypedRule(RpcGameRules.Rule gameRule, Object value) {
        return new GameRulesService.GameRuleUpdate(gameRule, value);
    }

    public List<RpcGameRules.Bound> getAvailableGameRules() {
        return RpcGameRules.available();
    }

    public Object getRuleValue(RpcGameRules.Bound bound) {
        return RpcGameRules.read(this.server().getGameRules(), bound);
    }
}
