package com.coolfreeze23.vbparity.fmgmt.methods;

import com.coolfreeze23.vbparity.fmgmt.IncomingRpcMethods;
import com.coolfreeze23.vbparity.fmgmt.OutgoingRpcMethods;
import com.coolfreeze23.vbparity.fmgmt.api.Schema;
import com.coolfreeze23.vbparity.fmgmt.api.SchemaComponent;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** {@code rpc.discover}: the OpenRPC 1.3.2 document of every discoverable method, notification and schema component. */
public class DiscoveryService {
    public static DiscoverResponse discover(List<SchemaComponent<?>> schemaRegistry) {
        JsonArray methods = new JsonArray();
        IncomingRpcMethods.all().forEach((id, method) -> {
            if (method.attributes().discoverable()) {
                methods.add(method.info().toNamedJson(id));
            }
        });
        OutgoingRpcMethods.all().forEach(method -> {
            if (method.attributes().discoverable()) {
                methods.add(method.info().toNamedJson(method.id()));
            }
        });
        Map<String, Schema<?>> schemas = new HashMap<>();
        for (SchemaComponent<?> component : schemaRegistry) {
            schemas.put(component.name(), component.schema().info());
        }
        DiscoverInfo discoverInfo = new DiscoverInfo("Minecraft Server JSON-RPC", "3.0.0");
        return new DiscoverResponse("1.3.2", discoverInfo, methods, schemas);
    }

    public record DiscoverInfo(String title, String version) {
        public static final MapCodec<DiscoverInfo> CODEC = RecordCodecBuilder.mapCodec(
            i -> i.group(Codec.STRING.fieldOf("title").forGetter(DiscoverInfo::title), Codec.STRING.fieldOf("version").forGetter(DiscoverInfo::version))
                .apply(i, DiscoverInfo::new)
        );
    }

    /** The discovery document; encode-only, like the native one. */
    public record DiscoverResponse(String jsonRpcProtocolVersion, DiscoverInfo discoverInfo, JsonArray methods, Map<String, Schema<?>> schemas) {
        public static final Codec<DiscoverResponse> CODEC = Codec.PASSTHROUGH.comapFlatMap(
            dynamic -> DataResult.error(() -> "Should not deserialize schema"),
            response -> new com.mojang.serialization.Dynamic<>(JsonOps.INSTANCE, response.toJson())
        );

        public JsonElement toJson() {
            JsonObject o = new JsonObject();
            o.addProperty("openrpc", this.jsonRpcProtocolVersion);
            JsonObject info = new JsonObject();
            info.addProperty("title", this.discoverInfo.title());
            info.addProperty("version", this.discoverInfo.version());
            o.add("info", info);
            o.add("methods", this.methods);
            JsonObject components = new JsonObject();
            JsonObject schemaObject = new JsonObject();
            this.schemas.forEach((k, v) -> schemaObject.add(k, v.toJson()));
            components.add("schemas", schemaObject);
            o.add("components", components);
            return o;
        }
    }
}
