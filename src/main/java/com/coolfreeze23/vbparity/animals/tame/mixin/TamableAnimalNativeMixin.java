package com.coolfreeze23.vbparity.animals.tame.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.scores.PlayerTeam;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * PAS-TN-08: a pet on its own scoreboard team keeps that team. PAS-TN-07: the owner is found in any dimension.
 * PAS-TN-12: loading a pet without an Owner untames it.
 */
@Mixin(TamableAnimal.class)
public abstract class TamableAnimalNativeMixin extends Animal {
    @Shadow
    @Final
    protected static net.minecraft.network.syncher.EntityDataAccessor<Optional<UUID>> DATA_OWNERUUID_ID;

    protected TamableAnimalNativeMixin(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    @Shadow
    public abstract UUID getOwnerUUID();

    @Shadow
    public abstract void setTame(boolean tame, boolean applyTamingSideEffects);

    @Inject(method = "getTeam", at = @At("HEAD"), cancellable = true)
    private void vbp$ownTeam(CallbackInfoReturnable<PlayerTeam> cir) {
        if (ParityConfig.NATIVE_PET_ALLIANCE.get()) {
            PlayerTeam own = this.level().getScoreboard().getPlayersTeam(this.getScoreboardName());
            if (own != null) {
                cir.setReturnValue(own);
            }
        }
    }

    /** Overrides OwnableEntity.getOwner (a default method, so no @Override on this Animal-based mixin). */
    public LivingEntity getOwner() {
        UUID uuid = this.getOwnerUUID();
        if (uuid == null) {
            return null;
        }
        if (ParityConfig.NATIVE_PET_OWNER_LOOKUP.get() && this.level() instanceof ServerLevel serverLevel) {
            MinecraftServer server = serverLevel.getServer();
            LivingEntity player = server.getPlayerList().getPlayer(uuid);
            if (player != null) {
                return player;
            }
            for (ServerLevel level : server.getAllLevels()) {
                Entity entity = level.getEntity(uuid);
                if (entity instanceof LivingEntity living) {
                    return living;
                }
            }
        }
        return this.level().getPlayerByUUID(uuid);
    }

    @Inject(method = "readAdditionalSaveData", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/TamableAnimal;orderedToSit:Z", opcode = org.objectweb.asm.Opcodes.PUTFIELD))
    private void vbp$untameWithoutOwner(CompoundTag tag, CallbackInfo ci) {
        if (ParityConfig.NATIVE_MOB_DATA.get() && !tag.hasUUID("Owner") && tag.getString("Owner").isEmpty()) {
            this.entityData.set(DATA_OWNERUUID_ID, Optional.empty());
            this.setTame(false, true);
        }
    }
}
