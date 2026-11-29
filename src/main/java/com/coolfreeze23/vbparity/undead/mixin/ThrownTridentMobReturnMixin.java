package com.coolfreeze23.vbparity.undead.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.undead.UndeadParity;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * HOS-Z07: with drowned throwing their own (possibly Loyalty) trident, native ThrownTrident.tick ends a returning
 * trident once it reaches a non-player owner: {@code !(owner instanceof Player) && distanceTo(owner eye) <
 * owner width + 1 -> discard}. 1.21.1 has no such branch (its mobs only ever threw plain tridents), so the trident
 * would circle its drowned forever.
 */
@Mixin(ThrownTrident.class)
public abstract class ThrownTridentMobReturnMixin extends AbstractArrow {
    @Shadow
    @Final
    private static EntityDataAccessor<Byte> ID_LOYALTY;

    @Shadow
    private boolean dealtDamage;

    protected ThrownTridentMobReturnMixin(EntityType<? extends AbstractArrow> type, Level level) {
        super(type, level);
    }

    @Shadow
    private boolean isAcceptibleReturnOwner() {
        throw new AssertionError();
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void vbp$returnToMob(CallbackInfo ci) {
        if (!UndeadParity.on(ParityConfig.NATIVE_DROWNED_TRIDENT)) {
            return;
        }
        Entity owner = this.getOwner();
        int loyalty = this.entityData.get(ID_LOYALTY);
        boolean dealt = this.dealtDamage || this.inGroundTime > 4;
        if (loyalty > 0 && (dealt || this.isNoPhysics()) && owner != null && !(owner instanceof Player) && this.isAcceptibleReturnOwner()
            && this.position().distanceTo(owner.getEyePosition()) < owner.getBbWidth() + 1.0) {
            this.dealtDamage = dealt;
            this.discard();
            ci.cancel();
        }
    }
}
