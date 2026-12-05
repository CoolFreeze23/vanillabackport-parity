package com.coolfreeze23.vbparity.fmgmt;

import com.coolfreeze23.vbparity.fmgmt.api.MethodInfo;
import com.coolfreeze23.vbparity.fmgmt.api.ParamInfo;
import com.coolfreeze23.vbparity.fmgmt.api.ResultInfo;
import com.coolfreeze23.vbparity.fmgmt.api.Schema;
import com.coolfreeze23.vbparity.fmgmt.internalapi.MinecraftApi;
import com.coolfreeze23.vbparity.fmgmt.methods.ClientInfo;
import com.coolfreeze23.vbparity.fmgmt.methods.EncodeJsonRpcException;
import com.coolfreeze23.vbparity.fmgmt.methods.InvalidParameterJsonRpcException;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/** A method a management client can call (the current game's {@code IncomingRpcMethod}). */
public interface IncomingRpcMethod<Params, Result> {
    MethodInfo<Params, Result> info();

    Attributes attributes();

    JsonElement apply(MinecraftApi minecraftApi, @Nullable JsonElement paramsJson, ClientInfo clientInfo);

    static <Result> IncomingRpcMethodBuilder<Void, Result> method(ParameterlessRpcMethodFunction<Result> function) {
        return new IncomingRpcMethodBuilder<>(function);
    }

    static <Params, Result> IncomingRpcMethodBuilder<Params, Result> method(RpcMethodFunction<Params, Result> function) {
        return new IncomingRpcMethodBuilder<>(function);
    }

    static <Result> IncomingRpcMethodBuilder<Void, Result> method(Function<MinecraftApi, Result> supplier) {
        return new IncomingRpcMethodBuilder<>(supplier);
    }

    record Attributes(boolean runOnMainThread, boolean discoverable, boolean allowPreServerInit) {
    }

    class IncomingRpcMethodBuilder<Params, Result> {
        private String description = "";
        @Nullable
        private ParamInfo<Params> paramInfo;
        @Nullable
        private ResultInfo<Result> resultInfo;
        private boolean discoverable = true;
        private boolean runOnMainThread = true;
        @Nullable
        private ParameterlessRpcMethodFunction<Result> parameterlessFunction;
        @Nullable
        private RpcMethodFunction<Params, Result> parameterFunction;
        private boolean allowPreServerInit = false;

        public IncomingRpcMethodBuilder(ParameterlessRpcMethodFunction<Result> function) {
            this.parameterlessFunction = function;
        }

        public IncomingRpcMethodBuilder(RpcMethodFunction<Params, Result> function) {
            this.parameterFunction = function;
        }

        public IncomingRpcMethodBuilder(Function<MinecraftApi, Result> supplier) {
            this.parameterlessFunction = (apiService, clientInfo) -> supplier.apply(apiService);
        }

        public IncomingRpcMethodBuilder<Params, Result> description(String description) {
            this.description = description;
            return this;
        }

        public IncomingRpcMethodBuilder<Params, Result> response(String resultName, Schema<Result> resultSchema) {
            this.resultInfo = new ResultInfo<>(resultName, resultSchema.info());
            return this;
        }

        public IncomingRpcMethodBuilder<Params, Result> param(String paramName, Schema<Params> paramSchema) {
            this.paramInfo = new ParamInfo<>(paramName, paramSchema.info());
            return this;
        }

        public IncomingRpcMethodBuilder<Params, Result> undiscoverable() {
            this.discoverable = false;
            return this;
        }

        public IncomingRpcMethodBuilder<Params, Result> notOnMainThread() {
            this.runOnMainThread = false;
            return this;
        }

        public IncomingRpcMethodBuilder<Params, Result> allowPreServerInit() {
            this.allowPreServerInit = true;
            return this;
        }

        public IncomingRpcMethod<Params, Result> build() {
            if (this.resultInfo == null) {
                throw new IllegalStateException("No response defined");
            }
            Attributes attributes = new Attributes(this.runOnMainThread, this.discoverable, this.allowPreServerInit);
            MethodInfo<Params, Result> methodInfo = new MethodInfo<>(this.description, this.paramInfo, this.resultInfo);
            if (this.parameterlessFunction != null) {
                return new ParameterlessMethod<>(methodInfo, attributes, this.parameterlessFunction);
            } else if (this.parameterFunction != null) {
                if (this.paramInfo == null) {
                    throw new IllegalStateException("No param schema defined");
                }
                return new Method<>(methodInfo, attributes, this.parameterFunction);
            } else {
                throw new IllegalStateException("No method defined");
            }
        }

        public IncomingRpcMethod<?, ?> register(Map<ResourceLocation, IncomingRpcMethod<?, ?>> methodRegistry, String key) {
            ResourceLocation id = ResourceLocation.withDefaultNamespace(key);
            IncomingRpcMethod<Params, Result> method = this.build();
            if (methodRegistry.putIfAbsent(id, method) != null) {
                throw new IllegalStateException("Duplicate method " + id);
            }
            return method;
        }
    }

    record Method<Params, Result>(MethodInfo<Params, Result> info, Attributes attributes, RpcMethodFunction<Params, Result> function)
        implements IncomingRpcMethod<Params, Result> {
        @Override
        public JsonElement apply(MinecraftApi minecraftApi, @Nullable JsonElement paramsJson, ClientInfo clientInfo) {
            if (paramsJson != null && (paramsJson.isJsonArray() || paramsJson.isJsonObject())) {
                if (this.info.params().isEmpty()) {
                    throw new IllegalArgumentException("Method defined as having parameters without describing them");
                }
                JsonElement paramsJsonElement;
                if (paramsJson.isJsonObject()) {
                    String parameterName = this.info.params().get().name();
                    JsonElement jsonElement = paramsJson.getAsJsonObject().get(parameterName);
                    if (jsonElement == null) {
                        throw new InvalidParameterJsonRpcException(
                            String.format(Locale.ROOT, "Params passed by-name, but expected param [%s] does not exist", parameterName)
                        );
                    }
                    paramsJsonElement = jsonElement;
                } else {
                    JsonArray jsonArray = paramsJson.getAsJsonArray();
                    if (jsonArray.isEmpty() || jsonArray.size() > 1) {
                        throw new InvalidParameterJsonRpcException("Expected exactly one element in the params array");
                    }
                    paramsJsonElement = jsonArray.get(0);
                }
                Params params = this.info.params().get().schema().codec().parse(JsonOps.INSTANCE, paramsJsonElement)
                    .getOrThrow(InvalidParameterJsonRpcException::new);
                Result result = this.function.apply(minecraftApi, params, clientInfo);
                if (this.info.result().isEmpty()) {
                    throw new IllegalStateException("No result codec defined");
                }
                return this.info.result().get().schema().codec().encodeStart(JsonOps.INSTANCE, result).getOrThrow(EncodeJsonRpcException::new);
            } else {
                throw new InvalidParameterJsonRpcException("Expected params as array or named");
            }
        }
    }

    record ParameterlessMethod<Params, Result>(MethodInfo<Params, Result> info, Attributes attributes, ParameterlessRpcMethodFunction<Result> supplier)
        implements IncomingRpcMethod<Params, Result> {
        @Override
        public JsonElement apply(MinecraftApi minecraftApi, @Nullable JsonElement paramsJson, ClientInfo clientInfo) {
            if (paramsJson == null || paramsJson.isJsonArray() && paramsJson.getAsJsonArray().isEmpty()) {
                if (this.info.params().isPresent()) {
                    throw new IllegalArgumentException("Parameterless method unexpectedly has parameter description");
                }
                Result result = this.supplier.apply(minecraftApi, clientInfo);
                if (this.info.result().isEmpty()) {
                    throw new IllegalStateException("No result codec defined");
                }
                return this.info.result().get().schema().codec().encodeStart(JsonOps.INSTANCE, result).getOrThrow(InvalidParameterJsonRpcException::new);
            } else {
                throw new InvalidParameterJsonRpcException("Expected no params, or an empty array");
            }
        }
    }

    @FunctionalInterface
    interface ParameterlessRpcMethodFunction<Result> {
        Result apply(MinecraftApi api, ClientInfo clientInfo);
    }

    @FunctionalInterface
    interface RpcMethodFunction<Params, Result> {
        Result apply(MinecraftApi api, Params params, ClientInfo clientInfo);
    }
}
