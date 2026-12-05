package com.coolfreeze23.vbparity.fmgmt;

import com.google.gson.JsonElement;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

public record PendingRpcRequest<Result>(OutgoingRpcMethod<?, ? extends Result> method, CompletableFuture<Result> resultFuture, long timeoutTime) {
    public void accept(JsonElement response) {
        try {
            Result result = this.method.decodeResult(response);
            this.resultFuture.complete(Objects.requireNonNull(result));
        } catch (Exception e) {
            this.resultFuture.completeExceptionally(e);
        }
    }

    public boolean timedOut(long currentTime) {
        return currentTime > this.timeoutTime;
    }
}
