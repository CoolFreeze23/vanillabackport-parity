package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.rdata.NativeLootFields;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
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
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * DATA-L01: the native {@code minecraft:context} nbt provider also names {@code target_entity} and
 * {@code interacting_entity}. Those decode to getters reading the native parameters (absent from every 1.21.1 context,
 * so the provider gives no tag, as natively when the parameter is missing). Other names decode as before.
 */
@Mixin(ContextNbtProvider.class)
public abstract class ContextNbtProviderMixin {
    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE",
        target = "Lcom/mojang/serialization/codecs/PrimitiveCodec;xmap(Ljava/util/function/Function;Ljava/util/function/Function;)Lcom/mojang/serialization/Codec;"))
    private static Codec<Object> vbp$nativeTargets(Codec<Object> inner) {
        return new Codec<>() {
            @Override
            public <T> DataResult<Pair<Object, T>> decode(DynamicOps<T> ops, T input) {
                DataResult<String> name = ops.getStringValue(input);
                if (name.result().isPresent()) {
                    String id = name.result().get();
                    if (id.equals("target_entity") || id.equals("interacting_entity")) {
                        LootContextParam<Entity> param = id.equals("target_entity") ? NativeLootFields.TARGET_ENTITY : NativeLootFields.INTERACTING_ENTITY;
                        return DataResult.success(Pair.of(vbp$getter(id, param), ops.empty()));
                    }
                }
                return inner.decode(ops, input);
            }

            @Override
            public <T> DataResult<T> encode(Object value, DynamicOps<T> ops, T prefix) {
                return inner.encode(value, ops, prefix);
            }
        };
    }

    @Unique
    private static Object vbp$getter(String id, LootContextParam<Entity> param) {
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
