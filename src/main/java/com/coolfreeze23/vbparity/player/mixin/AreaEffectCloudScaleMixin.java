package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.player.PotionScale;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * VP-ME03, clouds: the current game's AreaEffectCloud keeps a {@code potion_duration_scale} (1.0 unless the cloud came
 * from an item that carries one: lingering potions 0.25) and applies it to base and custom effects. A cloud loaded
 * without "Duration" lasts forever (-1) instead of 0 ticks, and "DurationOnUse" leaves an infinite cloud alone.
 */
@Mixin(AreaEffectCloud.class)
public abstract class AreaEffectCloudScaleMixin extends Entity implements PotionScale.CloudScale {
    @Unique
    private float vbp$durationScale = 1.0F;

    @Shadow
    private PotionContents potionContents;
    @Shadow
    private int duration;
    @Shadow
    private int waitTime;

    protected AreaEffectCloudScaleMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Override
    public void vbp$setPotionDurationScale(float scale) {
        this.vbp$durationScale = scale;
    }

    @Override
    public float vbp$potionDurationScale() {
        return this.vbp$durationScale;
    }

    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"))
    private void vbp$scaledEffects(CallbackInfo ci, @Local(ordinal = 0) List<MobEffectInstance> effects) {
        if (ParityConfig.NATIVE_POTION_DURATION_SCALE.get()) {
            effects.clear();
            PotionScale.forEachEffect(this.potionContents, effects::add, this.vbp$durationScale);
        }
    }

    @ModifyExpressionValue(method = "tick", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/AreaEffectCloud;duration:I", ordinal = 0))
    private int vbp$infiniteDuration(int value) {
        return value == -1 && ParityConfig.NATIVE_POTION_DURATION_SCALE.get() ? Integer.MAX_VALUE - Math.max(0, this.waitTime) : value;
    }

    @ModifyExpressionValue(method = "tick", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/AreaEffectCloud;durationOnUse:I", ordinal = 0))
    private int vbp$noUseOnInfinite(int durationOnUse) {
        return this.duration == -1 && ParityConfig.NATIVE_POTION_DURATION_SCALE.get() ? 0 : durationOnUse;
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void vbp$readScale(CompoundTag tag, CallbackInfo ci) {
        if (ParityConfig.NATIVE_POTION_DURATION_SCALE.get()) {
            if (!tag.contains("Duration", 99)) {
                this.duration = -1;
            }
            this.vbp$durationScale = tag.contains("potion_duration_scale", 99) ? tag.getFloat("potion_duration_scale") : 1.0F;
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void vbp$saveScale(CompoundTag tag, CallbackInfo ci) {
        if (this.vbp$durationScale != 1.0F) {
            tag.putFloat("potion_duration_scale", this.vbp$durationScale);
        }
    }
}
