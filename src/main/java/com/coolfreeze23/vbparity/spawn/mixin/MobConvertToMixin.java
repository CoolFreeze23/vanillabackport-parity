package com.coolfreeze23.vbparity.spawn.mixin;

import com.coolfreeze23.vbparity.spawn.NativeConversion;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native mob conversion for every 1.21.1 {@code Mob.convertTo(type, transferInventory)} caller (zombie to drowned,
 * husk to zombie, villager to zombie villager and back, skeleton to stray, piglin to zombified piglin, hoglin to
 * zoglin, and calls from other mods): native {@code ConversionType.SINGLE}. The 1.21.1 {@code transferInventory}
 * flag is native {@code keepEquipment}; {@code preserveCanPickUpLoot} follows it except for hoglins
 * ({@code ConversionParams.single(this, true, false)}). The caller's follow-up code and NeoForge's convert event
 * still run afterwards.
 */
@Mixin(Mob.class)
public abstract class MobConvertToMixin {
    @Inject(method = "convertTo", at = @At("HEAD"), cancellable = true)
    private <T extends Mob> void vbp$nativeConversion(EntityType<T> type, boolean transferInventory, CallbackInfoReturnable<T> cir) {
        if (NativeConversion.enabled()) {
            Mob self = (Mob) (Object) this;
            cir.setReturnValue(NativeConversion.convertSingle(self, type, transferInventory, transferInventory && !(self instanceof Hoglin)));
        }
    }
}
