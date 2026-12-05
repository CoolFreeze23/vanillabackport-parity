package com.coolfreeze23.vbparity.fmgmt.methods;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

public class RemoteRpcErrorException extends RuntimeException {
    private final JsonElement id;
    private final JsonObject error;

    public RemoteRpcErrorException(JsonElement id, JsonObject error) {
        this.id = id;
        this.error = error;
    }

    public JsonObject getError() {
        return this.error;
    }

    public JsonElement getId() {
        return this.id;
    }
}
