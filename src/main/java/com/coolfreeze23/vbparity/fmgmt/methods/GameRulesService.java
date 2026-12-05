package com.coolfreeze23.vbparity.fmgmt.methods;

import com.coolfreeze23.vbparity.fmgmt.internalapi.MinecraftApi;
import com.coolfreeze23.vbparity.fmgmt.rules.GameRuleType;
import com.coolfreeze23.vbparity.fmgmt.rules.RpcGameRules;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;

public class GameRulesService {
    public static List<GameRuleUpdate> get(MinecraftApi minecraftApi) {
        List<GameRuleUpdate> rules = new ArrayList<>();
        for (RpcGameRules.Bound bound : minecraftApi.gameRuleService().getAvailableGameRules()) {
            rules.add(getTypedRule(minecraftApi, bound.rule(), minecraftApi.gameRuleService().getRuleValue(bound)));
        }
        return rules;
    }

    public static GameRuleUpdate getTypedRule(MinecraftApi minecraftApi, RpcGameRules.Rule gameRule, Object value) {
        return minecraftApi.gameRuleService().getTypedRule(gameRule, value);
    }

    public static GameRuleUpdate update(MinecraftApi minecraftApi, GameRuleUpdate update, ClientInfo clientInfo) {
        return minecraftApi.gameRuleService().updateGameRule(update, clientInfo);
    }

    /** A native rule and a value in the native sense. */
    public record GameRuleUpdate(RpcGameRules.Rule gameRule, Object value) {
        public static final Codec<GameRuleUpdate> TYPED_CODEC = RpcGameRules.KEY_CODEC.dispatch("key", GameRuleUpdate::gameRule, GameRuleUpdate::getValueAndTypeCodec);
        public static final Codec<GameRuleUpdate> CODEC = RpcGameRules.KEY_CODEC.dispatch("key", GameRuleUpdate::gameRule, GameRuleUpdate::getValueCodec);

        private static MapCodec<GameRuleUpdate> getValueCodec(RpcGameRules.Rule gameRule) {
            return gameRule.valueCodec().fieldOf("value").xmap(value -> new GameRuleUpdate(gameRule, value), GameRuleUpdate::value);
        }

        private static MapCodec<GameRuleUpdate> getValueAndTypeCodec(RpcGameRules.Rule gameRule) {
            return RecordCodecBuilder.mapCodec(
                i -> i.group(
                        GameRuleType.CODEC.fieldOf("type").forGetter(r -> r.gameRule.type()),
                        gameRule.valueCodec().fieldOf("value").forGetter(GameRuleUpdate::value)
                    )
                    .apply(i, (type, value) -> getUntypedRule(gameRule, type, value))
            );
        }

        private static GameRuleUpdate getUntypedRule(RpcGameRules.Rule gameRule, GameRuleType readType, Object value) {
            if (gameRule.type() != readType) {
                throw new InvalidParameterJsonRpcException(
                    "Stated type \"" + readType + "\" mismatches with actual type \"" + gameRule.type() + "\" of gamerule \"" + gameRule.path() + "\""
                );
            } else {
                return new GameRuleUpdate(gameRule, value);
            }
        }
    }
}
