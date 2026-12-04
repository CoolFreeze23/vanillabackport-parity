package com.coolfreeze23.vbparity.rdata;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import java.lang.reflect.Proxy;
import java.util.Set;
import net.minecraft.advancements.critereon.NbtPredicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParam;
import net.minecraft.world.level.storage.loot.providers.nbt.ContextNbtProvider;

/**
 * DATA-L01: {@code minecraft:context} nbt provider target codec that also decodes the native {@code target_entity} and
 * {@code interacting_entity} names to getters reading the native parameters. Other names decode as before.
 */
public final class ContextNbtTargetsCodec implements Codec<Object> {
    private final Codec<Object> inner;

    public ContextNbtTargetsCodec(Codec<Object> inner) {
        this.inner = inner;
    }

    @Override
    public <T> DataResult<Pair<Object, T>> decode(DynamicOps<T> ops, T input) {
        DataResult<String> name = ops.getStringValue(input);
        if (name.result().isPresent()) {
            String id = name.result().get();
            if (id.equals("target_entity") || id.equals("interacting_entity")) {
                LootContextParam<Entity> param = id.equals("target_entity") ? NativeLootFields.TARGET_ENTITY : NativeLootFields.INTERACTING_ENTITY;
                return DataResult.success(Pair.of(getter(id, param), ops.empty()));
            }
        }
        return this.inner.decode(ops, input);
    }

    @Override
    public <T> DataResult<T> encode(Object value, DynamicOps<T> ops, T prefix) {
        return this.inner.encode(value, ops, prefix);
    }

    private static Object getter(String id, LootContextParam<Entity> param) {
        try {
            Class<?> getter = Class.forName("net.minecraft.world.level.storage.loot.providers.nbt.ContextNbtProvider$Getter", false,
                ContextNbtProvider.class.getClassLoader());
            return Proxy.newProxyInstance(getter.getClassLoader(), new Class<?>[]{getter}, (proxy, method, args) -> switch (method.getName()) {
                case "get" -> {
                    Entity entity = ((LootContext) args[0]).getParamOrNull(param);
                    yield entity != null ? NbtPredicate.getEntityTagToCompare(entity) : null;
                }
                case "getId" -> id;
                case "getReferencedContextParams" -> Set.of(param);
                case "hashCode" -> System.identityHashCode(proxy);
                case "equals" -> proxy == args[0];
                case "toString" -> "ContextNbtProvider.Getter[" + id + "]";
                default -> throw new UnsupportedOperationException(method.getName());
            });
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }
}
