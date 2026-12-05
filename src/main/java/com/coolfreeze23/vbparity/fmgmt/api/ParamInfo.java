package com.coolfreeze23.vbparity.fmgmt.api;

import com.google.gson.JsonObject;

/** A method parameter of the current game's management protocol. */
public record ParamInfo<Param>(String name, Schema<Param> schema, boolean required) {
    public ParamInfo(String name, Schema<Param> schema) {
        this(name, schema, true);
    }

    public JsonObject toJson() {
        JsonObject o = new JsonObject();
        o.addProperty("name", this.name);
        o.add("schema", this.schema.toJson());
        o.addProperty("required", this.required);
        return o;
    }
}
