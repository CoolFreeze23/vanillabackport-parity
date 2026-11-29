package com.coolfreeze23.vbparity.animals.mount.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AnimalArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * PAS-BE-11: native horse armour equips with entity.horse.armor. Its 26.2 asset volume is 0.5 while the 1.21.1 asset
 * is 1.0 (1.21.1 code passes 0.5), so it plays at 0.5 here unless the native sound data (CL-02) already ships the 0.5 entry.
 */
@Mixin(LivingEntity.class)
public abstract class HorseArmorSoundMixin {
    @WrapOperation(
        method = "onEquipItem",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;playSeededSound(Lnet/minecraft/world/entity/player/Player;DDDLnet/minecraft/core/Holder;Lnet/minecraft/sounds/SoundSource;FFJ)V")
    )
    private void vbp$horseArmorSound(Level level, Player player, double x, double y, double z, Holder<SoundEvent> sound, SoundSource source,
                                     float volume, float pitch, long seed, Operation<Void> original,
                                     @Local(argsOnly = true) EquipmentSlot slot, @Local(argsOnly = true, ordinal = 1) ItemStack newItem) {
        if (ParityConfig.NATIVE_HORSE_ARMOR_SOUND.get() && (Object) this instanceof AbstractHorse && slot == EquipmentSlot.BODY
            && newItem.getItem() instanceof AnimalArmorItem armor && armor.getBodyType() == AnimalArmorItem.BodyType.EQUESTRIAN) {
            sound = Holder.direct(SoundEvents.HORSE_ARMOR);
            // With the native sound data on, the asset itself is at 0.5 (as in the current game), so the code plays 1.0.
            volume = ParityConfig.NATIVE_SOUND_DATA.get() ? 1.0F : 0.5F;
        }
        original.call(level, player, x, y, z, sound, source, volume, pitch, seed);
    }
}
