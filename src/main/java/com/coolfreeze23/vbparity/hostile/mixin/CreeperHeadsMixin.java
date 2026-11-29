package com.coolfreeze23.vbparity.hostile.mixin;

import com.coolfreeze23.vbparity.hostile.ChargedCreeperHeads;
import com.coolfreeze23.vbparity.hostile.CreeperHeadsAccess;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * HOS-C13: with the switch on, the five victims' hard-coded head drops ({@code canDropMobsSkull}) are off and the
 * creeper drops from the loot table instead (see {@link EntityKilledEntityMixin}).
 */
@Mixin(Creeper.class)
public abstract class CreeperHeadsMixin implements CreeperHeadsAccess {
    @Shadow
    private int droppedSkulls;

    @Shadow
    public abstract boolean isPowered();

    @Inject(method = "canDropMobsSkull", at = @At("HEAD"), cancellable = true)
    private void vbp$lootTableInstead(CallbackInfoReturnable<Boolean> cir) {
        if (ParityConfig.NATIVE_CHARGED_CREEPER_LOOT.get()) {
            cir.setReturnValue(false);
        }
    }

    @Override
    public void vbp$dropChargedHead(ServerLevel level, LivingEntity victim, DamageSource source) {
        Creeper self = (Creeper) (Object) this;
        if (ChargedCreeperHeads.creeperDropsLoot(level, self) && this.isPowered() && this.droppedSkulls < 1
            && ChargedCreeperHeads.drop(level, victim, source)) {
            this.droppedSkulls = 1;
        }
    }
}
