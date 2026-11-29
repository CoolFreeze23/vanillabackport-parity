package com.coolfreeze23.vbparity.hostile.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Vex;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * HOS-C12: the current game keeps the vex's owner as an entity reference saved under {@code owner} (UUID int array)
 * and looks it up in the vex's level whenever it is used. 1.21.1 holds a plain field that is lost on reload, so a
 * reloaded vex stops copying the evoker's target and is hurt by its fangs. Here the UUID is kept, saved, and the
 * field is refreshed from it on the server (null while the owner isn't loaded, as native's reference).
 */
@Mixin(Vex.class)
public abstract class VexOwnerMixin {
    @Shadow
    Mob owner;

    @Unique
    @Nullable
    private UUID vbp$ownerId;

    @Inject(method = "setOwner", at = @At("TAIL"))
    private void vbp$rememberOwner(Mob owner, CallbackInfo ci) {
        this.vbp$ownerId = owner == null ? null : owner.getUUID();
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void vbp$saveOwner(CompoundTag tag, CallbackInfo ci) {
        UUID id = this.owner != null ? this.owner.getUUID() : this.vbp$ownerId;
        if (id != null && ParityConfig.NATIVE_VEX_OWNER.get()) {
            tag.putUUID("owner", id);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void vbp$readOwner(CompoundTag tag, CallbackInfo ci) {
        if (tag.hasUUID("owner") && ParityConfig.NATIVE_VEX_OWNER.get()) {
            this.vbp$ownerId = tag.getUUID("owner");
        }
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void vbp$resolveOnTick(CallbackInfo ci) {
        this.vbp$resolveOwner();
    }

    @Inject(method = "getOwner", at = @At("HEAD"))
    private void vbp$resolveOnGet(CallbackInfoReturnable<Mob> cir) {
        this.vbp$resolveOwner();
    }

    @Unique
    private void vbp$resolveOwner() {
        if (this.vbp$ownerId == null || !ParityConfig.NATIVE_VEX_OWNER.get()
            || !(((Vex) (Object) this).level() instanceof ServerLevel level)) {
            return;
        }
        if (this.owner == null || this.owner.isRemoved() || !this.vbp$ownerId.equals(this.owner.getUUID())) {
            Entity entity = level.getEntity(this.vbp$ownerId);
            this.owner = entity instanceof Mob mob ? mob : null;
        }
    }
}
