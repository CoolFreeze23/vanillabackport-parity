package com.coolfreeze23.vbparity.fmgmt;

import com.coolfreeze23.vbparity.fmgmt.api.MethodInfo;
import com.coolfreeze23.vbparity.fmgmt.api.ParamInfo;
import com.coolfreeze23.vbparity.fmgmt.api.ResultInfo;
import com.coolfreeze23.vbparity.fmgmt.api.Schema;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/** A notification (or request) the server sends to management clients (the current game's {@code OutgoingRpcMethod}). */
public interface OutgoingRpcMethod<Params, Result> {
    String NOTIFICATION_PREFIX = "notification/";

    ResourceLocation id();

    MethodInfo<Params, Result> info();

    Attributes attributes();

    @Nullable
    default JsonElement encodeParams(Params params) {
        return null;
    }

    @Nullable
    default Result decodeResult(JsonElement result) {
        return null;
    }

    static OutgoingRpcMethodBuilder<Void, Void> notification() {
        return new OutgoingRpcMethodBuilder<>(ParmeterlessNotification::new);
    }

    static <Params> OutgoingRpcMethodBuilder<Params, Void> notificationWithParams() {
        return new OutgoingRpcMethodBuilder<>(Notification::new);
    }

    static <Result> OutgoingRpcMethodBuilder<Void, Result> request() {
        return new OutgoingRpcMethodBuilder<>(ParameterlessMethod::new);
    }

    static <Params, Result> OutgoingRpcMethodBuilder<Params, Result> requestWithParams() {
        return new OutgoingRpcMethodBuilder<>(Method::new);
    }

    record Attributes(boolean discoverable, boolean allowPreServerInit) {
    }

    @FunctionalInterface
    interface Factory<Params, Result> {
        OutgoingRpcMethod<Params, Result> create(ResourceLocation id, MethodInfo<Params, Result> info, Attributes attributes);
    }

    record Method<Params, Result>(ResourceLocation id, MethodInfo<Params, Result> info, Attributes attributes) implements OutgoingRpcMethod<Params, Result> {
        @Nullable
        @Override
        public JsonElement encodeParams(Params params) {
            if (this.info.params().isEmpty()) {
                throw new IllegalStateException("Method defined as having no parameters");
            }
            return this.info.params().get().schema().codec().encodeStart(JsonOps.INSTANCE, params).getOrThrow();
        }

        @Override
        public Result decodeResult(JsonElement result) {
            if (this.info.result().isEmpty()) {
                throw new IllegalStateException("Method defined as having no result");
            }
            return this.info.result().get().schema().codec().parse(JsonOps.INSTANCE, result).getOrThrow();
        }
    }

    record Notification<Params>(ResourceLocation id, MethodInfo<Params, Void> info, Attributes attributes) implements OutgoingRpcMethod<Params, Void> {
        @Nullable
        @Override
        public JsonElement encodeParams(Params params) {
            if (this.info.params().isEmpty()) {
                throw new IllegalStateException("Method defined as having no parameters");
            }
            return this.info.params().get().schema().codec().encodeStart(JsonOps.INSTANCE, params).getOrThrow();
        }
    }

    record ParameterlessMethod<Result>(ResourceLocation id, MethodInfo<Void, Result> info, Attributes attributes) implements OutgoingRpcMethod<Void, Result> {
        @Override
        public Result decodeResult(JsonElement result) {
            if (this.info.result().isEmpty()) {
                throw new IllegalStateException("Method defined as having no result");
            }
            return this.info.result().get().schema().codec().parse(JsonOps.INSTANCE, result).getOrThrow();
        }
    }

    record ParmeterlessNotification(ResourceLocation id, MethodInfo<Void, Void> info, Attributes attributes) implements OutgoingRpcMethod<Void, Void> {
    }

    class OutgoingRpcMethodBuilder<Params, Result> {
        public static final Attributes DEFAULT_ATTRIBUTES = new Attributes(true, false);
        static final List<OutgoingRpcMethod<?, ?>> REGISTERED = new CopyOnWriteArrayList<>();
        private final Factory<Params, Result> method;
        private String description = "";
        @Nullable
        private ParamInfo<Params> paramInfo;
        @Nullable
        private ResultInfo<Result> resultInfo;
        private boolean allowPreServerInit = false;

        public OutgoingRpcMethodBuilder(Factory<Params, Result> method) {
            this.method = method;
        }

        public OutgoingRpcMethodBuilder<Params, Result> description(String description) {
            this.description = description;
            return this;
        }

        public OutgoingRpcMethodBuilder<Params, Result> response(String resultName, Schema<Result> resultSchema) {
            this.resultInfo = new ResultInfo<>(resultName, resultSchema);
            return this;
        }

        public OutgoingRpcMethodBuilder<Params, Result> param(String paramName, Schema<Params> paramSchema) {
            this.paramInfo = new ParamInfo<>(paramName, paramSchema);
            return this;
        }

        public OutgoingRpcMethodBuilder<Params, Result> allowPreServerInit() {
            this.allowPreServerInit = true;
            return this;
        }

        public OutgoingRpcMethod<Params, Result> register(String key) {
            ResourceLocation id = ResourceLocation.withDefaultNamespace(NOTIFICATION_PREFIX + key);
            MethodInfo<Params, Result> methodInfo = new MethodInfo<>(this.description, this.paramInfo, this.resultInfo);
            Attributes attributes = this.allowPreServerInit ? new Attributes(DEFAULT_ATTRIBUTES.discoverable(), true) : DEFAULT_ATTRIBUTES;
            OutgoingRpcMethod<Params, Result> built = this.method.create(id, methodInfo, attributes);
            for (OutgoingRpcMethod<?, ?> existing : REGISTERED) {
                if (existing.id().equals(id)) {
                    throw new IllegalStateException("Duplicate outgoing method " + id);
                }
            }
            REGISTERED.add(built);
            return built;
        }
    }
}
