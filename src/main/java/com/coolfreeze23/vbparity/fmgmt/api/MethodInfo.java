package com.coolfreeze23.vbparity.fmgmt.api;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/** Description, parameter and result of one method, as the current game's OpenRPC discovery lists it. */
public record MethodInfo<Params, Result>(String description, Optional<ParamInfo<Params>> params, Optional<ResultInfo<Result>> result) {
    public MethodInfo(String description, @Nullable ParamInfo<Params> paramInfo, @Nullable ResultInfo<Result> resultInfo) {
        this(description, Optional.ofNullable(paramInfo), Optional.ofNullable(resultInfo));
    }

    /** The native {@code MethodInfo.Named} encoding: name, description, params (always a list), result (if any). */
    public JsonObject toNamedJson(ResourceLocation name) {
        JsonObject o = new JsonObject();
        o.addProperty("name", name.toString());
        o.addProperty("description", this.description);
        JsonArray list = new JsonArray();
        this.params.ifPresent(p -> list.add(p.toJson()));
        o.add("params", list);
        this.result.ifPresent(r -> o.add("result", r.toJson()));
        return o;
    }
}
