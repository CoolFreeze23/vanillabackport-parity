package com.coolfreeze23.vbparity.fmgmt.mixin;

import com.coolfreeze23.vbparity.fmgmt.ManagementHooks;
import java.util.Map;
import net.minecraft.server.players.StoredUserEntry;
import net.minecraft.server.players.StoredUserList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * FIN-SERVER-21: the current game's allowlist, operator, ban and ip-ban notifications, sent from the lists' add and
 * remove as native does (the hooks pick the list by identity against the server's {@code PlayerList}).
 */
@Mixin(StoredUserList.class)
public abstract class StoredUserListManagementMixin<K, V extends StoredUserEntry<K>> {
    @Shadow
    @Final
    private Map<String, V> map;

    @Unique
    private StoredUserEntry<K> vbp$replaced;
    @Unique
    private StoredUserEntry<K> vbp$removing;

    @Shadow
    protected abstract String getKeyForUser(K user);

    @Unique
    private StoredUserEntry<K> vbp$current(Object user) {
        if (user == null || ManagementHooks.notificationManager() == null) {
            return null;
        }
        @SuppressWarnings("unchecked")
        K key = (K) user;
        return this.map.get(this.getKeyForUser(key));
    }

    @Inject(method = "add", at = @At("HEAD"))
    private void vbp$beforeAdd(StoredUserEntry<K> entry, CallbackInfo ci) {
        this.vbp$replaced = this.vbp$current(((StoredUserEntryInvoker) entry).vbp$getUser());
    }

    @Inject(method = "add", at = @At("TAIL"))
    private void vbp$afterAdd(StoredUserEntry<K> entry, CallbackInfo ci) {
        StoredUserEntry<K> previous = this.vbp$replaced;
        this.vbp$replaced = null;
        if (ManagementHooks.notificationManager() != null) {
            ManagementHooks.onAdded((StoredUserList<?, ?>) (Object) this, entry, previous);
        }
    }

    @Inject(method = "remove(Ljava/lang/Object;)V", at = @At("HEAD"))
    private void vbp$beforeRemove(Object user, CallbackInfo ci) {
        this.vbp$removing = this.vbp$current(user);
    }

    @Inject(method = "remove(Ljava/lang/Object;)V", at = @At("TAIL"))
    private void vbp$afterRemove(Object user, CallbackInfo ci) {
        StoredUserEntry<K> removed = this.vbp$removing;
        this.vbp$removing = null;
        if (removed != null && this.vbp$current(user) == null) {
            ManagementHooks.onRemoved((StoredUserList<?, ?>) (Object) this, user, removed);
        }
    }
}
