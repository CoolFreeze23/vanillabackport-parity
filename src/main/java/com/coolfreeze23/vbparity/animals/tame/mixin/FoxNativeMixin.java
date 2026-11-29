package com.coolfreeze23.vbparity.animals.tame.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.animal.Fox;
import java.util.Optional;
import java.util.UUID;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** PAS-TN-04: native crouch depth 5 before a pounce. PAS-TN-13: loading the trusted list replaces it. */
@Mixin(Fox.class)
public abstract class FoxNativeMixin {
    @Shadow
    @Final
    private static EntityDataAccessor<Optional<UUID>> DATA_TRUSTED_ID_0;

    @Shadow
    @Final
    private static EntityDataAccessor<Optional<UUID>> DATA_TRUSTED_ID_1;

    @ModifyConstant(method = {"tick", "isFullyCrouched"}, constant = @Constant(floatValue = 3.0F))
    private float vbp$crouchDepth(float depth) {
        return ParityConfig.NATIVE_FOX_POUNCE.get() ? 5.0F : depth;
    }

    @Inject(method = "readAdditionalSaveData", at = @At(value = "INVOKE", target = "Lnet/minecraft/nbt/CompoundTag;getList(Ljava/lang/String;I)Lnet/minecraft/nbt/ListTag;"))
    private void vbp$clearTrusted(CompoundTag tag, CallbackInfo ci) {
        if (ParityConfig.NATIVE_MOB_DATA.get()) {
            Fox self = (Fox) (Object) this;
            self.getEntityData().set(DATA_TRUSTED_ID_0, Optional.empty());
            self.getEntityData().set(DATA_TRUSTED_ID_1, Optional.empty());
        }
    }
}
