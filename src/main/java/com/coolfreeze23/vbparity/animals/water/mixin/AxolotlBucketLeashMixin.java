package com.coolfreeze23.vbparity.animals.water.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * PAS-GW-06: native {@code Bucketable.bucketMobPickup} drops the lead of a leashed mob before discarding it. Axolotls are
 * the only leashable vanilla bucketable, so the lead is dropped right before their pickup.
 */
@Mixin(Axolotl.class)
public abstract class AxolotlBucketLeashMixin {
    @Inject(method = "mobInteract", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/animal/Bucketable;bucketMobPickup(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/entity/LivingEntity;)Ljava/util/Optional;"))
    private void vbp$dropLeash(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        Axolotl self = (Axolotl) (Object) this;
        if (ParityConfig.NATIVE_BUCKET_DROPS_LEASH.get() && !self.level().isClientSide && self.isAlive() && self.isLeashed()
            && player.getItemInHand(hand).getItem() == Items.WATER_BUCKET) {
            self.dropLeash(true, true);
        }
    }
}
