package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.player.KilledByArrowTrigger;
import com.coolfreeze23.vbparity.player.PlayerParity;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** VP-TW16: fire minecraft:killed_by_arrow for every arrow kill by a player, with the weapon it was fired from. */
@Mixin(AbstractArrow.class)
public abstract class AbstractArrowKillTriggerMixin {
    @Shadow
    @Nullable
    private List<Entity> piercedAndKilledEntities;

    @Shadow
    @Nullable
    public abstract ItemStack getWeaponItem();

    @Inject(method = "onHitEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/AbstractArrow;playSound(Lnet/minecraft/sounds/SoundEvent;FF)V", ordinal = 0))
    private void vbp$killedByArrow(EntityHitResult result, CallbackInfo ci) {
        AbstractArrow self = (AbstractArrow) (Object) this;
        Entity entity = result.getEntity();
        if (self.level().isClientSide || !(entity instanceof LivingEntity) || !(self.getOwner() instanceof ServerPlayer player)) {
            return;
        }
        KilledByArrowTrigger trigger = PlayerParity.killedByArrow();
        if (trigger == null) {
            return;
        }
        if (this.piercedAndKilledEntities != null) {
            trigger.trigger(player, this.piercedAndKilledEntities, this.getWeaponItem());
        } else if (!entity.isAlive()) {
            trigger.trigger(player, List.of(entity), this.getWeaponItem());
        }
    }
}
