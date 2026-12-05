package com.coolfreeze23.vbparity.fcmd.mixin;

import com.coolfreeze23.vbparity.fcmd.BanReasonHolder;
import com.coolfreeze23.vbparity.fcmd.NativeBans;
import com.google.gson.JsonObject;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Date;
import net.minecraft.server.players.BanListEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * FIN-SERVER-24. 1.21.1 replaces a missing ban reason by the English literal and writes it to the ban list file; the
 * current game keeps no reason (the file has no "reason" key). The entry remembers that it had none, keeps the 1.21.1
 * literal for {@code getReason()} callers, and leaves the key out when it is saved.
 */
@Mixin(BanListEntry.class)
public abstract class BanListEntryMixin implements BanReasonHolder {
    @Unique
    private boolean vbp$defaultReason;

    @Inject(method = "<init>(Ljava/lang/Object;Ljava/util/Date;Ljava/lang/String;Ljava/util/Date;Ljava/lang/String;)V", at = @At("TAIL"))
    private void vbp$fromValues(Object user, Date created, String source, Date expires, String reason, CallbackInfo ci) {
        this.vbp$defaultReason = reason == null;
    }

    @Inject(method = "<init>(Ljava/lang/Object;Lcom/google/gson/JsonObject;)V", at = @At("TAIL"))
    private void vbp$fromJson(Object user, JsonObject data, CallbackInfo ci) {
        this.vbp$defaultReason = !data.has("reason");
    }

    @WrapOperation(method = "serialize", at = @At(value = "INVOKE", target = "Lcom/google/gson/JsonObject;addProperty(Ljava/lang/String;Ljava/lang/String;)V"))
    private void vbp$noDefaultReason(JsonObject data, String key, String value, Operation<Void> original) {
        if (!("reason".equals(key) && this.vbp$defaultReason && NativeBans.on())) {
            original.call(data, key, value);
        }
    }

    @Override
    public boolean vbp$defaultReason() {
        return this.vbp$defaultReason;
    }
}
