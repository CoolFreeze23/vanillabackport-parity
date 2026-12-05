package com.coolfreeze23.vbparity.fmgmt.api;

import com.google.gson.JsonObject;

/** A method result of the current game's management protocol. */
public record ResultInfo<Result>(String name, Schema<Result> schema) {
    public JsonObject toJson() {
        JsonObject o = new JsonObject();
        o.addProperty("name", this.name);
        o.add("schema", this.schema.toJson());
        return o;
    }
}
