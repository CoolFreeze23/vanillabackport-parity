package com.coolfreeze23.vbparity.animals.tame.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.allay.Allay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * PAS-TN-02 / PAS-BE-10: native isAlliedTo is two-way ({@code considersEntityAsAlly} on either side), so a player is
 * allied to their own tamed pets (and pets of team allies) and to the allay that likes them: sweeps and smash
 * knockback skip them.
 */
@Mixin(Entity.class)
public abstract class PetAllianceMixin {
    @Inject(method = "isAlliedTo(Lnet/minecraft/world/entity/Entity;)Z", at = @At("RETURN"), cancellable = true)
    private void vbp$twoWay(Entity other, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() || other == null || !ParityConfig.NATIVE_PET_ALLIANCE.get()) {
            return;
        }
        Entity self = (Entity) (Object) this;
        if (other instanceof TamableAnimal pet && pet.isTame()) {
            LivingEntity owner = pet.getOwner();
            if (self.getUUID().equals(pet.getOwnerUUID()) || owner != null && owner != other && owner.isAlliedTo(self.getTeam())) {
                cir.setReturnValue(true);
                return;
            }
        }
        if (vbp$likes(other, self) || vbp$likes(self, other)) {
            cir.setReturnValue(true);
        }
    }

    @Unique
    private static boolean vbp$likes(Entity allay, Entity player) {
        if (allay instanceof Allay a) {
            Optional<UUID> liked = a.getBrain().getMemory(MemoryModuleType.LIKED_PLAYER);
            return liked.isPresent() && liked.get().equals(player.getUUID());
        }
        return false;
    }
}
